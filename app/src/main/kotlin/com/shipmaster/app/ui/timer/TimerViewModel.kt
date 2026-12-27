package com.shipmaster.app.ui.timer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.SubjectLogoType
import com.shipmaster.app.data.db.SubTodoEntity
import com.shipmaster.app.data.db.TimeEntryWithDetails
import com.shipmaster.app.data.db.TodoTaskEntity
import com.shipmaster.app.data.db.TodoWithDetails
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.planner.PlannerAnalytics
import com.shipmaster.app.domain.planner.SubTodoProgress
import com.shipmaster.app.service.ActiveTimerUiState
import com.shipmaster.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TimerScreenUiState(
  val categories: List<CategoryEntity> = emptyList(),
  val selectedCategory: CategoryEntity? = null,
  val selectedTodoId: Long? = null,
  val selectedSubtodoId: Long? = null,
  val todosForSelectedCategory: List<TodoWithDetails> = emptyList(),
  val allTodos: List<TodoWithDetails> = emptyList(),
  val activeTimers: Map<Long, ActiveTimerUiState> = emptyMap(),
  val todayEntries: List<TimeEntryWithDetails> = emptyList(),
  val todayTotalMs: Long = 0L,
  val subTodoProgressMap: Map<Long, SubTodoProgress> = emptyMap(),
  val autoSyncTimerToActual: Boolean = true,
) {
  val selectedTimer: ActiveTimerUiState? get() = selectedCategory?.let { activeTimers[it.id] }
  val finishSheetTimer: ActiveTimerUiState? get() = activeTimers.values.firstOrNull { it.showFinishSheet }
}

class TimerViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as ShipMasterApp
  private val db = app.database
  private val prefs = app.preferences
  private val timerManager = app.timerManager

  private val todayRange = MutableStateFlow(JalaliCalendar.dayRangeMillis(JalaliCalendar.today()))

  private val baseFlow = combine(
    db.categoryDao().observeActiveCategories(),
    db.todoDao().observeAllTodosWithDetails(),
    timerManager.activeTimers,
    prefs.settingsFlow,
  ) { cats, todos, active, settings ->
    BaseTimerSnapshot(cats, todos, active, settings.selectedCategoryId, settings.selectedTodoId, settings.selectedSubtodoId, settings.autoSyncTimerToActual)
  }

  private val analyticsFlow = combine(
    db.timeEntryDao().observeEntriesBetween(todayRange.value.first, todayRange.value.second),
    db.planBlockDao().observeAll(),
    db.actualBlockDao().observeAll(),
    db.timeEntryDao().observeAllEntriesRaw(),
  ) { todayEntries, plans, actuals, allRaw ->
    AnalyticsSnapshot(todayEntries, plans, actuals, allRaw)
  }

  val uiState: StateFlow<TimerScreenUiState> = combine(baseFlow, analyticsFlow) { base, an ->
    val selectedCat = base.categories.firstOrNull { it.id == base.selectedCategoryId } ?: base.categories.firstOrNull()
    val todosForCat = if (selectedCat != null) base.todos.filter { it.task.categoryId == selectedCat.id } else emptyList()

    val subEstimateMap = HashMap<Long, Int?>()
    for (tw in base.todos) {
      for (sub in tw.subtodos) {
        subEstimateMap[sub.id] = sub.estimatedMinutes
      }
    }
    val subProgress = PlannerAnalytics.computeSubTodoProgressMap(
      subtodoIdsWithEstimate = subEstimateMap,
      planBlocks = an.plans,
      actualBlocks = an.actuals,
      timeEntries = an.allRaw,
    )

    TimerScreenUiState(
      categories = base.categories,
      selectedCategory = selectedCat,
      selectedTodoId = base.selectedTodoId,
      selectedSubtodoId = base.selectedSubtodoId,
      todosForSelectedCategory = todosForCat,
      allTodos = base.todos,
      activeTimers = base.active,
      todayEntries = an.todayEntries,
      todayTotalMs = an.todayEntries.sumOf { it.entry.durationMs },
      subTodoProgressMap = subProgress,
      autoSyncTimerToActual = base.autoSync,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimerScreenUiState())

  fun selectCategory(categoryId: Long) {
    viewModelScope.launch { prefs.setSelectedCategoryId(categoryId) }
  }

  fun selectTodo(categoryId: Long, todoId: Long) {
    viewModelScope.launch {
      prefs.setSelectedCategoryId(categoryId)
      prefs.setSelectedTarget(todoId, null)
      timerManager.updateActiveTarget(categoryId, todoId, null)
    }
  }

  fun selectSubtodo(categoryId: Long, todoId: Long, subtodoId: Long) {
    viewModelScope.launch {
      prefs.setSelectedCategoryId(categoryId)
      prefs.setSelectedTarget(todoId, subtodoId)
      timerManager.updateActiveTarget(categoryId, todoId, subtodoId)
    }
  }

  fun clearTarget(categoryId: Long) {
    viewModelScope.launch {
      prefs.setSelectedTarget(null, null)
      timerManager.updateActiveTarget(categoryId, null, null)
    }
  }

  fun quickCreateSubtodo(categoryId: Long, todoId: Long, title: String, estimatedMinutes: Int?) {
    val clean = title.trim()
    if (clean.isEmpty()) return
    viewModelScope.launch(Dispatchers.IO) {
      val nextOrder = db.subTodoDao().maxSortOrder(todoId) + 1
      val subId = db.subTodoDao().insert(
        SubTodoEntity(
          todoId = todoId,
          title = clean,
          estimatedMinutes = estimatedMinutes?.takeIf { it > 0 },
          sortOrder = nextOrder,
        ),
      )
      prefs.setSelectedTarget(todoId, subId)
      timerManager.updateActiveTarget(categoryId, todoId, subId)
    }
  }

  fun startTimer(category: CategoryEntity, todoId: Long?, subtodoId: Long?) {
    timerManager.start(category, todoId, subtodoId)
  }

  fun pauseTimer(categoryId: Long) = timerManager.pause(categoryId)
  fun resumeTimer(categoryId: Long) = timerManager.resume(categoryId)
  fun requestFinish(categoryId: Long?) = timerManager.requestFinish(categoryId)
  fun continueFromFinish(categoryId: Long) = timerManager.resumeFromFinishSheet(categoryId)

  fun saveFinishedSession(
    categoryId: Long,
    todoId: Long?,
    subtodoId: Long?,
    note: String,
    markDone: Boolean,
    syncToActual: Boolean,
  ) {
    viewModelScope.launch {
      timerManager.saveFinishedSession(categoryId, todoId, subtodoId, note, markDone, syncToActual)
    }
  }

  fun discardSession(categoryId: Long) {
    viewModelScope.launch { timerManager.discardSession(categoryId) }
  }

  fun addCategory(
    name: String,
    colorArgb: Long,
    logoType: SubjectLogoType,
    iconKey: String?,
    imagePath: String?,
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      val order = db.categoryDao().maxSortOrder() + 1
      val id = db.categoryDao().insert(
        CategoryEntity(
          name = name,
          colorArgb = colorArgb,
          logoType = logoType,
          iconKey = iconKey,
          imagePath = imagePath,
          sortOrder = order,
        ),
      )
      prefs.setSelectedCategoryId(id)
      WidgetUpdater.refreshAll(app)
    }
  }

  private data class BaseTimerSnapshot(
    val categories: List<CategoryEntity>,
    val todos: List<TodoWithDetails>,
    val active: Map<Long, ActiveTimerUiState>,
    val selectedCategoryId: Long?,
    val selectedTodoId: Long?,
    val selectedSubtodoId: Long?,
    val autoSync: Boolean,
  )

  private data class AnalyticsSnapshot(
    val todayEntries: List<TimeEntryWithDetails>,
    val plans: List<com.shipmaster.app.data.db.PlanBlockEntity>,
    val actuals: List<com.shipmaster.app.data.db.ActualBlockEntity>,
    val allRaw: List<com.shipmaster.app.data.db.TimeEntryEntity>,
  )
}
