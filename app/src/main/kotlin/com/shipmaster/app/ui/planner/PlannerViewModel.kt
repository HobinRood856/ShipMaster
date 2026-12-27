package com.shipmaster.app.ui.planner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.db.ActualBlockEntity
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.HabitEntity
import com.shipmaster.app.data.db.HabitLogEntity
import com.shipmaster.app.data.db.PlanBlockEntity
import com.shipmaster.app.data.db.PlanReviewStatus
import com.shipmaster.app.data.db.PlanTargetType
import com.shipmaster.app.data.db.SubTodoEntity
import com.shipmaster.app.data.db.TodoTaskEntity
import com.shipmaster.app.domain.color.SubjectColorPalette
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.jalali.JalaliDate
import com.shipmaster.app.domain.planner.PlanVsActualSummary
import com.shipmaster.app.domain.planner.PlannerAnalytics
import com.shipmaster.app.domain.planner.SubTodoProgress
import com.shipmaster.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PlannerGranularity {
  DAY,
  WEEK,
  MONTH,
}

enum class DayTimelineMode {
  PLAN,
  COMPARE,
  ACTUAL,
}

data class PlannerUiState(
  val granularity: PlannerGranularity = PlannerGranularity.DAY,
  val dayMode: DayTimelineMode = DayTimelineMode.COMPARE,
  val selectedEpochDay: Long = JalaliCalendar.todayEpochDay(),
  val todayEpochDay: Long = JalaliCalendar.todayEpochDay(),
  val dayStartHour: Int = 6,
  val dayEndHour: Int = 24,
  val autoSyncHabitPlanToLog: Boolean = true,
  val categories: List<CategoryEntity> = emptyList(),
  val todos: List<TodoTaskEntity> = emptyList(),
  val subtodos: List<SubTodoEntity> = emptyList(),
  val habits: List<HabitEntity> = emptyList(),
  val allPlans: List<PlanBlockEntity> = emptyList(),
  val allActuals: List<ActualBlockEntity> = emptyList(),
  val dayPlans: List<PlanBlockEntity> = emptyList(),
  val dayActuals: List<ActualBlockEntity> = emptyList(),
  val weekPlansByDay: Map<Long, List<PlanBlockEntity>> = emptyMap(),
  val weekActualsByDay: Map<Long, List<ActualBlockEntity>> = emptyMap(),
  val monthAdherenceByDay: Map<Long, Float> = emptyMap(),
  val monthPlanCountsByDay: Map<Long, Int> = emptyMap(),
  val daySummary: PlanVsActualSummary? = null,
  val subTodoProgressMap: Map<Long, SubTodoProgress> = emptyMap(),
) {
  val selectedDate: JalaliDate get() = JalaliCalendar.fromEpochDay(selectedEpochDay)
  val weekDays: List<Long> get() = JalaliCalendar.weekEpochDayRange(selectedDate).toList()
}

private data class CorePlannerSelection(
  val granularity: PlannerGranularity,
  val dayMode: DayTimelineMode,
  val selectedDay: Long,
  val todayDay: Long,
)

class PlannerViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as ShipMasterApp
  private val db = app.database
  private val prefs = app.preferences

  private val granularity = MutableStateFlow(PlannerGranularity.DAY)
  private val dayMode = MutableStateFlow(DayTimelineMode.COMPARE)
  private val selectedDay = MutableStateFlow(JalaliCalendar.todayEpochDay())
  private val todayDay = MutableStateFlow(JalaliCalendar.todayEpochDay())

  private val selectionFlow = combine(granularity, dayMode, selectedDay, todayDay) { g, m, s, t ->
    CorePlannerSelection(g, m, s, t)
  }

  private val catalogFlow = combine(
    db.categoryDao().observeActiveCategories(),
    db.todoDao().observeAllTodos(),
    db.subTodoDao().observeAllSubTodos(),
    db.habitDao().observeActiveHabits(),
  ) { cats, todos, subs, habits ->
    CatalogSnapshot(cats, todos, subs, habits)
  }

  private val plannerDataFlow = combine(
    db.planBlockDao().observeAll(),
    db.actualBlockDao().observeAll(),
    db.timeEntryDao().observeAllEntriesRaw(),
    prefs.settingsFlow,
  ) { plans, actuals, entries, settings ->
    PlannerDataSnapshot(plans, actuals, entries, settings.plannerDayStartHour, settings.plannerDayEndHour, settings.autoSyncHabitPlanToLog)
  }

  val uiState: StateFlow<PlannerUiState> = combine(selectionFlow, catalogFlow, plannerDataFlow) { sel, cat, data ->
    val selDate = JalaliCalendar.fromEpochDay(sel.selectedDay)
    val weekRange = JalaliCalendar.weekEpochDayRange(selDate)
    val monthRange = JalaliCalendar.monthEpochDayRange(selDate.year, selDate.month)

    val dayPlans = data.plans.filter { it.epochDay == sel.selectedDay }.sortedBy { it.startMinuteOfDay }
    val dayActuals = data.actuals.filter { it.epochDay == sel.selectedDay }.sortedBy { it.startMinuteOfDay }

    val weekPlansByDay = data.plans.filter { it.epochDay in weekRange }.groupBy { it.epochDay }
    val weekActualsByDay = data.actuals.filter { it.epochDay in weekRange }.groupBy { it.epochDay }

    val catMap = cat.categories.associate { it.id to (it.name to it.colorArgb) }
    val habitMap = cat.habits.associate { it.id to (it.name to it.colorArgb) }

    val daySummary = PlannerAnalytics.comparePlanVsActual(
      days = sel.selectedDay..sel.selectedDay,
      plans = data.plans,
      actuals = data.actuals,
      categoryNames = catMap,
      habitNames = habitMap,
      defaultStandaloneLabel = "آزاد",
      defaultDistractionLabel = "پرتی حواس",
    )

    val monthCounts = HashMap<Long, Int>()
    val monthAdherence = HashMap<Long, Float>()
    for (d in monthRange) {
      val dp = data.plans.filter { it.epochDay == d }
      if (dp.isNotEmpty()) {
        monthCounts[d] = dp.size
        val summary = PlannerAnalytics.comparePlanVsActual(
          days = d..d,
          plans = dp,
          actuals = data.actuals,
          categoryNames = catMap,
          habitNames = habitMap,
          defaultStandaloneLabel = "آزاد",
          defaultDistractionLabel = "پرتی حواس",
        )
        monthAdherence[d] = if (summary.reviewedPlans > 0) summary.adherenceRatio.coerceAtLeast(0.18f) else 0.30f
      }
    }

    val subEstimateMap = cat.subtodos.associate { it.id to it.estimatedMinutes }
    val subProgress = PlannerAnalytics.computeSubTodoProgressMap(
      subtodoIdsWithEstimate = subEstimateMap,
      planBlocks = data.plans,
      actualBlocks = data.actuals,
      timeEntries = data.timeEntries,
    )

    PlannerUiState(
      granularity = sel.granularity,
      dayMode = sel.dayMode,
      selectedEpochDay = sel.selectedDay,
      todayEpochDay = sel.todayDay,
      dayStartHour = data.dayStartHour,
      dayEndHour = data.dayEndHour,
      autoSyncHabitPlanToLog = data.autoSyncHabitPlanToLog,
      categories = cat.categories,
      todos = cat.todos,
      subtodos = cat.subtodos,
      habits = cat.habits,
      allPlans = data.plans,
      allActuals = data.actuals,
      dayPlans = dayPlans,
      dayActuals = dayActuals,
      weekPlansByDay = weekPlansByDay,
      weekActualsByDay = weekActualsByDay,
      monthAdherenceByDay = monthAdherence,
      monthPlanCountsByDay = monthCounts,
      daySummary = daySummary,
      subTodoProgressMap = subProgress,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlannerUiState())

  fun refreshToday() {
    todayDay.value = JalaliCalendar.todayEpochDay()
  }

  fun setGranularity(value: PlannerGranularity) {
    granularity.value = value
  }

  fun setDayMode(value: DayTimelineMode) {
    dayMode.value = value
  }

  fun selectDay(epochDay: Long) {
    selectedDay.value = epochDay
  }

  fun stepPeriod(delta: Int) {
    val cur = JalaliCalendar.fromEpochDay(selectedDay.value)
    selectedDay.value = when (granularity.value) {
      PlannerGranularity.DAY -> selectedDay.value + delta.toLong()
      PlannerGranularity.WEEK -> selectedDay.value + (delta * 7L)
      PlannerGranularity.MONTH -> {
        val (y, m) = JalaliCalendar.shiftMonths(cur.year, cur.month, delta)
        JalaliDate(y, m, 1).toEpochDay()
      }
    }
  }

  fun goToToday() {
    val t = JalaliCalendar.todayEpochDay()
    todayDay.value = t
    selectedDay.value = t
  }

  fun savePlanBlock(
    existingId: Long? = null,
    epochDay: Long,
    startMinute: Int,
    endMinute: Int,
    targetType: PlanTargetType,
    categoryId: Long?,
    todoId: Long?,
    subtodoId: Long?,
    habitId: Long?,
    title: String,
    note: String,
    colorArgb: Long,
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      val s = startMinute.coerceIn(0, 1425)
      val e = endMinute.coerceIn(s + 15, 1440)
      val now = System.currentTimeMillis()
      val existing = existingId?.let { db.planBlockDao().getById(it) }
      val block = PlanBlockEntity(
        id = existing?.id ?: 0L,
        epochDay = epochDay,
        startMinuteOfDay = s,
        endMinuteOfDay = e,
        targetType = targetType,
        categoryId = categoryId,
        todoId = todoId,
        subtodoId = subtodoId,
        habitId = habitId,
        title = title.trim().ifBlank { "برنامه" },
        note = note.trim(),
        colorSnapshotArgb = colorArgb,
        reviewStatus = existing?.reviewStatus ?: PlanReviewStatus.UNREVIEWED,
        reviewNote = existing?.reviewNote.orEmpty(),
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
      )
      if (existing != null) db.planBlockDao().update(block) else db.planBlockDao().insert(block)
      WidgetUpdater.refreshAll(app)
    }
  }

  fun deletePlanBlock(id: Long) {
    viewModelScope.launch(Dispatchers.IO) {
      db.planBlockDao().deleteById(id)
      WidgetUpdater.refreshAll(app)
    }
  }

  fun saveActualBlock(
    existingId: Long? = null,
    epochDay: Long,
    startMinute: Int,
    endMinute: Int,
    targetType: PlanTargetType,
    categoryId: Long?,
    todoId: Long?,
    subtodoId: Long?,
    habitId: Long?,
    title: String,
    note: String,
    colorArgb: Long,
    syncHabitLog: Boolean = false,
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      val s = startMinute.coerceIn(0, 1425)
      val e = endMinute.coerceIn(s + 5, 1440)
      val now = System.currentTimeMillis()
      val existing = existingId?.let { db.actualBlockDao().getById(it) }
      val block = ActualBlockEntity(
        id = existing?.id ?: 0L,
        epochDay = epochDay,
        startMinuteOfDay = s,
        endMinuteOfDay = e,
        planBlockId = existing?.planBlockId,
        timeEntryId = existing?.timeEntryId,
        targetType = targetType,
        categoryId = categoryId,
        todoId = todoId,
        subtodoId = subtodoId,
        habitId = habitId,
        title = title.trim().ifBlank { "فعالیت" },
        note = note.trim(),
        colorArgb = colorArgb,
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
      )
      if (existing != null) db.actualBlockDao().update(block) else db.actualBlockDao().insert(block)

      if (syncHabitLog && targetType == PlanTargetType.HABIT && habitId != null && existing == null) {
        addHabitMinutes(habitId, epochDay, block.durationMinutes, note)
      }
      WidgetUpdater.refreshAll(app)
    }
  }

  fun deleteActualBlock(id: Long) {
    viewModelScope.launch(Dispatchers.IO) {
      db.actualBlockDao().deleteById(id)
      WidgetUpdater.refreshAll(app)
    }
  }

  /**
   * Reviews a planned block with one of: DONE, PARTIAL (split time), MISSED, REPLACED.
   * Replaces any prior manual Actual blocks linked to this plan (while keeping Timer-linked ones intact).
   */
  fun submitPlanReview(
    plan: PlanBlockEntity,
    status: PlanReviewStatus,
    reviewNote: String,
    plannedMinutesSpent: Int,
    otherTargetType: PlanTargetType,
    otherCategoryId: Long?,
    otherTodoId: Long?,
    otherSubtodoId: Long?,
    otherHabitId: Long?,
    otherTitle: String,
    otherColorArgb: Long,
    syncHabitLog: Boolean,
    markSubtodoDone: Boolean,
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val actualDao = db.actualBlockDao()
      // Remove previous manual review blocks linked to this plan
      actualDao.getForPlanBlock(plan.id)
        .filter { it.timeEntryId == null }
        .forEach { actualDao.deleteById(it.id) }

      when (status) {
        PlanReviewStatus.DONE -> {
          actualDao.insert(
            ActualBlockEntity(
              epochDay = plan.epochDay,
              startMinuteOfDay = plan.startMinuteOfDay,
              endMinuteOfDay = plan.endMinuteOfDay,
              planBlockId = plan.id,
              targetType = plan.targetType,
              categoryId = plan.categoryId,
              todoId = plan.todoId,
              subtodoId = plan.subtodoId,
              habitId = plan.habitId,
              title = plan.title,
              note = reviewNote.trim(),
              colorArgb = plan.colorSnapshotArgb,
            ),
          )
          if (syncHabitLog && plan.targetType == PlanTargetType.HABIT && plan.habitId != null) {
            addHabitMinutes(plan.habitId, plan.epochDay, plan.durationMinutes, reviewNote)
          }
          if (markSubtodoDone) {
            plan.subtodoId?.let { db.subTodoDao().setCompleted(it, true, now, plan.epochDay, now) }
            if (plan.subtodoId == null) {
              plan.todoId?.let { db.todoDao().setCompleted(it, true, now, plan.epochDay, now) }
            }
          }
        }
        PlanReviewStatus.PARTIAL -> {
          val spent = plannedMinutesSpent.coerceIn(5, (plan.durationMinutes - 5).coerceAtLeast(5))
          val splitMinute = (plan.startMinuteOfDay + spent).coerceIn(plan.startMinuteOfDay + 5, plan.endMinuteOfDay)
          actualDao.insert(
            ActualBlockEntity(
              epochDay = plan.epochDay,
              startMinuteOfDay = plan.startMinuteOfDay,
              endMinuteOfDay = splitMinute,
              planBlockId = plan.id,
              targetType = plan.targetType,
              categoryId = plan.categoryId,
              todoId = plan.todoId,
              subtodoId = plan.subtodoId,
              habitId = plan.habitId,
              title = plan.title,
              note = reviewNote.trim(),
              colorArgb = plan.colorSnapshotArgb,
            ),
          )
          if (splitMinute < plan.endMinuteOfDay) {
            actualDao.insert(
              ActualBlockEntity(
                epochDay = plan.epochDay,
                startMinuteOfDay = splitMinute,
                endMinuteOfDay = plan.endMinuteOfDay,
                planBlockId = plan.id,
                targetType = otherTargetType,
                categoryId = otherCategoryId,
                todoId = otherTodoId,
                subtodoId = otherSubtodoId,
                habitId = otherHabitId,
                title = otherTitle.trim().ifBlank {
                  if (otherTargetType == PlanTargetType.DISTRACTION) "پرتی حواس" else "کار دیگر"
                },
                note = reviewNote.trim(),
                colorArgb = otherColorArgb.takeIf { it != 0L } ?: SubjectColorPalette.defaultStandaloneColorArgb,
              ),
            )
          }
          if (syncHabitLog && plan.targetType == PlanTargetType.HABIT && plan.habitId != null) {
            addHabitMinutes(plan.habitId, plan.epochDay, spent, reviewNote)
          }
          if (syncHabitLog && otherTargetType == PlanTargetType.HABIT && otherHabitId != null) {
            addHabitMinutes(otherHabitId, plan.epochDay, (plan.endMinuteOfDay - splitMinute).coerceAtLeast(0), reviewNote)
          }
          if (markSubtodoDone) {
            plan.subtodoId?.let { db.subTodoDao().setCompleted(it, true, now, plan.epochDay, now) }
          }
        }
        PlanReviewStatus.REPLACED -> {
          actualDao.insert(
            ActualBlockEntity(
              epochDay = plan.epochDay,
              startMinuteOfDay = plan.startMinuteOfDay,
              endMinuteOfDay = plan.endMinuteOfDay,
              planBlockId = plan.id,
              targetType = otherTargetType,
              categoryId = otherCategoryId,
              todoId = otherTodoId,
              subtodoId = otherSubtodoId,
              habitId = otherHabitId,
              title = otherTitle.trim().ifBlank {
                if (otherTargetType == PlanTargetType.DISTRACTION) "پرتی حواس" else "کار جایگزین"
              },
              note = reviewNote.trim(),
              colorArgb = otherColorArgb.takeIf { it != 0L } ?: SubjectColorPalette.defaultStandaloneColorArgb,
            ),
          )
          if (syncHabitLog && otherTargetType == PlanTargetType.HABIT && otherHabitId != null) {
            addHabitMinutes(otherHabitId, plan.epochDay, plan.durationMinutes, reviewNote)
          }
        }
        PlanReviewStatus.MISSED, PlanReviewStatus.UNREVIEWED -> Unit
      }

      db.planBlockDao().updateReview(plan.id, status, reviewNote.trim(), now)
      WidgetUpdater.refreshAll(app)
    }
  }

  private suspend fun addHabitMinutes(habitId: Long, epochDay: Long, minutes: Int, note: String) {
    if (minutes <= 0) return
    val existing = db.habitLogDao().getLog(habitId, epochDay)
    db.habitLogDao().upsertLog(
      HabitLogEntity(
        id = existing?.id ?: 0L,
        habitId = habitId,
        epochDay = epochDay,
        actualMinutes = ((existing?.actualMinutes ?: 0) + minutes).coerceIn(1, 1440),
        note = existing?.note?.ifBlank { note.trim() } ?: note.trim(),
        updatedAt = System.currentTimeMillis(),
      ),
    )
  }

  fun startTimerForPlan(plan: PlanBlockEntity) {
    val catId = plan.categoryId ?: return
    viewModelScope.launch(Dispatchers.IO) {
      val cat = db.categoryDao().getById(catId) ?: return@launch
      app.timerManager.start(
        category = cat,
        todoId = plan.todoId,
        subtodoId = plan.subtodoId,
        planBlockId = plan.id,
      )
    }
  }

  private data class CatalogSnapshot(
    val categories: List<CategoryEntity>,
    val todos: List<TodoTaskEntity>,
    val subtodos: List<SubTodoEntity>,
    val habits: List<HabitEntity>,
  )

  private data class PlannerDataSnapshot(
    val plans: List<PlanBlockEntity>,
    val actuals: List<ActualBlockEntity>,
    val timeEntries: List<com.shipmaster.app.data.db.TimeEntryEntity>,
    val dayStartHour: Int,
    val dayEndHour: Int,
    val autoSyncHabitPlanToLog: Boolean,
  )
}
