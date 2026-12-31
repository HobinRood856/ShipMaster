package com.shipmaster.app.ui.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.shipmaster.app.data.db.ActualBlockEntity
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.HabitEntity
import com.shipmaster.app.data.db.PlanBlockEntity
import com.shipmaster.app.data.db.PlanReviewStatus
import com.shipmaster.app.data.db.PlanTargetType
import com.shipmaster.app.data.db.SubTodoEntity
import com.shipmaster.app.data.db.SubjectLogoType
import com.shipmaster.app.data.db.TimeEntryEntity
import com.shipmaster.app.data.db.TimeEntryWithDetails
import com.shipmaster.app.data.db.TodoTaskEntity
import com.shipmaster.app.data.db.TodoWithDetails
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.data.prefs.ThemeMode
import com.shipmaster.app.data.prefs.TodoSortMode
import com.shipmaster.app.data.prefs.TodoViewType
import com.shipmaster.app.domain.filter.TodoFilterEngine
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.jalali.JalaliDate
import com.shipmaster.app.domain.planner.PlannerAnalytics
import com.shipmaster.app.domain.planner.SubTodoProgress
import com.shipmaster.app.service.ActiveTimerUiState
import com.shipmaster.app.ui.habits.HabitsScreen
import com.shipmaster.app.ui.habits.HabitsUiState
import com.shipmaster.app.ui.habits.TodayHabitItem
import com.shipmaster.app.ui.i18n.LocalAppLanguage
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.i18n.stringsFor
import com.shipmaster.app.ui.planner.DayTimelineMode
import com.shipmaster.app.ui.planner.PlannerGranularity
import com.shipmaster.app.ui.planner.PlannerScreen
import com.shipmaster.app.ui.planner.PlannerUiState
import com.shipmaster.app.ui.reports.ReportPeriod
import com.shipmaster.app.ui.reports.ReportTab
import com.shipmaster.app.ui.reports.ReportsScreen
import com.shipmaster.app.ui.reports.ReportsUiState
import com.shipmaster.app.ui.tasks.TasksScreen
import com.shipmaster.app.ui.tasks.TasksUiState
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.ShipMasterTheme
import com.shipmaster.app.ui.timer.TimerScreen
import com.shipmaster.app.ui.timer.TimerScreenUiState

private object SampleData {
  // Saturday 1405/10/06 (2026-12-26) anchor so weekly grid looks full & natural
  val today: JalaliDate = JalaliDate(1405, 10, 6)
  val todayEpoch: Long = today.toEpochDay()
  val dayStartMs: Long = JalaliCalendar.dayRangeMillis(today).first

  val catCode = CategoryEntity(1L, "برنامه‌نویسی", 0xFF2563EBL, SubjectLogoType.ICON, "code", sortOrder = 0)
  val catWork = CategoryEntity(2L, "کار و پروژه", 0xFF8B5CF6L, SubjectLogoType.ICON, "work", sortOrder = 1)
  val catStudy = CategoryEntity(3L, "مطالعه و زبان", 0xFFF97316L, SubjectLogoType.ICON, "school", sortOrder = 2)
  val catPersonal = CategoryEntity(4L, "شخصی", 0xFF10B981L, SubjectLogoType.ICON, "home", sortOrder = 3)
  val categories = listOf(catCode, catWork, catStudy, catPersonal)

  val hRead = HabitEntity(1L, "کتاب خواندن", 0xFF16A34AL, SubjectLogoType.ICON, "book", targetMinutes = 30, sortOrder = 0)
  val hWorkout = HabitEntity(2L, "ورزش", 0xFF2563EBL, SubjectLogoType.ICON, "fitness", targetMinutes = 45, sortOrder = 1)
  val hMeditate = HabitEntity(3L, "مدیتیشن", 0xFF8B5CF6L, SubjectLogoType.ICON, "meditate", targetMinutes = 15, sortOrder = 2)
  val hLang = HabitEntity(4L, "یادگیری زبان", 0xFFF97316L, SubjectLogoType.ICON, "translate", targetMinutes = 25, sortOrder = 3)
  val hWalk = HabitEntity(5L, "پیاده‌روی", 0xFF0EA5E9L, SubjectLogoType.ICON, "walk", targetMinutes = 30, sortOrder = 4)
  val habits = listOf(hRead, hWorkout, hMeditate, hLang, hWalk)

