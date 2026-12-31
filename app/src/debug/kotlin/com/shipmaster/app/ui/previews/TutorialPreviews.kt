package com.shipmaster.app.ui.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.data.prefs.ThemeMode
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.jalali.JalaliDate
import com.shipmaster.app.ui.i18n.LocalAppLanguage
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.i18n.stringsFor
import com.shipmaster.app.ui.onboarding.CoachMarkController
import com.shipmaster.app.ui.onboarding.CoachMarkTarget
import com.shipmaster.app.ui.onboarding.LocalCoachMarkController
import com.shipmaster.app.ui.onboarding.ShipMasterTutorialOverlay
import com.shipmaster.app.ui.onboarding.buildTutorialSteps
import com.shipmaster.app.ui.onboarding.coachMarkTarget
import com.shipmaster.app.ui.planner.DayTimelineMode
import com.shipmaster.app.ui.planner.PlannerGranularity
import com.shipmaster.app.ui.planner.PlannerScreen
import com.shipmaster.app.ui.planner.PlannerUiState
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.ShipMasterTheme

@Composable
private fun TutorialPreviewShell(
  dark: Boolean,
  stepIndex: Int,
) {
  val strings = stringsFor(AppLanguage.PERSIAN)
  val steps = remember(strings) { buildTutorialSteps(strings) }
  val controller = remember { CoachMarkController() }
  val today = remember { JalaliDate(1405, 10, 10) }
  val todayEpoch = remember { today.toEpochDay() }
  val weekDays = remember { JalaliCalendar.weekEpochDayRange(today).toList() }

  ShipMasterTheme(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT, language = AppLanguage.PERSIAN) {
    CompositionLocalProvider(
      LocalStrings provides strings,
      LocalAppLanguage provides AppLanguage.PERSIAN,
      LocalLayoutDirection provides LayoutDirection.Rtl,
      LocalCoachMarkController provides controller,
    ) {
      val palette = LocalShipMasterPalette.current
      Box(modifier = Modifier.fillMaxSize()) {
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
                    Triple(strings.navPlanner, Icons.Outlined.CalendarToday, 0),
                    Triple(strings.navTimer, Icons.Outlined.Timer, 1),
                    Triple(strings.navTasks, Icons.Outlined.CheckCircle, 2),
                    Triple(strings.navHabits, Icons.Outlined.Loop, 3),
                    Triple(strings.navReports, Icons.Outlined.BarChart, 4),
                  )
                  items.forEach { (label, icon, idx) ->
                    val selected = idx == if (stepIndex == 3) 1 else 0
                    val tint = if (selected) palette.monoPrimary else palette.textMuted
                    val itemMod = if (idx == 1) {
                      Modifier.weight(1f).coachMarkTarget(CoachMarkTarget.NAV_TIMER, cornerRadius = 14.dp)
                    } else {
                      Modifier.weight(1f)
                    }
                    Column(
                      modifier = itemMod.height(54.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    ) {
                      Box(
                        modifier = Modifier
                          .width(46.dp)
                          .height(28.dp)
                          .clip(RoundedCornerShape(100.dp))
                          .background(if (selected) palette.monoSoft else Color.Transparent),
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
          PlannerScreen(
            uiState = PlannerUiState(
              granularity = PlannerGranularity.DAY,
              dayMode = DayTimelineMode.COMPARE,
              selectedEpochDay = todayEpoch,
              todayEpochDay = todayEpoch,
              dayStartHour = 8,
              dayEndHour = 19,
              weekPlansByDay = weekDays.associateWith { emptyList() },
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

        ShipMasterTutorialOverlay(
          steps = steps,
          stepIndex = stepIndex,
          controller = controller,
          onNext = {},
          onBack = {},
          onSkip = {},
        )
      }
    }
  }
}

@Preview(name = "Tutorial_01_Welcome_Dark", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Tutorial01WelcomeDark() {
  TutorialPreviewShell(dark = true, stepIndex = 0)
}

@Preview(name = "Tutorial_02_PlanAdd_Dark", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Tutorial02PlanAddDark() {
  TutorialPreviewShell(dark = true, stepIndex = 1)
}

@Preview(name = "Tutorial_03_Compare_Light", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Tutorial03CompareLight() {
  TutorialPreviewShell(dark = false, stepIndex = 2)
}

@Preview(name = "Tutorial_04_TimerTab_Light", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
fun Tutorial04TimerTabLight() {
  TutorialPreviewShell(dark = false, stepIndex = 3)
}
