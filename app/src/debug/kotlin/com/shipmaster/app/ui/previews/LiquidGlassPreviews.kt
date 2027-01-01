package com.shipmaster.app.ui.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.shipmaster.app.data.db.SubjectLogoType
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.data.prefs.ThemeMode
import com.shipmaster.app.data.prefs.ThemeStyle
import com.shipmaster.app.data.prefs.UserSettings
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.jalali.JalaliDate
import com.shipmaster.app.domain.planner.PlannerAnalytics
import com.shipmaster.app.service.ActiveTimerUiState
import com.shipmaster.app.ui.components.LiquidGlassBackdrop
import com.shipmaster.app.ui.components.liquidGlassChrome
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
import com.shipmaster.app.ui.settings.SettingsScreen
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.ShipMasterTheme

@Composable
private fun GlassPreviewFrame(
  dark: Boolean,
  selectedTab: Int,
  showDock: Boolean = true,
  content: @Composable (PaddingValues) -> Unit,
) {
  val strings = stringsFor(AppLanguage.PERSIAN)
  ShipMasterTheme(
    themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT,
    themeStyle = ThemeStyle.LIQUID_GLASS,
    language = AppLanguage.PERSIAN,
  ) {
    CompositionLocalProvider(
      LocalStrings provides strings,
      LocalAppLanguage provides AppLanguage.PERSIAN,
      LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
      val palette = LocalShipMasterPalette.current
      Box(modifier = Modifier.fillMaxSize()) {
        LiquidGlassBackdrop(isDark = palette.isDark)
        Scaffold(
          containerColor = Color.Transparent,
          bottomBar = {
            if (showDock) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .windowInsetsPadding(WindowInsets.navigationBars)
                  .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassChrome(
                      cornerRadius = 100.dp,
                      isDark = palette.isDark,
                      emphasized = true,
                      dockBacking = true,
                      elevation = 14.dp,
                    )
                    .padding(horizontal = 8.dp, vertical = 7.dp),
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
                    val selected = idx == selectedTab
                    val tint = if (selected) palette.monoPrimary else palette.textMuted
                    val pillColor = if (selected) {
                      if (palette.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.90f)
                    } else Color.Transparent
                    Column(
                      modifier = Modifier.weight(1f).height(54.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    ) {
                      Box(
                        modifier = Modifier.width(48.dp).height(28.dp).clip(RoundedCornerShape(100.dp)).background(pillColor),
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
        ) { pad ->
          content(pad)
        }
      }
    }
  }
}

@Preview(name = "Glass_01_Planner_Dark", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Glass01PlannerDark() {
  val today = JalaliDate(1405, 10, 6)
  val ep = today.toEpochDay()
  val catCode = CategoryEntity(1L, "برنامه‌نویسی", 0xFF3B82F6L, SubjectLogoType.ICON, "code")
  val plans = listOf(
    PlanBlockEntity(1L, ep, 8 * 60 + 30, 9 * 60 + 15, PlanTargetType.HABIT, habitId = 2L, title = "ورزش صبحگاهی", colorSnapshotArgb = 0xFF3B82F6L, reviewStatus = PlanReviewStatus.DONE),
    PlanBlockEntity(2L, ep, 9 * 60 + 30, 11 * 60, PlanTargetType.SUBTODO, categoryId = 1L, title = "طراحی حالت شیشه‌ای", colorSnapshotArgb = 0xFF8B5CF6L, reviewStatus = PlanReviewStatus.DONE),
    PlanBlockEntity(3L, ep, 11 * 60 + 15, 12 * 60 + 15, PlanTargetType.SUBTODO, categoryId = 1L, title = "بازبینی نمودارها", colorSnapshotArgb = 0xFFF97316L, reviewStatus = PlanReviewStatus.PARTIAL),
  )
  val actuals = listOf(
    ActualBlockEntity(1L, ep, 8 * 60 + 30, 9 * 60 + 15, planBlockId = 1L, targetType = PlanTargetType.HABIT, habitId = 2L, title = "ورزش صبحگاهی", colorArgb = 0xFF3B82F6L),
    ActualBlockEntity(2L, ep, 9 * 60 + 30, 11 * 60, planBlockId = 2L, targetType = PlanTargetType.SUBTODO, categoryId = 1L, title = "حالت شیشه‌ای", colorArgb = 0xFF8B5CF6L),
    ActualBlockEntity(3L, ep, 11 * 60 + 15, 11 * 60 + 45, planBlockId = 3L, targetType = PlanTargetType.SUBTODO, categoryId = 1L, title = "بازبینی", colorArgb = 0xFFF97316L),
    ActualBlockEntity(4L, ep, 11 * 60 + 45, 12 * 60 + 15, planBlockId = 3L, targetType = PlanTargetType.DISTRACTION, title = "شبکه اجتماعی", colorArgb = 0xFFEF4444L),
  )
  val sum = PlannerAnalytics.comparePlanVsActual(ep..ep, plans, actuals, mapOf(1L to ("برنامه‌نویسی" to 0xFF3B82F6L)), emptyMap(), "آزاد", "پرتی حواس")

  GlassPreviewFrame(dark = true, selectedTab = 0) { pad ->
    PlannerScreen(
      uiState = PlannerUiState(
        granularity = PlannerGranularity.DAY,
        dayMode = DayTimelineMode.COMPARE,
        selectedEpochDay = ep,
        todayEpochDay = ep,
        dayStartHour = 8,
        dayEndHour = 19,
        dayPlans = plans,
        dayActuals = actuals,
        weekPlansByDay = JalaliCalendar.weekEpochDayRange(today).associateWith { plans },
        daySummary = sum,
      ),
      activeTimers = mapOf(1L to ActiveTimerUiState(catCode, null, null, isRunning = true, elapsedMs = 45 * 60_000L)),
      onOpenSettings = {}, onOpenTimerTab = {}, onSelectGranularity = {}, onSelectDayMode = {},
      onSelectDay = {}, onStepPeriod = {}, onGoToToday = {},
      onSavePlan = { _, _, _, _, _, _ -> }, onDeletePlan = {},
      onSaveActual = { _, _, _, _, _, _, _ -> }, onDeleteActual = {},
      onSubmitReview = { _, _, _, _, _, _, _ -> }, onStartTimerForPlan = {},
      contentPadding = pad,
    )
  }
}

@Preview(name = "Glass_02_Habits_Light", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Glass02HabitsLight() {
  val h1 = HabitEntity(1L, "کتاب خواندن", 0xFF16A34AL, SubjectLogoType.ICON, "book", targetMinutes = 30)
  val h2 = HabitEntity(2L, "ورزش", 0xFF2563EBL, SubjectLogoType.ICON, "fitness", targetMinutes = 45)
  val h3 = HabitEntity(3L, "مدیتیشن", 0xFF8B5CF6L, SubjectLogoType.ICON, "meditate", targetMinutes = 15)
  val h4 = HabitEntity(4L, "یادگیری زبان", 0xFFF97316L, SubjectLogoType.ICON, "translate", targetMinutes = 25)
  GlassPreviewFrame(dark = false, selectedTab = 3) { pad ->
    HabitsScreen(
      uiState = HabitsUiState(
        items = listOf(
          TodayHabitItem(h1, 30, 1f, true, "", 18, 29),
          TodayHabitItem(h2, 45, 1f, true, "", 12, 21),
          TodayHabitItem(h3, 15, 1f, true, "", 24, 24),
          TodayHabitItem(h4, 20, 0.8f, false, "", 9, 14),
        ),
        allHabits = listOf(h1, h2, h3, h4),
        doneCount = 3,
        overallProgress = 0.92f,
      ),
      onOpenSettings = {}, onLogToday = { _, _, _ -> },
      onAddHabit = { _, _, _, _, _, _, _ -> },
      onUpdateHabit = { _, _, _, _, _, _, _, _ -> },
      onDeleteHabit = {},
      contentPadding = pad,
    )
  }
}

@Preview(name = "Glass_03_Settings_Dark", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Glass03SettingsDark() {
  GlassPreviewFrame(dark = true, selectedTab = 0, showDock = false) { pad ->
    SettingsScreen(
      settings = UserSettings(
        language = AppLanguage.PERSIAN,
        themeMode = ThemeMode.DARK,
        themeStyle = ThemeStyle.LIQUID_GLASS,
      ),
      onBack = {},
      onSelectLanguage = {},
      onSelectThemeMode = {},
      onSelectThemeStyle = {},
      onChangePlannerHours = { _, _ -> },
      onToggleSyncTimerToActual = {},
      onToggleSyncHabitPlanToLog = {},
      onReplayTutorial = {},
      contentPadding = pad,
    )
  }
}