  val todo1 = TodoTaskEntity(1L, 1L, "انتشار نسخه جدید ناخدا", dueEpochDay = todayEpoch, isImportant = true)
  val todo2 = TodoTaskEntity(2L, 2L, "جلسه و تحویل طراحی داشبورد", dueEpochDay = todayEpoch)
  val todo3 = TodoTaskEntity(3L, 3L, "مرور فصل چهارم کتاب", dueEpochDay = todayEpoch)
  val todo4 = TodoTaskEntity(4L, 4L, "خرید مایحتاج هفته", dueEpochDay = todayEpoch + 1L)
  val todo5 = TodoTaskEntity(5L, 1L, "مستندسازی API جدید", dueEpochDay = todayEpoch - 1L, isCompleted = true, completedEpochDay = todayEpoch)
  val todos = listOf(todo1, todo2, todo3, todo4, todo5)

  val sub1 = SubTodoEntity(1L, 1L, "طراحی ویجت‌های واکنش‌گرا", estimatedMinutes = 100)
  val sub2 = SubTodoEntity(2L, 1L, "تست فونت فارسی و حالت OLED", estimatedMinutes = 45, isCompleted = true, completedEpochDay = todayEpoch)
  val sub3 = SubTodoEntity(3L, 2L, "بازبینی نمودارهای مقایسه", estimatedMinutes = 60)
  val sub4 = SubTodoEntity(4L, 3L, "خلاصه‌نویسی نکات کلیدی", estimatedMinutes = 50)
  val subtodos = listOf(sub1, sub2, sub3, sub4)

  val progressMap = mapOf(
    1L to SubTodoProgress(1L, estimatedMinutes = 100, plannedMinutes = 90, actualMinutes = 80),
    2L to SubTodoProgress(2L, estimatedMinutes = 45, plannedMinutes = 45, actualMinutes = 45),
    3L to SubTodoProgress(3L, estimatedMinutes = 60, plannedMinutes = 60, actualMinutes = 35),
    4L to SubTodoProgress(4L, estimatedMinutes = 50, plannedMinutes = 30, actualMinutes = 25),
  )

  val dayPlans = listOf(
    PlanBlockEntity(1L, todayEpoch, 8 * 60 + 30, 9 * 60 + 15, PlanTargetType.HABIT, habitId = 2L, title = "ورزش صبحگاهی", colorSnapshotArgb = 0xFF2563EBL, reviewStatus = PlanReviewStatus.DONE),
    PlanBlockEntity(2L, todayEpoch, 9 * 60 + 30, 11 * 60, PlanTargetType.SUBTODO, categoryId = 1L, todoId = 1L, subtodoId = 1L, title = "طراحی ویجت‌های واکنش‌گرا", colorSnapshotArgb = 0xFF2563EBL, reviewStatus = PlanReviewStatus.DONE),
    PlanBlockEntity(3L, todayEpoch, 11 * 60 + 15, 12 * 60 + 15, PlanTargetType.SUBTODO, categoryId = 2L, todoId = 2L, subtodoId = 3L, title = "بازبینی نمودارهای مقایسه", colorSnapshotArgb = 0xFF8B5CF6L, reviewStatus = PlanReviewStatus.PARTIAL, reviewNote = "نصف زمان صرف جلسه اضطراری شد"),
    PlanBlockEntity(4L, todayEpoch, 13 * 60, 14 * 60, PlanTargetType.STANDALONE, title = "ناهار و استراحت", colorSnapshotArgb = 0xFF64748BL, reviewStatus = PlanReviewStatus.DONE),
    PlanBlockEntity(5L, todayEpoch, 15 * 60, 16 * 60, PlanTargetType.SUBTODO, categoryId = 3L, todoId = 3L, subtodoId = 4L, title = "مطالعه و خلاصه‌نویسی", colorSnapshotArgb = 0xFFF97316L, reviewStatus = PlanReviewStatus.DONE),
    PlanBlockEntity(6L, todayEpoch, 16 * 60 + 30, 17 * 60 + 15, PlanTargetType.HABIT, habitId = 1L, title = "کتاب خواندن", colorSnapshotArgb = 0xFF16A34AL, reviewStatus = PlanReviewStatus.UNREVIEWED),
  )

