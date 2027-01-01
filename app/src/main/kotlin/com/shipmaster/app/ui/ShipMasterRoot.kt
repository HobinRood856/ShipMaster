package com.shipmaster.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.data.prefs.ThemeStyle
import com.shipmaster.app.data.prefs.UserSettings
import com.shipmaster.app.ui.components.LiquidGlassBackdrop
import com.shipmaster.app.ui.components.liquidGlassChrome
import com.shipmaster.app.ui.habits.HabitsScreen
import com.shipmaster.app.ui.habits.HabitsViewModel
import com.shipmaster.app.ui.i18n.LocalAppLanguage
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.i18n.stringsFor
import com.shipmaster.app.ui.onboarding.CoachMarkController
import com.shipmaster.app.ui.onboarding.CoachMarkTarget
import com.shipmaster.app.ui.onboarding.LanguageOnboardingScreen
import com.shipmaster.app.ui.onboarding.LocalCoachMarkController
import com.shipmaster.app.ui.onboarding.ShipMasterIntroScreen
import com.shipmaster.app.ui.onboarding.ShipMasterTutorialOverlay
import com.shipmaster.app.ui.onboarding.buildTutorialSteps
import com.shipmaster.app.ui.onboarding.coachMarkTarget
import com.shipmaster.app.ui.planner.PlannerGranularity
import com.shipmaster.app.ui.planner.PlannerScreen
import com.shipmaster.app.ui.planner.PlannerViewModel
import com.shipmaster.app.ui.reports.ReportPeriod
import com.shipmaster.app.ui.reports.ReportTab
import com.shipmaster.app.ui.reports.ReportsScreen
import com.shipmaster.app.ui.reports.ReportsViewModel
import com.shipmaster.app.ui.settings.SettingsScreen
import com.shipmaster.app.ui.tasks.TasksScreen
import com.shipmaster.app.ui.tasks.TasksViewModel
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.LocalThemeStyle
import com.shipmaster.app.ui.theme.ShipMasterTheme
import com.shipmaster.app.ui.timer.TimerScreen
import com.shipmaster.app.ui.timer.TimerViewModel
import com.shipmaster.app.widget.WidgetUpdater
import kotlinx.coroutines.launch

enum class ShipMasterTab {
  PLANNER,
  TIMER,
  TASKS,
  HABITS,
  REPORTS,
}

