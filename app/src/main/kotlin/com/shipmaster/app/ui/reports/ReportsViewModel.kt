package com.shipmaster.app.ui.reports

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.db.ActualBlockEntity
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.HabitEntity
import com.shipmaster.app.data.db.HabitLogEntity
import com.shipmaster.app.data.db.PlanBlockEntity
import com.shipmaster.app.data.db.TimeEntryWithDetails
import com.shipmaster.app.data.db.TodoTaskEntity
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.jalali.JalaliDate
import com.shipmaster.app.domain.planner.PlanVsActualSummary
import com.shipmaster.app.domain.planner.PlannerAnalytics
import com.shipmaster.app.domain.stats.HabitStatsCalculator
import com.shipmaster.app.domain.stats.TodoStatsCalculator
import com.shipmaster.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ReportTab {
  COMPARE,
  TIME,
  TASKS,
  HABITS,
}

enum class ReportPeriod {
  DAILY,
  WEEKLY,
  MONTHLY,
  YEARLY,
}

data class ReportsUiState(
  val tab: ReportTab = ReportTab.COMPARE,
  val period: ReportPeriod = ReportPeriod.WEEKLY,
  val anchorEpochDay: Long = JalaliCalendar.todayEpochDay(),
  val todayEpochDay: Long = JalaliCalendar.todayEpochDay(),
  val categories: List<CategoryEntity> = emptyList(),
  val habits: List<HabitEntity> = emptyList(),
  val planVsActual: PlanVsActualSummary? = null,
  val periodEntries: List<TimeEntryWithDetails> = emptyList(),
  val timeTotalMs: Long = 0L,
  val timeByCategoryMs: List<Pair<CategoryEntity, Long>> = emptyList(),
  val todos: List<TodoTaskEntity> = emptyList(),
  val habitLogs: List<HabitLogEntity> = emptyList(),
  val todoRatiosByDay: Map<Long, Float> = emptyMap(),
  val habitRatiosByDay: Map<Long, Float> = emptyMap(),
  val todoCompletedCount: Int = 0,
  val habitTotalMinutes: Int = 0,
  val dayRange: LongRange = JalaliCalendar.todayEpochDay()..JalaliCalendar.todayEpochDay(),
) {
  val anchorDate: JalaliDate get() = JalaliCalendar.fromEpochDay(anchorEpochDay)
}

class ReportsViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as ShipMasterApp
  private val db = app.database

  private val tab = MutableStateFlow(ReportTab.COMPARE)
  private val period = MutableStateFlow(ReportPeriod.WEEKLY)
  private val anchorDay = MutableStateFlow(JalaliCalendar.todayEpochDay())

  private val controlFlow = combine(tab, period, anchorDay) { t, p, d -> Triple(t, p, d) }

  private val catalogAndTodos = combine(
    db.categoryDao().observeActiveCategories(),
    db.habitDao().observeActiveHabits(),
    db.todoDao().observeAllTodos(),
    db.habitLogDao().observeAllLogs(),
  ) { cats, habits, todos, logs -> CatalogAndActivity(cats, habits, todos, logs) }

  private val plannerAndTime = combine(
    db.planBlockDao().observeAll(),
    db.actualBlockDao().observeAll(),
    db.timeEntryDao().observeEntriesBetween(0L, Long.MAX_VALUE / 2),
  ) { plans, actuals, entries -> PlannerAndTime(plans, actuals, entries) }

  val uiState: StateFlow<ReportsUiState> = combine(controlFlow, catalogAndTodos, plannerAndTime) { (t, p, anchor), cat, pt ->
    val today = JalaliCalendar.todayEpochDay()
    val aDate = JalaliCalendar.fromEpochDay(anchor)
    val range = when (p) {
      ReportPeriod.DAILY -> anchor..anchor
      ReportPeriod.WEEKLY -> JalaliCalendar.weekEpochDayRange(aDate)
      ReportPeriod.MONTHLY -> JalaliCalendar.monthEpochDayRange(aDate.year, aDate.month)
      ReportPeriod.YEARLY -> JalaliCalendar.yearEpochDayRange(aDate.year)
    }

    val catMap = cat.categories.associate { it.id to (it.name to it.colorArgb) }
    val habitMap = cat.habits.associate { it.id to (it.name to it.colorArgb) }

    val comparison = PlannerAnalytics.comparePlanVsActual(
      days = range,
      plans = pt.plans,
      actuals = pt.actuals,
      categoryNames = catMap,
      habitNames = habitMap,
      defaultStandaloneLabel = "آزاد",
      defaultDistractionLabel = "پرتی حواس",
    )

    val (startMs, endMs) = JalaliCalendar.epochRangeToMillis(range)
    val periodEntries = pt.entries.filter { it.entry.startEpochMs in startMs until endMs }
    val timeTotal = periodEntries.sumOf { it.entry.durationMs }
    val timeByCat = cat.categories.mapNotNull { c ->
      val sum = periodEntries.filter { it.entry.categoryId == c.id }.sumOf { it.entry.durationMs }
      if (sum > 0L) c to sum else null
    }.sortedByDescending { it.second }

    val todoCounts = TodoStatsCalculator.completedCountByDay(cat.todos, null, range)
    val todoRatios = TodoStatsCalculator.ratiosFromCounts(todoCounts, minPeak = 3)

    val habitLookup = HabitStatsCalculator.buildLogLookup(cat.habitLogs)
    val habitRatios = HashMap<Long, Float>()
    var habitTotalMins = 0
    for (d in range) {
      val r = HabitStatsCalculator.overallDayRatio(d, cat.habits, habitLookup)
      if (r > 0f) habitRatios[d] = r
      habitTotalMins += HabitStatsCalculator.overallDayMinutes(d, cat.habits, habitLookup)
    }

    ReportsUiState(
      tab = t,
      period = p,
      anchorEpochDay = anchor,
      todayEpochDay = today,
      categories = cat.categories,
      habits = cat.habits,
      planVsActual = comparison,
      periodEntries = periodEntries,
      timeTotalMs = timeTotal,
      timeByCategoryMs = timeByCat,
      todos = cat.todos,
      habitLogs = cat.habitLogs,
      todoRatiosByDay = todoRatios,
      habitRatiosByDay = habitRatios,
      todoCompletedCount = todoCounts.values.sum(),
      habitTotalMinutes = habitTotalMins,
      dayRange = range,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

  fun setTab(value: ReportTab) {
    tab.value = value
  }

  fun setPeriod(value: ReportPeriod) {
    period.value = value
  }

  fun stepPeriod(delta: Int) {
    val cur = JalaliCalendar.fromEpochDay(anchorDay.value)
    anchorDay.value = when (period.value) {
      ReportPeriod.DAILY -> anchorDay.value + delta.toLong()
      ReportPeriod.WEEKLY -> anchorDay.value + (delta * 7L)
      ReportPeriod.MONTHLY -> {
        val (y, m) = JalaliCalendar.shiftMonths(cur.year, cur.month, delta)
        JalaliDate(y, m, 1).toEpochDay()
      }
      ReportPeriod.YEARLY -> JalaliDate(cur.year + delta, 1, 1).toEpochDay()
    }
  }

  fun goToToday() {
    anchorDay.value = JalaliCalendar.todayEpochDay()
  }

  fun deleteTimeEntry(entryId: Long) {
    viewModelScope.launch(Dispatchers.IO) {
      db.actualBlockDao().deleteByTimeEntryId(entryId)
      db.timeEntryDao().deleteById(entryId)
      WidgetUpdater.refreshAll(app)
    }
  }

  suspend fun loadAllEntriesForExport(): List<TimeEntryWithDetails> =
    db.timeEntryDao().getAllEntriesChronological()

  private data class CatalogAndActivity(
    val categories: List<CategoryEntity>,
    val habits: List<HabitEntity>,
    val todos: List<TodoTaskEntity>,
    val habitLogs: List<HabitLogEntity>,
  )

  private data class PlannerAndTime(
    val plans: List<PlanBlockEntity>,
    val actuals: List<ActualBlockEntity>,
    val entries: List<TimeEntryWithDetails>,
  )
}