  val dayActuals = listOf(
    ActualBlockEntity(1L, todayEpoch, 8 * 60 + 30, 9 * 60 + 15, planBlockId = 1L, targetType = PlanTargetType.HABIT, habitId = 2L, title = "ورزش صبحگاهی", colorArgb = 0xFF2563EBL),
    ActualBlockEntity(2L, todayEpoch, 9 * 60 + 30, 11 * 60, planBlockId = 2L, targetType = PlanTargetType.SUBTODO, categoryId = 1L, todoId = 1L, subtodoId = 1L, title = "ویجت‌های واکنش‌گرا", colorArgb = 0xFF2563EBL),
    ActualBlockEntity(3L, todayEpoch, 11 * 60 + 15, 11 * 60 + 45, planBlockId = 3L, targetType = PlanTargetType.SUBTODO, categoryId = 2L, todoId = 2L, subtodoId = 3L, title = "نمودارهای مقایسه", colorArgb = 0xFF8B5CF6L),
    ActualBlockEntity(4L, todayEpoch, 11 * 60 + 45, 12 * 60 + 15, planBlockId = 3L, targetType = PlanTargetType.DISTRACTION, title = "شبکه اجتماعی", colorArgb = 0xFFEF4444L),
    ActualBlockEntity(5L, todayEpoch, 13 * 60, 14 * 60, planBlockId = 4L, targetType = PlanTargetType.STANDALONE, title = "ناهار و استراحت", colorArgb = 0xFF64748BL),
    ActualBlockEntity(6L, todayEpoch, 15 * 60, 16 * 60, planBlockId = 5L, targetType = PlanTargetType.SUBTODO, categoryId = 3L, todoId = 3L, subtodoId = 4L, title = "مطالعه و خلاصه‌نویسی", colorArgb = 0xFFF97316L),
  )

  val weekDays = JalaliCalendar.weekEpochDayRange(today).toList()
  private val otherWeekDays = weekDays.filter { it != todayEpoch }

  val weekPlans: List<PlanBlockEntity> = buildList {
    addAll(dayPlans)
    otherWeekDays.forEachIndexed { i, day ->
      val codeId = 100L + i * 10
      val lunchId = 101L + i * 10
      val workId = 102L + i * 10
      val habitId = 103L + i * 10
      val isWorkMissed = i == 2
      val isWorkPartial = i == 4
      val isHabitReading = i % 2 == 0
      add(PlanBlockEntity(codeId, day, 9 * 60, 11 * 60, PlanTargetType.SUBTODO, categoryId = 1L, title = "کدنویسی عمیق", colorSnapshotArgb = 0xFF2563EBL, reviewStatus = PlanReviewStatus.DONE))
      add(PlanBlockEntity(lunchId, day, 12 * 60 + 30, 13 * 60 + 30, PlanTargetType.STANDALONE, title = "ناهار", colorSnapshotArgb = 0xFF64748BL, reviewStatus = PlanReviewStatus.DONE))
      add(
        PlanBlockEntity(
          workId,
          day,
          14 * 60 + (i % 2) * 30,
          16 * 60,
          PlanTargetType.SUBTODO,
          categoryId = 2L,
          title = "پروژه تیمی",
          colorSnapshotArgb = 0xFF8B5CF6L,
          reviewStatus = when {
            isWorkMissed -> PlanReviewStatus.MISSED
            isWorkPartial -> PlanReviewStatus.PARTIAL
            else -> PlanReviewStatus.DONE
          },
          reviewNote = when {
            isWorkMissed -> "جلسه پیش‌بینی‌نشده"
            isWorkPartial -> "نصف زمان صرف پشتیبانی شد"
            else -> ""
          },
        ),
      )
      add(
        PlanBlockEntity(
          habitId,
          day,
          17 * 60,
          18 * 60,
          PlanTargetType.HABIT,
          habitId = if (isHabitReading) 1L else 4L,
          title = if (isHabitReading) "کتاب خواندن" else "زبان",
          colorSnapshotArgb = if (isHabitReading) 0xFF16A34AL else 0xFFF97316L,
          reviewStatus = if (i == 5) PlanReviewStatus.UNREVIEWED else PlanReviewStatus.DONE,
        ),
      )
    }
  }