@Composable
fun ShipMasterRoot(
  openTabSignal: Pair<Int, String>? = null,
  selectCategorySignal: Pair<Int, Long>? = null,
  openFinishSignal: Pair<Int, Long?>? = null,
  openReportSignal: Triple<Int, String?, String?>? = null,
  plannerViewModel: PlannerViewModel = viewModel(),
  timerViewModel: TimerViewModel = viewModel(),
  tasksViewModel: TasksViewModel = viewModel(),
  habitsViewModel: HabitsViewModel = viewModel(),
  reportsViewModel: ReportsViewModel = viewModel(),
) {
  val app = LocalContext.current.applicationContext as ShipMasterApp
  val scope = rememberCoroutineScope()
  val loadedSettings by app.preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = null)
  val settings = loadedSettings ?: UserSettings()
  val activeTimers by app.timerManager.activeTimers.collectAsStateWithLifecycle()

  val plannerState by plannerViewModel.uiState.collectAsStateWithLifecycle()
  val timerState by timerViewModel.uiState.collectAsStateWithLifecycle()
  val tasksState by tasksViewModel.uiState.collectAsStateWithLifecycle()
  val habitsState by habitsViewModel.uiState.collectAsStateWithLifecycle()
  val reportsState by reportsViewModel.uiState.collectAsStateWithLifecycle()

  var currentTab by rememberSaveable { mutableStateOf(ShipMasterTab.PLANNER) }
  var showSettings by rememberSaveable { mutableStateOf(false) }
  var showIntro by rememberSaveable { mutableStateOf(true) }
  var tutorialActive by rememberSaveable { mutableStateOf(false) }
  var tutorialStepIndex by rememberSaveable { mutableIntStateOf(0) }
  var autoTriggeredTutorial by rememberSaveable { mutableStateOf(false) }
  val coachMarkController = remember { CoachMarkController() }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    plannerViewModel.refreshToday()
    tasksViewModel.refreshToday()
    habitsViewModel.refreshToday()
  }

  LaunchedEffect(openTabSignal) {
    openTabSignal?.let { (_, tabName) ->
      runCatching { ShipMasterTab.valueOf(tabName) }.getOrNull()?.let {
        showSettings = false
        currentTab = it
      }
    }
  }

  LaunchedEffect(selectCategorySignal) {
    selectCategorySignal?.let { (_, catId) ->
      showSettings = false
      currentTab = ShipMasterTab.TIMER
      timerViewModel.selectCategory(catId)
    }
  }

  LaunchedEffect(openFinishSignal) {
    openFinishSignal?.let { (_, catId) ->
      showSettings = false
      currentTab = ShipMasterTab.TIMER
      timerViewModel.requestFinish(catId)
    }
  }

  LaunchedEffect(openReportSignal) {
    openReportSignal?.let { (_, tabName, periodName) ->
      showSettings = false
      currentTab = ShipMasterTab.REPORTS
      tabName?.let { n -> runCatching { ReportTab.valueOf(n) }.getOrNull()?.let(reportsViewModel::setTab) }
      periodName?.let { n -> runCatching { ReportPeriod.valueOf(n) }.getOrNull()?.let(reportsViewModel::setPeriod) }
    }
  }

  val strings = stringsFor(settings.language)
  val layoutDir = if (settings.language == AppLanguage.PERSIAN) LayoutDirection.Rtl else LayoutDirection.Ltr
  val tutorialSteps = remember(strings) { buildTutorialSteps(strings) }

  ShipMasterTheme(
    themeMode = settings.themeMode,
    themeStyle = settings.themeStyle,
    language = settings.language,
  ) {
    CompositionLocalProvider(
      LocalStrings provides strings,
      LocalAppLanguage provides settings.language,
      LocalLayoutDirection provides layoutDir,
      LocalCoachMarkController provides coachMarkController,
    ) {
      val palette = LocalShipMasterPalette.current
      val readySettings = loadedSettings
      val stage = when {
        readySettings == null -> "LOADING"
        showIntro -> "INTRO"
        !readySettings.hasSelectedLanguage -> "ONBOARDING"
        else -> "MAIN"
      }

      LaunchedEffect(stage, readySettings?.hasCompletedTutorial) {
        if (stage == "MAIN" && readySettings != null && !readySettings.hasCompletedTutorial && !autoTriggeredTutorial) {
          showSettings = false
          currentTab = ShipMasterTab.PLANNER
          plannerViewModel.setGranularity(PlannerGranularity.DAY)
          tutorialStepIndex = 0
          tutorialActive = true
          autoTriggeredTutorial = true
        }
      }

      LaunchedEffect(tutorialActive, tutorialStepIndex, tutorialSteps) {
        if (tutorialActive) {
          val step = tutorialSteps.getOrNull(tutorialStepIndex.coerceIn(0, tutorialSteps.lastIndex))
          if (step != null) {
            showSettings = false
            currentTab = step.tab
            if (step.tab == ShipMasterTab.PLANNER) {
              plannerViewModel.setGranularity(PlannerGranularity.DAY)
            }
          }
        }
      }

      AnimatedContent(
        targetState = stage,
        transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(220)) },
        label = "appStage",
      ) { currentStage ->
        when (currentStage) {
          "LOADING" -> Box(modifier = Modifier.fillMaxSize().background(palette.background))
          "INTRO" -> ShipMasterIntroScreen(
            isFirstRun = !(readySettings?.hasSelectedLanguage ?: false),
            language = settings.language,
            onFinished = { showIntro = false },
          )
          "ONBOARDING" -> LanguageOnboardingScreen(
            initialLanguage = settings.language,
            onConfirmLanguage = { chosen ->
              scope.launch {
                app.preferences.completeLanguageSelection(chosen)
                WidgetUpdater.refreshAll(app)
              }
            },
          )
          else -> Box(modifier = Modifier.fillMaxSize()) {
            val isGlass = settings.themeStyle == ThemeStyle.LIQUID_GLASS
            if (isGlass) {
              LiquidGlassBackdrop(isDark = palette.isDark)
            } else {
              Box(modifier = Modifier.fillMaxSize().background(palette.background))
            }
            Scaffold(
              containerColor = Color.Transparent,
              bottomBar = {
                AnimatedVisibility(
                  visible = !showSettings,
                  enter = fadeIn(tween(220)) + expandVertically(tween(260, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)), expandFrom = Alignment.Bottom),
                  exit = fadeOut(tween(150)) + shrinkVertically(tween(200, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Bottom),
                ) {
                  ShipMasterBottomBar(currentTab = currentTab, onSelectTab = { currentTab = it })
                }
              },
            ) { innerPadding ->
              val motionEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
              AnimatedContent(
                targetState = showSettings,
                transitionSpec = {
                  if (targetState) {
                    (fadeIn(tween(260, easing = motionEasing)) +
                      slideInVertically(tween(320, easing = motionEasing)) { it / 16 } +
                      scaleIn(tween(280, easing = motionEasing), initialScale = 0.985f)) togetherWith
                      fadeOut(tween(160, easing = FastOutSlowInEasing))
                  } else {
                    (fadeIn(tween(220, easing = motionEasing)) +
                      scaleIn(tween(260, easing = motionEasing), initialScale = 0.99f)) togetherWith
                      (fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                        slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it / 18 })
                  }
                },
                label = "settingsTransition",
                modifier = Modifier.fillMaxSize(),
              ) { isSettingsOpen ->
                if (isSettingsOpen) {
                  SettingsScreen(
                    settings = settings,
                    onBack = { showSettings = false },
                    onSelectLanguage = { lang ->
                      scope.launch {
                        app.preferences.setLanguage(lang)
                        WidgetUpdater.refreshAll(app)
                      }
                    },
                    onSelectThemeMode = { mode ->
                      scope.launch {
                        app.preferences.setThemeMode(mode)
                        WidgetUpdater.refreshAll(app)
                      }
                    },
                    onSelectThemeStyle = { style ->
                      scope.launch {
                        app.preferences.setThemeStyle(style)
                      }
                    },
                    onChangePlannerHours = { s, e -> scope.launch { app.preferences.setPlannerHours(s, e) } },
                    onToggleSyncTimerToActual = { scope.launch { app.preferences.setAutoSyncTimerToActual(it) } },
                    onToggleSyncHabitPlanToLog = { scope.launch { app.preferences.setAutoSyncHabitPlanToLog(it) } },
                    onReplayTutorial = {
                      showSettings = false
                      currentTab = ShipMasterTab.PLANNER
                      plannerViewModel.setGranularity(PlannerGranularity.DAY)
                      tutorialStepIndex = 0
                      tutorialActive = true
                    },
                    contentPadding = innerPadding,
                  )
                } else {
                  AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                      val forward = targetState.ordinal >= initialState.ordinal
                      val rtlSign = if (layoutDir == LayoutDirection.Rtl) -1 else 1
                      val dir = (if (forward) 1 else -1) * rtlSign
                      (fadeIn(tween(240, easing = motionEasing)) +
                        slideInHorizontally(tween(300, easing = motionEasing)) { dir * (it / 16) } +
                        scaleIn(tween(280, easing = motionEasing), initialScale = 0.985f)) togetherWith
                        (fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                          slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -dir * (it / 22) })
                    },
                    label = "mainTabTransition",
                    modifier = Modifier.fillMaxSize(),
                  ) { tab ->
                    when (tab) {
              ShipMasterTab.PLANNER -> PlannerScreen(
                uiState = plannerState,
                activeTimers = activeTimers,
                onOpenSettings = { showSettings = true },
                onOpenTimerTab = { currentTab = ShipMasterTab.TIMER },
                onSelectGranularity = plannerViewModel::setGranularity,
                onSelectDayMode = plannerViewModel::setDayMode,
                onSelectDay = plannerViewModel::selectDay,
                onStepPeriod = plannerViewModel::stepPeriod,
                onGoToToday = plannerViewModel::goToToday,
                onSavePlan = { existingId, day, s, e, target, note ->
                  plannerViewModel.savePlanBlock(
                    existingId = existingId,
                    epochDay = day,
                    startMinute = s,
                    endMinute = e,
                    targetType = target.targetType,
                    categoryId = target.categoryId,
                    todoId = target.todoId,
                    subtodoId = target.subtodoId,
                    habitId = target.habitId,
                    title = target.title,
                    note = note,
                    colorArgb = target.colorArgb,
                  )
                },
                onDeletePlan = plannerViewModel::deletePlanBlock,
                onSaveActual = { existingId, day, s, e, target, note, syncHabit ->
                  plannerViewModel.saveActualBlock(
                    existingId = existingId,
                    epochDay = day,
                    startMinute = s,
                    endMinute = e,
                    targetType = target.targetType,
                    categoryId = target.categoryId,
                    todoId = target.todoId,
                    subtodoId = target.subtodoId,
                    habitId = target.habitId,
                    title = target.title,
                    note = note,
                    colorArgb = target.colorArgb,
                    syncHabitLog = syncHabit,
                  )
                },
                onDeleteActual = plannerViewModel::deleteActualBlock,
                onSubmitReview = { plan, status, note, spent, other, syncHabit, markDone ->
                  plannerViewModel.submitPlanReview(
                    plan = plan,
                    status = status,
                    reviewNote = note,
                    plannedMinutesSpent = spent,
                    otherTargetType = other?.targetType ?: com.shipmaster.app.data.db.PlanTargetType.DISTRACTION,
                    otherCategoryId = other?.categoryId,
                    otherTodoId = other?.todoId,
                    otherSubtodoId = other?.subtodoId,
                    otherHabitId = other?.habitId,
                    otherTitle = other?.title.orEmpty(),
                    otherColorArgb = other?.colorArgb ?: com.shipmaster.app.domain.color.SubjectColorPalette.distractionColorArgb,
                    syncHabitLog = syncHabit,
                    markSubtodoDone = markDone,
                  )
                },
                onStartTimerForPlan = { plan ->
                  plannerViewModel.startTimerForPlan(plan)
                  currentTab = ShipMasterTab.TIMER
                },
                contentPadding = innerPadding,
              )

              ShipMasterTab.TIMER -> TimerScreen(
                uiState = timerState,
                onOpenSettings = { showSettings = true },
                onSelectCategory = timerViewModel::selectCategory,
                onSelectTodo = timerViewModel::selectTodo,
                onSelectSubtodo = timerViewModel::selectSubtodo,
                onClearTarget = timerViewModel::clearTarget,
                onStartTimer = timerViewModel::startTimer,
                onPauseTimer = timerViewModel::pauseTimer,
                onResumeTimer = timerViewModel::resumeTimer,
                onRequestFinish = timerViewModel::requestFinish,
                onContinueFromFinish = timerViewModel::continueFromFinish,
                onSaveFinished = timerViewModel::saveFinishedSession,
                onDiscardSession = timerViewModel::discardSession,
                onAddCategory = timerViewModel::addCategory,
                contentPadding = innerPadding,
              )

              ShipMasterTab.TASKS -> TasksScreen(
                uiState = tasksState,
                onOpenSettings = { showSettings = true },
                onJumpToTimer = { currentTab = ShipMasterTab.TIMER },
                onJumpToPlanner = { currentTab = ShipMasterTab.PLANNER },
                onSelectView = tasksViewModel::setView,
                onToggleShowCompleted = tasksViewModel::setShowCompleted,
                onCycleSort = tasksViewModel::cycleSortMode,
                onAddCategory = tasksViewModel::addCategory,
                onUpdateCategory = tasksViewModel::updateCategory,
                onDeleteCategory = tasksViewModel::deleteCategory,
                onAddTodo = tasksViewModel::addTodo,
                onUpdateTodo = tasksViewModel::updateTodo,
                onToggleTodo = tasksViewModel::toggleTodoCompleted,
                onDeleteTodo = tasksViewModel::deleteTodo,
                onClearCompleted = tasksViewModel::clearAllCompleted,
                onAddSubtodo = tasksViewModel::addSubtodo,
                onToggleSubtodo = tasksViewModel::toggleSubtodoCompleted,
                onDeleteSubtodo = tasksViewModel::deleteSubtodo,
                onStartTimerForTarget = tasksViewModel::startTimerForTarget,
                contentPadding = innerPadding,
              )

              ShipMasterTab.HABITS -> HabitsScreen(
                uiState = habitsState,
                onOpenSettings = { showSettings = true },
                onLogToday = habitsViewModel::logToday,
                onAddHabit = habitsViewModel::addHabit,
                onUpdateHabit = habitsViewModel::updateHabit,
                onDeleteHabit = habitsViewModel::deleteHabit,
                contentPadding = innerPadding,
              )

              ShipMasterTab.REPORTS -> ReportsScreen(
                uiState = reportsState,
                onOpenSettings = { showSettings = true },
                onSelectTab = reportsViewModel::setTab,
                onSelectPeriod = reportsViewModel::setPeriod,
                onStepPeriod = reportsViewModel::stepPeriod,
                onGoToToday = reportsViewModel::goToToday,
                onDeleteEntry = reportsViewModel::deleteTimeEntry,
                onLoadExportEntries = reportsViewModel::loadAllEntriesForExport,
                contentPadding = innerPadding,
              )
                    }
                  }
                }
              }
            }
            if (tutorialActive) {
              ShipMasterTutorialOverlay(
                steps = tutorialSteps,
                stepIndex = tutorialStepIndex,
                controller = coachMarkController,
                onNext = {
                  if (tutorialStepIndex >= tutorialSteps.lastIndex) {
                    tutorialActive = false
                    currentTab = ShipMasterTab.PLANNER
                    scope.launch { app.preferences.setHasCompletedTutorial(true) }
                  } else {
                    tutorialStepIndex++
                  }
                },
                onBack = {
                  if (tutorialStepIndex > 0) tutorialStepIndex--
                },
                onSkip = {
                  tutorialActive = false
                  currentTab = ShipMasterTab.PLANNER
                  scope.launch { app.preferences.setHasCompletedTutorial(true) }
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ShipMasterBottomBar(
  currentTab: ShipMasterTab,
  onSelectTab: (ShipMasterTab) -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val isGlass = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS

  if (isGlass) {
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
        NavItem(strings.navPlanner, Icons.Outlined.CalendarToday, currentTab == ShipMasterTab.PLANNER, { onSelectTab(ShipMasterTab.PLANNER) }, Modifier.weight(1f))
        NavItem(
          strings.navTimer,
          Icons.Outlined.Timer,
          currentTab == ShipMasterTab.TIMER,
          { onSelectTab(ShipMasterTab.TIMER) },
          Modifier.weight(1f).coachMarkTarget(CoachMarkTarget.NAV_TIMER, cornerRadius = 100.dp),
        )
        NavItem(strings.navTasks, Icons.Outlined.CheckCircle, currentTab == ShipMasterTab.TASKS, { onSelectTab(ShipMasterTab.TASKS) }, Modifier.weight(1f))
        NavItem(strings.navHabits, Icons.Outlined.Loop, currentTab == ShipMasterTab.HABITS, { onSelectTab(ShipMasterTab.HABITS) }, Modifier.weight(1f))
        NavItem(strings.navReports, Icons.Outlined.BarChart, currentTab == ShipMasterTab.REPORTS, { onSelectTab(ShipMasterTab.REPORTS) }, Modifier.weight(1f))
      }
    }
  } else {
    Surface(color = palette.surface, modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = palette.border.copy(alpha = 0.85f))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 6.dp, vertical = 7.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          NavItem(strings.navPlanner, Icons.Outlined.CalendarToday, currentTab == ShipMasterTab.PLANNER, { onSelectTab(ShipMasterTab.PLANNER) }, Modifier.weight(1f))
          NavItem(
            strings.navTimer,
            Icons.Outlined.Timer,
            currentTab == ShipMasterTab.TIMER,
            { onSelectTab(ShipMasterTab.TIMER) },
            Modifier.weight(1f).coachMarkTarget(CoachMarkTarget.NAV_TIMER, cornerRadius = 14.dp),
          )
          NavItem(strings.navTasks, Icons.Outlined.CheckCircle, currentTab == ShipMasterTab.TASKS, { onSelectTab(ShipMasterTab.TASKS) }, Modifier.weight(1f))
          NavItem(strings.navHabits, Icons.Outlined.Loop, currentTab == ShipMasterTab.HABITS, { onSelectTab(ShipMasterTab.HABITS) }, Modifier.weight(1f))
          NavItem(strings.navReports, Icons.Outlined.BarChart, currentTab == ShipMasterTab.REPORTS, { onSelectTab(ShipMasterTab.REPORTS) }, Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun NavItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val isGlass = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS
  val tint by animateColorAsState(if (selected) palette.monoPrimary else palette.textMuted, tween(200), label = "navTint")
  val activePillColor = if (isGlass) {
    if (palette.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.90f)
  } else {
    palette.monoSoft
  }
  val pill by animateColorAsState(if (selected) activePillColor else Color.Transparent, tween(220), label = "navPill")
  val pillWidth by animateDpAsState(
    targetValue = if (selected) 48.dp else 18.dp,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
    label = "navPillWidth",
  )
  val iconScale by animateFloatAsState(
    targetValue = if (selected) 1.1f else 0.96f,
    animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium),
    label = "navIconScale",
  )

  Column(
    modifier = modifier
      .height(56.dp)
      .clip(RoundedCornerShape(14.dp))
      .selectable(selected = selected, role = Role.Tab, onClick = onClick),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
  ) {
    Box(
      modifier = Modifier.width(48.dp).height(28.dp),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier = Modifier
          .width(pillWidth)
          .height(28.dp)
          .clip(RoundedCornerShape(100.dp))
          .background(pill),
      )
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier
          .size(20.dp)
          .graphicsLayer {
            scaleX = iconScale
            scaleY = iconScale
          },
      )
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
      color = tint,
      maxLines = 1,
    )
  }
}
