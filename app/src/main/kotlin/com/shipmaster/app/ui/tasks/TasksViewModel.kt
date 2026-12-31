package com.shipmaster.app.ui.tasks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.SubjectLogoType
import com.shipmaster.app.data.db.SubTodoEntity
import com.shipmaster.app.data.db.TodoTaskEntity
import com.shipmaster.app.data.prefs.TodoSortMode
import com.shipmaster.app.data.prefs.TodoViewType
import com.shipmaster.app.domain.filter.FilteredTodoResult
import com.shipmaster.app.domain.filter.TodoFilterEngine
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.planner.PlannerAnalytics
import com.shipmaster.app.domain.planner.SubTodoProgress
import com.shipmaster.app.service.TaskReminderScheduler
import com.shipmaster.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodoEditorInput(
  val title: String,
  val note: String,
  val categoryId: Long,
  val dueEpochDay: Long?,
  val dueMinuteOfDay: Int?,
  val isImportant: Boolean,
  val reminderEnabled: Boolean = false,
  val reminderOffsetMinutes: Int = 0,
  val reminderSound: Boolean = true,
)

data class TasksUiState(
  val todayEpochDay: Long = JalaliCalendar.todayEpochDay(),
  val viewType: TodoViewType = TodoViewType.TODAY,
  val filterCategoryId: Long? = null,
  val showCompleted: Boolean = true,
  val sortMode: TodoSortMode = TodoSortMode.SMART,
  val activeCategories: List<CategoryEntity> = emptyList(),
  val allCategories: List<CategoryEntity> = emptyList(),
  val filtered: FilteredTodoResult = FilteredTodoResult(emptyList(), emptyList(), 0, 0, 0),
  val pendingCountByCat: Map<Long, Int> = emptyMap(),
  val totalMinutesByCat: Map<Long, Int> = emptyMap(),
  val subTodoProgressMap: Map<Long, SubTodoProgress> = emptyMap(),
)

class TasksViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as ShipMasterApp
  private val db = app.database
  private val prefs = app.preferences

  private val todayDay = MutableStateFlow(JalaliCalendar.todayEpochDay())

  private val dbFlow = combine(
    db.categoryDao().observeAllCategories(),
    db.todoDao().observeAllTodos(),
    db.subTodoDao().observeAllSubTodos(),
    db.timeEntryDao().observeAllEntriesRaw(),
  ) { cats, todos, subs, entries ->
    TasksDbSnapshot(cats, todos, subs, entries)
  }

  private val plannerFlow = combine(
    db.planBlockDao().observeAll(),
    db.actualBlockDao().observeAll(),
  ) { plans, actuals -> plans to actuals }

  val uiState: StateFlow<TasksUiState> = combine(
    todayDay,
    prefs.settingsFlow,
    dbFlow,
    plannerFlow,
  ) { today, settings, snap, (plans, actuals) ->
    val activeCats = snap.categories.filter { !it.isArchived }
    val subsByTodo = snap.subtodos.groupBy { it.todoId }
    val filtered = TodoFilterEngine.filter(
      items = snap.todos,
      subtodosByTodo = subsByTodo,
      categories = snap.categories,
      viewType = settings.homeViewType,
      categoryId = settings.homeCategoryId,
      showCompleted = settings.homeShowCompleted,
      sortMode = settings.homeSortMode,
      todayEpochDay = today,
    )
    val pendingByCat = snap.todos.filter { !it.isCompleted }.groupingBy { it.categoryId }.eachCount()
    val minsByCat = HashMap<Long, Double>()
    for (entry in snap.entries) {
      val cid = entry.categoryId ?: continue
      minsByCat[cid] = (minsByCat[cid] ?: 0.0) + (entry.durationMs / 60_000.0)
    }
    val estMap = snap.subtodos.associate { it.id to it.estimatedMinutes }
    val subProg = PlannerAnalytics.computeSubTodoProgressMap(estMap, plans, actuals, snap.entries)

    TasksUiState(
      todayEpochDay = today,
      viewType = settings.homeViewType,
      filterCategoryId = settings.homeCategoryId,
      showCompleted = settings.homeShowCompleted,
      sortMode = settings.homeSortMode,
      activeCategories = activeCats,
      allCategories = snap.categories,
      filtered = filtered,
      pendingCountByCat = pendingByCat,
      totalMinutesByCat = minsByCat.mapValues { it.value.toInt() },
      subTodoProgressMap = subProg,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

  fun refreshToday() {
    todayDay.value = JalaliCalendar.todayEpochDay()
  }

  fun setView(viewType: TodoViewType, categoryId: Long? = null) {
    viewModelScope.launch { prefs.setHomeView(viewType, categoryId) }
  }

  fun setShowCompleted(show: Boolean) {
    viewModelScope.launch { prefs.setHomeShowCompleted(show) }
  }

  fun cycleSortMode() {
    viewModelScope.launch {
      val modes = TodoSortMode.entries
      val next = modes[(modes.indexOf(uiState.value.sortMode) + 1) % modes.size]
      prefs.setHomeSortMode(next)
    }
  }

  fun addCategory(name: String, colorArgb: Long, logoType: SubjectLogoType, iconKey: String?, imagePath: String?) {
    viewModelScope.launch(Dispatchers.IO) {
      val order = db.categoryDao().maxSortOrder() + 1
      db.categoryDao().insert(CategoryEntity(name = name, colorArgb = colorArgb, logoType = logoType, iconKey = iconKey, imagePath = imagePath, sortOrder = order))
      WidgetUpdater.refreshAll(app)
    }
  }

  fun updateCategory(existing: CategoryEntity, name: String, colorArgb: Long, logoType: SubjectLogoType, iconKey: String?, imagePath: String?) {
    viewModelScope.launch(Dispatchers.IO) {
      val updated = existing.copy(name = name, colorArgb = colorArgb, logoType = logoType, iconKey = iconKey, imagePath = imagePath)
      db.categoryDao().update(updated)
      app.timerManager.refreshCategoryIfMatching(updated)
      WidgetUpdater.refreshAll(app)
    }
  }

  fun toggleArchiveCategory(cat: CategoryEntity) {
    viewModelScope.launch(Dispatchers.IO) {
      db.categoryDao().setArchived(cat.id, !cat.isArchived)
      WidgetUpdater.refreshAll(app)
    }
  }

  fun deleteCategory(catId: Long) {
    viewModelScope.launch(Dispatchers.IO) {
      app.timerManager.handleCategoryDeleted(catId)
      db.categoryDao().deleteById(catId)
      WidgetUpdater.refreshAll(app)
    }
  }

  fun addTodo(input: TodoEditorInput) {
    viewModelScope.launch(Dispatchers.IO) {
      val order = db.todoDao().maxSortOrder() + 1
      val entity = TodoTaskEntity(
        categoryId = input.categoryId,
        title = input.title.trim(),
        note = input.note.trim(),
        dueEpochDay = input.dueEpochDay,
        dueMinuteOfDay = if (input.dueEpochDay != null) input.dueMinuteOfDay else null,
        reminderEnabled = input.dueEpochDay != null && input.dueMinuteOfDay != null && input.reminderEnabled,
        reminderOffsetMinutes = input.reminderOffsetMinutes.coerceAtLeast(0),
        reminderSound = input.reminderSound,
        isImportant = input.isImportant,
        sortOrder = order,
      )
      val id = db.todoDao().insert(entity)
      TaskReminderScheduler.sync(app, entity.copy(id = id))
      WidgetUpdater.refreshAll(app)
    }
  }

  fun updateTodo(existing: TodoTaskEntity, input: TodoEditorInput) {
    viewModelScope.launch(Dispatchers.IO) {
      val updated = existing.copy(
        title = input.title.trim(),
        note = input.note.trim(),
        categoryId = input.categoryId,
        dueEpochDay = input.dueEpochDay,
        dueMinuteOfDay = if (input.dueEpochDay != null) input.dueMinuteOfDay else null,
        reminderEnabled = input.dueEpochDay != null && input.dueMinuteOfDay != null && input.reminderEnabled,
        reminderOffsetMinutes = input.reminderOffsetMinutes.coerceAtLeast(0),
        reminderSound = input.reminderSound,
        isImportant = input.isImportant,
        updatedAt = System.currentTimeMillis(),
      )
      db.todoDao().update(updated)
      TaskReminderScheduler.sync(app, updated)
      WidgetUpdater.refreshAll(app)
    }
  }

  fun toggleTodoCompleted(todo: TodoTaskEntity) {
    viewModelScope.launch(Dispatchers.IO) {
      val next = !todo.isCompleted
      val now = System.currentTimeMillis()
      val day = JalaliCalendar.todayEpochDay()
      db.todoDao().setCompleted(todo.id, next, if (next) now else null, if (next) day else null, now)
      TaskReminderScheduler.sync(app, todo.copy(isCompleted = next))
      WidgetUpdater.refreshAll(app)
    }
  }

  fun deleteTodo(todoId: Long) {
    viewModelScope.launch(Dispatchers.IO) {
      TaskReminderScheduler.cancel(app, todoId)
      db.todoDao().deleteById(todoId)
      WidgetUpdater.refreshAll(app)
    }
  }

  fun clearAllCompleted() {
    viewModelScope.launch(Dispatchers.IO) {
      val completedIds = db.todoDao().getCompletedIds()
      completedIds.forEach { TaskReminderScheduler.cancel(app, it) }
      db.todoDao().clearAllCompleted()
      WidgetUpdater.refreshAll(app)
    }
  }

  fun addSubtodo(todoId: Long, title: String, estimatedMinutes: Int?) {
    val clean = title.trim()
    if (clean.isEmpty()) return
    viewModelScope.launch(Dispatchers.IO) {
      val order = db.subTodoDao().maxSortOrder(todoId) + 1
      db.subTodoDao().insert(
        SubTodoEntity(
          todoId = todoId,
          title = clean,
          estimatedMinutes = estimatedMinutes?.takeIf { it > 0 },
          sortOrder = order,
        ),
      )
    }
  }

  fun toggleSubtodoCompleted(sub: SubTodoEntity) {
    viewModelScope.launch(Dispatchers.IO) {
      val next = !sub.isCompleted
      val now = System.currentTimeMillis()
      val day = JalaliCalendar.todayEpochDay()
      db.subTodoDao().setCompleted(sub.id, next, if (next) now else null, if (next) day else null, now)
    }
  }

  fun updateSubtodoEstimate(sub: SubTodoEntity, estimatedMinutes: Int?) {
    viewModelScope.launch(Dispatchers.IO) {
      db.subTodoDao().update(sub.copy(estimatedMinutes = estimatedMinutes?.takeIf { it > 0 }, updatedAt = System.currentTimeMillis()))
    }
  }

  fun deleteSubtodo(id: Long) {
    viewModelScope.launch(Dispatchers.IO) { db.subTodoDao().deleteById(id) }
  }

  fun startTimerForTarget(category: CategoryEntity, todoId: Long, subtodoId: Long?) {
    app.timerManager.start(category, todoId, subtodoId)
  }

  private data class TasksDbSnapshot(
    val categories: List<CategoryEntity>,
    val todos: List<TodoTaskEntity>,
    val subtodos: List<SubTodoEntity>,
    val entries: List<com.shipmaster.app.data.db.TimeEntryEntity>,
  )
}