  val weekActuals: List<ActualBlockEntity> = buildList {
    addAll(dayActuals)
    otherWeekDays.forEachIndexed { i, day ->
      val codeId = 100L + i * 10
      val lunchId = 101L + i * 10
      val workId = 102L + i * 10
      val habitId = 103L + i * 10
      val isWorkMissed = i == 2
      val isWorkPartial = i == 4
      val isHabitReading = i % 2 == 0
      val workStart = 14 * 60 + (i % 2) * 30
      add(ActualBlockEntity(200L + i * 10, day, 9 * 60, 10 * 60 + 50, planBlockId = codeId, targetType = PlanTargetType.SUBTODO, categoryId = 1L, title = "کدنویسی عمیق", colorArgb = 0xFF2563EBL))
      add(ActualBlockEntity(201L + i * 10, day, 12 * 60 + 30, 13 * 60 + 30, planBlockId = lunchId, targetType = PlanTargetType.STANDALONE, title = "ناهار", colorArgb = 0xFF64748BL))
      when {
        isWorkMissed -> {
          add(ActualBlockEntity(202L + i * 10, day, workStart, workStart + 45, targetType = PlanTargetType.DISTRACTION, title = "پرتی حواس", colorArgb = 0xFFEF4444L))
        }
        isWorkPartial -> {
          add(ActualBlockEntity(202L + i * 10, day, workStart, workStart + 60, planBlockId = workId, targetType = PlanTargetType.SUBTODO, categoryId = 2L, title = "پروژه تیمی", colorArgb = 0xFF8B5CF6L))
          add(ActualBlockEntity(204L + i * 10, day, workStart + 60, 16 * 60, planBlockId = workId, targetType = PlanTargetType.DISTRACTION, title = "پرتی حواس", colorArgb = 0xFFEF4444L))
        }
        else -> {
          add(ActualBlockEntity(202L + i * 10, day, workStart, 16 * 60, planBlockId = workId, targetType = PlanTargetType.SUBTODO, categoryId = 2L, title = "پروژه تیمی", colorArgb = 0xFF8B5CF6L))
        }
      }
      if (i != 5) {
        add(
          ActualBlockEntity(
            203L + i * 10,
            day,
            17 * 60,
            18 * 60,
            planBlockId = habitId,
            targetType = PlanTargetType.HABIT,
            habitId = if (isHabitReading) 1L else 4L,
            title = if (isHabitReading) "کتاب خواندن" else "زبان",
            colorArgb = if (isHabitReading) 0xFF16A34AL else 0xFFF97316L,
          ),
        )
      }
    }
  }

  val catMap = categories.associate { it.id to (it.name to it.colorArgb) }
  val habitMap = habits.associate { it.id to (it.name to it.colorArgb) }

  val daySummary = PlannerAnalytics.comparePlanVsActual(
    days = todayEpoch..todayEpoch,
    plans = dayPlans,
    actuals = dayActuals,
    categoryNames = catMap,
    habitNames = habitMap,
    defaultStandaloneLabel = "آزاد",
    defaultDistractionLabel = "پرتی حواس",
  )

  val weekSummary = PlannerAnalytics.comparePlanVsActual(
    days = weekDays.first()..weekDays.last(),
    plans = weekPlans,
    actuals = weekActuals,
    categoryNames = catMap,
    habitNames = habitMap,
    defaultStandaloneLabel = "آزاد",
    defaultDistractionLabel = "پرتی حواس",
  )

  val todayEntries = listOf(
    TimeEntryWithDetails(
      entry = TimeEntryEntity(1L, 1L, dayStartMs + (9 * 60 + 30) * 60_000L, dayStartMs + 11 * 60 * 60_000L, 90 * 60_000L, "ساخت تایم‌لاین مقایسه", 1L, 1L, categoryNameSnapshot = "برنامه‌نویسی", taskTitleSnapshot = todo1.title, subtodoTitleSnapshot = sub1.title, colorSnapshotArgb = 0xFF2563EBL),
      category = catCode, task = todo1, subtodo = sub1,
    ),
    TimeEntryWithDetails(
      entry = TimeEntryEntity(2L, 3L, dayStartMs + 15 * 60 * 60_000L, dayStartMs + 16 * 60 * 60_000L, 60 * 60_000L, "یادداشت‌برداری فصل ۴", 3L, 4L, categoryNameSnapshot = "مطالعه و زبان", taskTitleSnapshot = todo3.title, subtodoTitleSnapshot = sub4.title, colorSnapshotArgb = 0xFFF97316L),
      category = catStudy, task = todo3, subtodo = sub4,
    ),
    TimeEntryWithDetails(
      entry = TimeEntryEntity(3L, 2L, dayStartMs + (11 * 60 + 15) * 60_000L, dayStartMs + (11 * 60 + 50) * 60_000L, 35 * 60_000L, "بررسی نمودارها", 2L, 3L, categoryNameSnapshot = "کار و پروژه", taskTitleSnapshot = todo2.title, subtodoTitleSnapshot = sub3.title, colorSnapshotArgb = 0xFF8B5CF6L),
      category = catWork, task = todo2, subtodo = sub3,
    ),
  )

  val todosWithDetails = listOf(
    TodoWithDetails(todo1, catCode, listOf(sub1, sub2)),
    TodoWithDetails(todo2, catWork, listOf(sub3)),
    TodoWithDetails(todo3, catStudy, listOf(sub4)),
    TodoWithDetails(todo4, catPersonal, emptyList()),
  )
}

@Composable
private fun PreviewFrame(
  dark: Boolean,
  selectedTabIndex: Int,
  content: @Composable (PaddingValues) -> Unit,
) {
  val strings = stringsFor(AppLanguage.PERSIAN)
  ShipMasterTheme(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT, language = AppLanguage.PERSIAN) {
    CompositionLocalProvider(
      LocalStrings provides strings,
      LocalAppLanguage provides AppLanguage.PERSIAN,
      LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
      val palette = LocalShipMasterPalette.current
      Scaffold(
        containerColor = palette.background,
        bottomBar = {
          Surface(color = palette.surface, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
              HorizontalDivider(color = palette.border.copy(alpha = 0.85f))
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                val items = listOf(
                  strings.navPlanner to Icons.Outlined.CalendarToday,
                  strings.navTimer to Icons.Outlined.Timer,
                  strings.navTasks to Icons.Outlined.CheckCircle,
                  strings.navHabits to Icons.Outlined.Loop,
                  strings.navReports to Icons.Outlined.BarChart,
                )
                items.forEachIndexed { idx, (label, icon) ->
                  val selected = idx == selectedTabIndex
                  val tint = if (selected) palette.monoPrimary else palette.textMuted
                  Column(
                    modifier = Modifier.weight(1f).height(54.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                  ) {
                    Box(
                      modifier = Modifier.width(46.dp).height(28.dp).clip(RoundedCornerShape(100.dp)).background(if (selected) palette.monoSoft else Color.Transparent),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
                    }
                    Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium), color = tint)
                  }
                }
              }
            }
          }
        },
      ) { innerPadding ->
        content(innerPadding)
      }
    }
  }
}

@Preview(name = "01_Planner_Compare_Dark", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Shot01PlannerCompareDark() {
  PreviewFrame(dark = true, selectedTabIndex = 0) { pad ->
    PlannerScreen(
      uiState = PlannerUiState(
        granularity = PlannerGranularity.DAY,
        dayMode = DayTimelineMode.COMPARE,
        selectedEpochDay = SampleData.todayEpoch,
        todayEpochDay = SampleData.todayEpoch,
        dayStartHour = 8,
        dayEndHour = 19,
        categories = SampleData.categories,
        todos = SampleData.todos,
        subtodos = SampleData.subtodos,
        habits = SampleData.habits,
        allPlans = SampleData.weekPlans,
        allActuals = SampleData.weekActuals,
        dayPlans = SampleData.dayPlans,
        dayActuals = SampleData.dayActuals,
        weekPlansByDay = SampleData.weekPlans.groupBy { it.epochDay },
        weekActualsByDay = SampleData.weekActuals.groupBy { it.epochDay },
        daySummary = SampleData.daySummary,
        subTodoProgressMap = SampleData.progressMap,
      ),
      activeTimers = mapOf(1L to ActiveTimerUiState(SampleData.catCode, 1L, 1L, isRunning = true, elapsedMs = (84 * 60 + 18) * 1000L)),
      onOpenSettings = {}, onOpenTimerTab = {}, onSelectGranularity = {}, onSelectDayMode = {},
      onSelectDay = {}, onStepPeriod = {}, onGoToToday = {},
      onSavePlan = { _, _, _, _, _, _ -> }, onDeletePlan = {},
      onSaveActual = { _, _, _, _, _, _, _ -> }, onDeleteActual = {},
      onSubmitReview = { _, _, _, _, _, _, _ -> }, onStartTimerForPlan = {},
      contentPadding = pad,
    )
  }
}

@Preview(name = "02_Planner_Week_Light", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Shot02PlannerWeekLight() {
  PreviewFrame(dark = false, selectedTabIndex = 0) { pad ->
    PlannerScreen(
      uiState = PlannerUiState(
        granularity = PlannerGranularity.WEEK,
        dayMode = DayTimelineMode.COMPARE,
        selectedEpochDay = SampleData.todayEpoch,
        todayEpochDay = SampleData.todayEpoch,
        dayStartHour = 8,
        dayEndHour = 20,
        categories = SampleData.categories,
        todos = SampleData.todos,
        subtodos = SampleData.subtodos,
        habits = SampleData.habits,
        allPlans = SampleData.weekPlans,
        allActuals = SampleData.weekActuals,
        dayPlans = SampleData.dayPlans,
        dayActuals = SampleData.dayActuals,
        weekPlansByDay = SampleData.weekPlans.groupBy { it.epochDay },
        weekActualsByDay = SampleData.weekActuals.groupBy { it.epochDay },
        daySummary = SampleData.daySummary,
        subTodoProgressMap = SampleData.progressMap,
      ),
      activeTimers = emptyMap(),
      onOpenSettings = {}, onOpenTimerTab = {}, onSelectGranularity = {}, onSelectDayMode = {},
      onSelectDay = {}, onStepPeriod = {}, onGoToToday = {},
      onSavePlan = { _, _, _, _, _, _ -> }, onDeletePlan = {},
      onSaveActual = { _, _, _, _, _, _, _ -> }, onDeleteActual = {},
      onSubmitReview = { _, _, _, _, _, _, _ -> }, onStartTimerForPlan = {},
      contentPadding = pad,
    )
  }
}

@Preview(name = "03_Timer_Focus_Dark", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Shot03TimerFocusDark() {
  PreviewFrame(dark = true, selectedTabIndex = 1) { pad ->
    TimerScreen(
      uiState = TimerScreenUiState(
        categories = SampleData.categories,
        selectedCategory = SampleData.catCode,
        selectedTodoId = 1L,
        selectedSubtodoId = 1L,
        todosForSelectedCategory = SampleData.todosWithDetails.filter { it.task.categoryId == 1L },
        allTodos = SampleData.todosWithDetails,
        activeTimers = mapOf(1L to ActiveTimerUiState(SampleData.catCode, 1L, 1L, isRunning = true, elapsedMs = (84 * 60 + 18) * 1000L)),
        todayEntries = SampleData.todayEntries,
        todayTotalMs = SampleData.todayEntries.sumOf { it.entry.durationMs },
        subTodoProgressMap = SampleData.progressMap,
      ),
      onOpenSettings = {}, onSelectCategory = {}, onSelectTodo = { _, _ -> },
      onSelectSubtodo = { _, _, _ -> }, onClearTarget = {}, onStartTimer = { _, _, _ -> },
      onPauseTimer = {}, onResumeTimer = {}, onRequestFinish = {}, onContinueFromFinish = {},
      onSaveFinished = { _, _, _, _, _, _ -> }, onDiscardSession = {}, onAddCategory = { _, _, _, _, _ -> },
      contentPadding = pad,
    )
  }
}

@Preview(name = "04_Tasks_Light", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Shot04TasksLight() {
  val filtered = TodoFilterEngine.filter(
    items = SampleData.todos,
    subtodosByTodo = SampleData.subtodos.groupBy { it.todoId },
    categories = SampleData.categories,
    viewType = TodoViewType.ALL,
    categoryId = null,
    showCompleted = true,
    sortMode = TodoSortMode.SMART,
    todayEpochDay = SampleData.todayEpoch,
  )
  PreviewFrame(dark = false, selectedTabIndex = 2) { pad ->
    TasksScreen(
      uiState = TasksUiState(
        todayEpochDay = SampleData.todayEpoch,
        viewType = TodoViewType.ALL,
        activeCategories = SampleData.categories,
        allCategories = SampleData.categories,
        filtered = filtered,
        pendingCountByCat = mapOf(1L to 1, 2L to 1, 3L to 1, 4L to 1),
        totalMinutesByCat = mapOf(1L to 240, 2L to 135, 3L to 110, 4L to 45),
        subTodoProgressMap = SampleData.progressMap,
      ),
      onOpenSettings = {}, onJumpToTimer = {}, onJumpToPlanner = {},
      onSelectView = { _, _ -> }, onToggleShowCompleted = {}, onCycleSort = {},
      onAddCategory = { _, _, _, _, _ -> }, onUpdateCategory = { _, _, _, _, _, _ -> },
      onDeleteCategory = {}, onAddTodo = { _, _, _, _, _, _ -> },
      onUpdateTodo = { _, _, _, _, _, _, _ -> }, onToggleTodo = {}, onDeleteTodo = {},
      onClearCompleted = {}, onAddSubtodo = { _, _, _ -> }, onToggleSubtodo = {},
      onDeleteSubtodo = {}, onStartTimerForTarget = { _, _, _ -> },
      contentPadding = pad,
    )
  }
}

@Preview(name = "05_Habits_Dark", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Shot05HabitsDark() {
  PreviewFrame(dark = true, selectedTabIndex = 3) { pad ->
    HabitsScreen(
      uiState = HabitsUiState(
        todayEpochDay = SampleData.todayEpoch,
        items = listOf(
          TodayHabitItem(SampleData.hRead, 30, 1f, true, "", 18, 29),
          TodayHabitItem(SampleData.hWorkout, 45, 1f, true, "", 12, 21),
          TodayHabitItem(SampleData.hMeditate, 15, 1f, true, "", 24, 24),
          TodayHabitItem(SampleData.hLang, 20, 0.8f, false, "", 9, 14),
          TodayHabitItem(SampleData.hWalk, 15, 0.5f, false, "", 5, 11),
        ),
        allHabits = SampleData.habits,
        categories = SampleData.categories,
        doneCount = 3,
        overallProgress = 0.86f,
      ),
      onOpenSettings = {}, onLogToday = { _, _, _ -> },
      onAddHabit = { _, _, _, _, _, _, _ -> },
      onUpdateHabit = { _, _, _, _, _, _, _, _ -> },
      onDeleteHabit = {},
      contentPadding = pad,
    )
  }
}

@Preview(name = "06_Reports_Compare_Light", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Shot06ReportsCompareLight() {
  PreviewFrame(dark = false, selectedTabIndex = 4) { pad ->
    ReportsScreen(
      uiState = ReportsUiState(
        tab = ReportTab.COMPARE,
        period = ReportPeriod.WEEKLY,
        anchorEpochDay = SampleData.todayEpoch,
        todayEpochDay = SampleData.todayEpoch,
        categories = SampleData.categories,
        habits = SampleData.habits,
        planVsActual = SampleData.weekSummary,
        periodEntries = SampleData.todayEntries,
        timeTotalMs = SampleData.todayEntries.sumOf { it.entry.durationMs },
        timeByCategoryMs = listOf(SampleData.catCode to 90 * 60_000L, SampleData.catStudy to 60 * 60_000L, SampleData.catWork to 35 * 60_000L),
        todos = SampleData.todos,
        dayRange = SampleData.weekDays.first()..SampleData.weekDays.last(),
      ),
      onOpenSettings = {}, onSelectTab = {}, onSelectPeriod = {},
      onStepPeriod = {}, onGoToToday = {}, onDeleteEntry = {},
      onLoadExportEntries = { emptyList() },
      contentPadding = pad,
    )
  }
}
