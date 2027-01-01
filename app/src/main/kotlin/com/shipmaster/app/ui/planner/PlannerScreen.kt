package com.shipmaster.app.ui.planner

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shipmaster.app.data.db.ActualBlockEntity
import com.shipmaster.app.data.db.PlanBlockEntity
import com.shipmaster.app.data.db.PlanReviewStatus
import com.shipmaster.app.data.db.PlanTargetType
import com.shipmaster.app.data.prefs.ThemeStyle
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.planner.PlannerAnalytics
import com.shipmaster.app.service.ActiveTimerUiState
import com.shipmaster.app.ui.components.AnimatedCapsuleProgressBar
import com.shipmaster.app.ui.components.GlassAwareCard
import com.shipmaster.app.ui.components.MonochromePillSegmentBar
import com.shipmaster.app.ui.components.MonthlyCalendarHeatmap
import com.shipmaster.app.ui.components.PulsingLiveDot
import com.shipmaster.app.ui.components.ShipMasterEaseOut
import com.shipmaster.app.ui.components.bounceClick
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.onboarding.CoachMarkTarget
import com.shipmaster.app.ui.onboarding.coachMarkTarget
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.LocalThemeStyle
import com.shipmaster.app.ui.theme.onSubjectColor
import com.shipmaster.app.ui.theme.subjectColor
import com.shipmaster.app.ui.theme.subjectSoftColor
import kotlin.math.max

@Composable
fun PlannerScreen(
  uiState: PlannerUiState,
  activeTimers: Map<Long, ActiveTimerUiState>,
  onOpenSettings: () -> Unit,
  onOpenTimerTab: () -> Unit,
  onSelectGranularity: (PlannerGranularity) -> Unit,
  onSelectDayMode: (DayTimelineMode) -> Unit,
  onSelectDay: (Long) -> Unit,
  onStepPeriod: (Int) -> Unit,
  onGoToToday: () -> Unit,
  onSavePlan: (
    existingId: Long?,
    epochDay: Long,
    startMin: Int,
    endMin: Int,
    target: PickedPlanTarget,
    note: String,
  ) -> Unit,
  onDeletePlan: (Long) -> Unit,
  onSaveActual: (
    existingId: Long?,
    epochDay: Long,
    startMin: Int,
    endMin: Int,
    target: PickedPlanTarget,
    note: String,
    syncHabitLog: Boolean,
  ) -> Unit,
  onDeleteActual: (Long) -> Unit,
  onSubmitReview: (
    plan: PlanBlockEntity,
    status: PlanReviewStatus,
    reviewNote: String,
    plannedMinutesSpent: Int,
    otherTarget: PickedPlanTarget?,
    syncHabitLog: Boolean,
    markSubtodoDone: Boolean,
  ) -> Unit,
  onStartTimerForPlan: (PlanBlockEntity) -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val isGlass = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS
  val strings = LocalStrings.current

  var showPlanEditor by remember { mutableStateOf(false) }
  var editingPlan by remember { mutableStateOf<PlanBlockEntity?>(null) }
  var editorIsActual by remember { mutableStateOf(false) }
  var editingActual by remember { mutableStateOf<ActualBlockEntity?>(null) }
  var editorStartMin by remember { mutableIntStateOf(9 * 60) }
  var editorEndMin by remember { mutableIntStateOf(10 * 60) }
  var reviewingPlan by remember { mutableStateOf<PlanBlockEntity?>(null) }

  fun openNewPlan(startMin: Int = ((JalaliCalendar.currentMinuteOfDay() / 30) * 30).coerceIn(uiState.dayStartHour * 60, (uiState.dayEndHour - 1) * 60)) {
    editingPlan = null
    editingActual = null
    editorIsActual = false
    editorStartMin = startMin
    editorEndMin = (startMin + 60).coerceAtMost(1440)
    showPlanEditor = true
  }

  fun openNewActual(startMin: Int = ((JalaliCalendar.currentMinuteOfDay() / 30) * 30).coerceIn(uiState.dayStartHour * 60, (uiState.dayEndHour - 1) * 60)) {
    editingPlan = null
    editingActual = null
    editorIsActual = true
    editorStartMin = startMin
    editorEndMin = (startMin + 45).coerceAtMost(1440)
    showPlanEditor = true
  }

  val selDate = uiState.selectedDate
  val headerSubtitle = when (uiState.granularity) {
    PlannerGranularity.DAY -> JalaliCalendar.formatFullDate(selDate, strings.isPersian)
    PlannerGranularity.WEEK -> JalaliCalendar.formatWeekRange(selDate, strings.isPersian)
    PlannerGranularity.MONTH -> JalaliCalendar.formatMonthYear(selDate.year, selDate.month, strings.isPersian)
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      top = contentPadding.calculateTopPadding() + 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 28.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Header
    item(key = "header") {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
          Text(strings.plannerTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
          Text(headerSubtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Outlined.Settings, contentDescription = strings.settingsTitle, tint = palette.textSecondary)
          }
          Surface(
            shape = CircleShape,
            color = palette.monoPrimary,
            modifier = Modifier
              .size(42.dp)
              .coachMarkTarget(CoachMarkTarget.PLANNER_ADD, cornerRadius = 999.dp)
              .clip(CircleShape)
              .bounceClick {
                if (uiState.granularity == PlannerGranularity.DAY && uiState.dayMode == DayTimelineMode.ACTUAL) openNewActual()
                else openNewPlan()
              },
          ) {
            Icon(Icons.Outlined.Add, contentDescription = strings.addPlanBlock, tint = palette.onMonoPrimary, modifier = Modifier.padding(10.dp))
          }
        }
      }
    }

    // Mini active timer strip when a focus timer is running
    if (activeTimers.isNotEmpty()) {
      item(key = "active_timer_strip") {
        val lead = activeTimers.values.first()
        val cat = lead.category
        val c = cat?.let { subjectColor(it.colorArgb, palette.isDark) } ?: palette.monoPrimary
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = palette.surface,
          border = BorderStroke(1.dp, c.copy(alpha = 0.5f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenTimerTab),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (lead.isRunning) {
              PulsingLiveDot(color = c, size = 10.dp)
            } else {
              Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(c.copy(alpha = 0.6f)))
            }
            Text(
              text = cat?.name ?: strings.activeTimersBanner,
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              color = palette.textPrimary,
              modifier = Modifier.weight(1f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = strings.formatStopwatch(lead.elapsedMs),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
              color = c,
            )
          }
        }
      }
    }

    // Granularity switcher + Period steppers
    item(key = "controls") {
      Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        MonochromePillSegmentBar(
          options = listOf(strings.plannerDay, strings.plannerWeek, strings.plannerMonth),
          selectedIndex = uiState.granularity.ordinal,
          onSelect = { onSelectGranularity(PlannerGranularity.entries[it]) },
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = { onStepPeriod(-1) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
              }
              Text(
                text = when (uiState.granularity) {
                  PlannerGranularity.DAY -> JalaliCalendar.formatRelativeDate(uiState.selectedEpochDay, uiState.todayEpochDay, strings.isPersian)
                  PlannerGranularity.WEEK -> JalaliCalendar.formatWeekRange(selDate, strings.isPersian)
                  PlannerGranularity.MONTH -> JalaliCalendar.formatMonthYear(selDate.year, selDate.month, strings.isPersian)
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = 6.dp),
              )
              IconButton(onClick = { onStepPeriod(1) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
              }
            }
          }

          if (uiState.selectedEpochDay != uiState.todayEpochDay) {
            Surface(
              shape = RoundedCornerShape(100.dp),
              color = palette.monoSoft,
              modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable(onClick = onGoToToday),
            ) {
              Text(
                strings.today,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              )
            }
          }
        }
      }
    }

    when (uiState.granularity) {
      PlannerGranularity.DAY -> {
        // Quick 7-day strip
        item(key = "day_strip") {
          WeekQuickStrip(
            weekDays = uiState.weekDays,
            selectedEpochDay = uiState.selectedEpochDay,
            todayEpochDay = uiState.todayEpochDay,
            plansByDay = uiState.weekPlansByDay,
            onSelectDay = onSelectDay,
            modifier = Modifier.padding(horizontal = 20.dp),
          )
        }

        // Day Adherence Summary Card
        item(key = "day_summary") {
          uiState.daySummary?.let { summary ->
            DayAdherenceSummaryCard(
              plannedMinutes = summary.totalPlannedMinutes,
              actualMinutes = summary.totalActualMinutes,
              adherenceRatio = summary.adherenceRatio,
              reviewedCount = summary.reviewedPlans,
              totalPlans = summary.totalPlans,
              modifier = Modifier.padding(horizontal = 20.dp),
            )
          }
        }

        // Mode toggle (Plan / Compare / Actual)
        item(key = "day_mode") {
          MonochromePillSegmentBar(
            options = listOf(strings.planModePlan, strings.planModeCompare, strings.planModeActual),
            selectedIndex = uiState.dayMode.ordinal,
            onSelect = { onSelectDayMode(DayTimelineMode.entries[it]) },
            modifier = Modifier
              .padding(horizontal = 20.dp)
              .coachMarkTarget(CoachMarkTarget.PLANNER_MODE, cornerRadius = 100.dp),
          )
        }

        // Visual Hour-by-Hour Timeline
        item(key = "day_timeline") {
          AnimatedContent(
            targetState = uiState.dayMode,
            transitionSpec = {
              (fadeIn(tween(220, easing = ShipMasterEaseOut)) + scaleIn(tween(220, easing = ShipMasterEaseOut), initialScale = 0.985f)) togetherWith
                fadeOut(tween(130, easing = FastOutSlowInEasing))
            },
            label = "dayModeTimeline",
            modifier = Modifier.animateItem(
              fadeInSpec = tween(240, easing = ShipMasterEaseOut),
              fadeOutSpec = tween(160),
              placementSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
            ),
          ) { mode ->
            DayTimelineGridCard(
              startHour = uiState.dayStartHour,
              endHour = uiState.dayEndHour,
              mode = mode,
              isToday = uiState.selectedEpochDay == uiState.todayEpochDay,
              plans = uiState.dayPlans,
              actuals = uiState.dayActuals,
              onTapEmptySlot = { minute, isActualCol ->
                if (isActualCol) openNewActual(minute) else openNewPlan(minute)
              },
              onTapPlanBlock = { reviewingPlan = it },
              onTapActualBlock = { act ->
                editingPlan = null
                editingActual = act
                editorIsActual = true
                editorStartMin = act.startMinuteOfDay
                editorEndMin = act.endMinuteOfDay
                showPlanEditor = true
              },
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
        }

        // Quick Action Agenda Cards underneath for effortless 1-tap review
        if (uiState.dayPlans.isNotEmpty()) {
          item(key = "agenda_header") {
            Text(
              text = strings.planModePlan,
              style = MaterialTheme.typography.titleMedium,
              color = palette.textPrimary,
              modifier = Modifier.padding(horizontal = 20.dp).padding(top = 4.dp),
            )
          }
          items(uiState.dayPlans, key = { "agenda_${it.id}" }) { plan ->
            PlanAgendaRow(
              plan = plan,
              progress = plan.subtodoId?.let { uiState.subTodoProgressMap[it] },
              onReview = { reviewingPlan = plan },
              onStartTimer = if (plan.categoryId != null) { { onStartTimerForPlan(plan) } } else null,
              modifier = Modifier
                .padding(horizontal = 20.dp)
                .animateItem(
                  fadeInSpec = tween(220, easing = ShipMasterEaseOut),
                  fadeOutSpec = tween(140),
                  placementSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                ),
            )
          }
        }
      }

      PlannerGranularity.WEEK -> {
        item(key = "week_grid") {
          WeekScheduleGridCard(
            weekDays = uiState.weekDays,
            todayEpochDay = uiState.todayEpochDay,
            startHour = uiState.dayStartHour,
            endHour = uiState.dayEndHour,
            plansByDay = uiState.weekPlansByDay,
            onSelectDay = {
              onSelectDay(it)
              onSelectGranularity(PlannerGranularity.DAY)
            },
            onTapPlan = { reviewingPlan = it },
            modifier = Modifier
              .padding(horizontal = 14.dp)
              .animateItem(
                fadeInSpec = tween(260, easing = ShipMasterEaseOut),
                fadeOutSpec = tween(140),
              ),
          )
        }
      }

      PlannerGranularity.MONTH -> {
        item(key = "month_calendar") {
          GlassAwareCard(
            cornerRadius = 24.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              MonthlyCalendarHeatmap(
                year = selDate.year,
                month = selDate.month,
                ratiosByDay = uiState.monthAdherenceByDay,
                colorArgb = null,
                todayEpochDay = uiState.todayEpochDay,
                selectedEpochDay = uiState.selectedEpochDay,
                onSelectDay = onSelectDay,
              )
            }
          }
        }

        item(key = "month_day_header") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              JalaliCalendar.formatFullDate(selDate, strings.isPersian),
              style = MaterialTheme.typography.titleMedium,
              color = palette.textPrimary,
            )
            Surface(
              shape = RoundedCornerShape(100.dp),
              color = palette.monoSoft,
              modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { openNewPlan() },
            ) {
              Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(15.dp))
                Text(strings.add, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
              }
            }
          }
        }

        if (uiState.dayPlans.isEmpty()) {
          item(key = "month_empty") {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = palette.surface,
              border = BorderStroke(1.dp, palette.border),
              modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            ) {
              Text(strings.emptyDayPlans, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted, modifier = Modifier.padding(20.dp))
            }
          }
        } else {
          items(uiState.dayPlans, key = { "month_${it.id}" }) { plan ->
            PlanAgendaRow(
              plan = plan,
              progress = plan.subtodoId?.let { uiState.subTodoProgressMap[it] },
              onReview = { reviewingPlan = plan },
              onStartTimer = if (plan.categoryId != null) { { onStartTimerForPlan(plan) } } else null,
              modifier = Modifier.padding(horizontal = 20.dp),
            )
          }
        }
      }
    }
  }

  // Add / Edit Plan or Actual Sheet
  if (showPlanEditor) {
    val existingTarget = when {
      editingPlan != null -> editingPlan!!.let {
        PickedPlanTarget(it.targetType, it.categoryId, it.todoId, it.subtodoId, it.habitId, it.title, it.colorSnapshotArgb)
      }
      editingActual != null -> editingActual!!.let {
        PickedPlanTarget(it.targetType, it.categoryId, it.todoId, it.subtodoId, it.habitId, it.title, it.colorArgb)
      }
      else -> null
    }
    PlanBlockEditorSheet(
      isActualBlock = editorIsActual,
      epochDay = uiState.selectedEpochDay,
      initialStartMinute = editorStartMin,
      initialEndMinute = editorEndMin,
      initialTarget = existingTarget,
      initialNote = editingPlan?.note ?: editingActual?.note.orEmpty(),
      isEditing = editingPlan != null || editingActual != null,
      categories = uiState.categories,
      todos = uiState.todos,
      subtodos = uiState.subtodos,
      habits = uiState.habits,
      subTodoProgressMap = uiState.subTodoProgressMap,
      autoSyncHabitLog = uiState.autoSyncHabitPlanToLog,
      onSave = { s, e, target, note, syncHabit ->
        if (editorIsActual) {
          onSaveActual(editingActual?.id, uiState.selectedEpochDay, s, e, target, note, syncHabit)
        } else {
          onSavePlan(editingPlan?.id, uiState.selectedEpochDay, s, e, target, note)
        }
        showPlanEditor = false
      },
      onDelete = when {
        editingPlan != null -> { { onDeletePlan(editingPlan!!.id); showPlanEditor = false } }
        editingActual != null -> { { onDeleteActual(editingActual!!.id); showPlanEditor = false } }
        else -> null
      },
      onDismiss = { showPlanEditor = false },
    )
  }

  // Review / Split-Time Sheet
  reviewingPlan?.let { plan ->
    PlanReviewSheet(
      plan = plan,
      categories = uiState.categories,
      todos = uiState.todos,
      subtodos = uiState.subtodos,
      habits = uiState.habits,
      subTodoProgressMap = uiState.subTodoProgressMap,
      autoSyncHabitLog = uiState.autoSyncHabitPlanToLog,
      onSubmitReview = { status, note, spent, otherTarget, syncHabit, markDone ->
        onSubmitReview(plan, status, note, spent, otherTarget, syncHabit, markDone)
        reviewingPlan = null
      },
      onStartTimer = if (plan.categoryId != null) { { onStartTimerForPlan(plan) } } else null,
      onEdit = {
        reviewingPlan = null
        editingPlan = plan
        editingActual = null
        editorIsActual = false
        editorStartMin = plan.startMinuteOfDay
        editorEndMin = plan.endMinuteOfDay
        showPlanEditor = true
      },
      onDelete = {
        onDeletePlan(plan.id)
        reviewingPlan = null
      },
      onDismiss = { reviewingPlan = null },
    )
  }
}

@Composable
private fun WeekQuickStrip(
  weekDays: List<Long>,
  selectedEpochDay: Long,
  todayEpochDay: Long,
  plansByDay: Map<Long, List<PlanBlockEntity>>,
  onSelectDay: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val isGlass = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS
  val strings = LocalStrings.current
  val labels = remember(strings.isPersian) { JalaliCalendar.weekdayShortLabels(strings.isPersian) }

  GlassAwareCard(
    cornerRadius = 20.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      weekDays.forEachIndexed { idx, day ->
        val jDate = JalaliCalendar.fromEpochDay(day)
        val isSelected = day == selectedEpochDay
        val isToday = day == todayEpochDay
        val count = plansByDay[day]?.size ?: 0
        Column(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) palette.monoPrimary else Color.Transparent)
            .clickable { onSelectDay(day) }
            .padding(vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = labels.getOrElse(idx) { "" },
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) palette.onMonoPrimary.copy(alpha = 0.72f) else palette.textMuted,
          )
          Text(
            text = strings.formatInt(jDate.day),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (isSelected) palette.onMonoPrimary else palette.textPrimary,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(5.dp)) {
            val dotCount = count.coerceAtMost(3)
            repeat(dotCount) {
              Box(
                modifier = Modifier
                  .size(4.dp)
                  .clip(CircleShape)
                  .background(if (isSelected) palette.onMonoPrimary else palette.textMuted),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DayAdherenceSummaryCard(
  plannedMinutes: Int,
  actualMinutes: Int,
  adherenceRatio: Float,
  reviewedCount: Int,
  totalPlans: Int,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val isGlass = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS
  val strings = LocalStrings.current

  GlassAwareCard(
    cornerRadius = 22.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
          Text(strings.adherenceLabel, style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
          Text(
            text = if (totalPlans == 0) "—" else strings.formatPct(adherenceRatio),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
            color = palette.textPrimary,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          StatMini(strings.plannedLabel, JalaliCalendar.formatMinutesShort(plannedMinutes, strings.isPersian))
          StatMini(strings.actualLabel, JalaliCalendar.formatMinutesShort(actualMinutes, strings.isPersian))
          StatMini(
            if (strings.isPersian) "بررسی" else "Checked",
            "${strings.formatInt(reviewedCount)}/${strings.formatInt(totalPlans)}",
          )
        }
      }
      AnimatedCapsuleProgressBar(
        progress = if (totalPlans > 0) adherenceRatio else 0f,
        fillColor = palette.monoPrimary,
        trackColor = palette.cellEmpty,
        modifier = Modifier.fillMaxWidth().height(7.dp),
      )
    }
  }
}

@Composable
private fun StatMini(label: String, value: String) {
  val palette = LocalShipMasterPalette.current
  Column(horizontalAlignment = Alignment.End) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
    Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = palette.textPrimary)
  }
}

@Composable
private fun DayTimelineGridCard(
  startHour: Int,
  endHour: Int,
  mode: DayTimelineMode,
  isToday: Boolean,
  plans: List<PlanBlockEntity>,
  actuals: List<ActualBlockEntity>,
  onTapEmptySlot: (minuteOfDay: Int, isActualCol: Boolean) -> Unit,
  onTapPlanBlock: (PlanBlockEntity) -> Unit,
  onTapActualBlock: (ActualBlockEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val isGlass = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS
  val strings = LocalStrings.current
  val hourHeight = 62.dp
  val totalHours = (endHour - startHour).coerceAtLeast(4)
  val totalHeight = hourHeight * totalHours
  val startMin = startHour * 60
  val nowMin = JalaliCalendar.currentMinuteOfDay()

  val positionedPlans = remember(plans) {
    PlannerAnalytics.assignLanes(plans, { it.startMinuteOfDay }, { it.endMinuteOfDay })
  }
  val positionedActuals = remember(actuals) {
    PlannerAnalytics.assignLanes(actuals, { it.startMinuteOfDay }, { it.endMinuteOfDay })
  }

  GlassAwareCard(
    cornerRadius = 24.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      if (mode == DayTimelineMode.COMPARE) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 46.dp, bottom = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            strings.planModePlan,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
          Text(
            strings.planModeActual,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth().height(totalHeight)) {
        // Time Axis
        Box(modifier = Modifier.width(46.dp).fillMaxHeight()) {
          for (h in startHour until endHour) {
            val y = hourHeight * (h - startHour)
            Text(
              text = JalaliCalendar.formatTime(h * 60, strings.isPersian),
              style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
              color = palette.textMuted,
              modifier = Modifier.offset(y = y - 6.dp),
            )
          }
        }

        // Columns container
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          // Hour horizontal tap targets & lines
          Column(modifier = Modifier.fillMaxSize()) {
            for (h in startHour until endHour) {
              Row(modifier = Modifier.fillMaxWidth().height(hourHeight)) {
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onTapEmptySlot(h * 60, mode == DayTimelineMode.ACTUAL) },
                ) {
                  HorizontalDivider(color = palette.border.copy(alpha = if (isGlass) 0.22f else 0.65f))
                }
                if (mode == DayTimelineMode.COMPARE) {
                  Spacer(modifier = Modifier.width(6.dp))
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight()
                      .clickable { onTapEmptySlot(h * 60, true) },
                  ) {
                    HorizontalDivider(color = palette.border.copy(alpha = if (isGlass) 0.22f else 0.65f))
                  }
                }
              }
            }
          }

          // Center divider in Compare mode
          if (mode == DayTimelineMode.COMPARE) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight()) {
                positionedPlans.forEach { pb ->
                  TimelinePlanChip(
                    plan = pb.item,
                    lane = pb.lane,
                    laneCount = pb.laneCount,
                    containerWidth = maxWidth,
                    startMin = startMin,
                    endMin = endHour * 60,
                    hourHeight = hourHeight,
                    onClick = { onTapPlanBlock(pb.item) },
                  )
                }
              }
              BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight()) {
                positionedActuals.forEach { ab ->
                  TimelineActualChip(
                    actual = ab.item,
                    lane = ab.lane,
                    laneCount = ab.laneCount,
                    containerWidth = maxWidth,
                    startMin = startMin,
                    endMin = endHour * 60,
                    hourHeight = hourHeight,
                    onClick = { onTapActualBlock(ab.item) },
                  )
                }
              }
            }
          } else if (mode == DayTimelineMode.PLAN) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
              positionedPlans.forEach { pb ->
                TimelinePlanChip(
                  plan = pb.item,
                  lane = pb.lane,
                  laneCount = pb.laneCount,
                  containerWidth = maxWidth,
                  startMin = startMin,
                  endMin = endHour * 60,
                  hourHeight = hourHeight,
                  onClick = { onTapPlanBlock(pb.item) },
                )
              }
            }
          } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
              positionedActuals.forEach { ab ->
                TimelineActualChip(
                  actual = ab.item,
                  lane = ab.lane,
                  laneCount = ab.laneCount,
                  containerWidth = maxWidth,
                  startMin = startMin,
                  endMin = endHour * 60,
                  hourHeight = hourHeight,
                  onClick = { onTapActualBlock(ab.item) },
                )
              }
            }
          }

          // Current time line on Today
          if (isToday && nowMin in startMin..(endHour * 60)) {
            val offsetY = hourHeight * ((nowMin - startMin) / 60f)
            Row(
              modifier = Modifier.fillMaxWidth().offset(y = offsetY - 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(palette.danger))
              Box(modifier = Modifier.weight(1f).height(1.5.dp).background(palette.danger))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TimelinePlanChip(
  plan: PlanBlockEntity,
  lane: Int,
  laneCount: Int,
  containerWidth: Dp,
  startMin: Int,
  endMin: Int,
  hourHeight: Dp,
  onClick: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val isGlass = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS
  val strings = LocalStrings.current
  val clampedStart = max(plan.startMinuteOfDay, startMin)
  val clampedEnd = plan.endMinuteOfDay.coerceAtMost(endMin)
  if (clampedEnd <= clampedStart) return

  val topDp = hourHeight * ((clampedStart - startMin) / 60f)
  val heightDp = (hourHeight * ((clampedEnd - clampedStart) / 60f)).coerceAtLeast(28.dp)
  val laneWidth = containerWidth / laneCount
  val xOffset = laneWidth * lane
  val baseColor = subjectColor(plan.colorSnapshotArgb, palette.isDark)
  val rawSoftBg = subjectSoftColor(plan.colorSnapshotArgb, palette.isDark)
  val softBg = if (isGlass) {
    rawSoftBg.compositeOver(if (palette.isDark) Color(0xFF0E1526) else Color(0xFFF3F7FC))
  } else {
    rawSoftBg
  }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (plan.reviewStatus == PlanReviewStatus.MISSED) palette.surfaceSubtle else softBg,
    border = BorderStroke(
      width = if (plan.reviewStatus == PlanReviewStatus.DONE) 1.5.dp else 1.dp,
      color = if (plan.reviewStatus == PlanReviewStatus.MISSED) palette.danger.copy(alpha = 0.55f) else baseColor.copy(alpha = 0.65f),
    ),
    modifier = Modifier
      .offset(x = xOffset, y = topDp + 1.dp)
      .width((laneWidth - 2.dp).coerceAtLeast(36.dp))
      .height((heightDp - 2.dp).coerceAtLeast(26.dp))
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
  ) {
    Row(modifier = Modifier.fillMaxSize()) {
      Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(if (plan.reviewStatus == PlanReviewStatus.MISSED) palette.danger else baseColor))
      Column(
        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp).weight(1f),
        verticalArrangement = Arrangement.spacedBy(1.dp),
      ) {
        Text(
          text = plan.title,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, lineHeight = 14.sp),
          color = palette.textPrimary,
          maxLines = if (heightDp >= 52.dp) 2 else 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (heightDp >= 44.dp) {
          Text(
            text = JalaliCalendar.formatTimeRange(plan.startMinuteOfDay, plan.endMinuteOfDay, strings.isPersian),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = baseColor,
            maxLines = 1,
          )
        }
      }
      if (plan.reviewStatus != PlanReviewStatus.UNREVIEWED && heightDp >= 30.dp) {
        val statusIcon = when (plan.reviewStatus) {
          PlanReviewStatus.DONE -> Icons.Outlined.CheckCircle
          PlanReviewStatus.PARTIAL, PlanReviewStatus.REPLACED -> Icons.Outlined.SwapHoriz
          PlanReviewStatus.MISSED -> Icons.Outlined.Close
          PlanReviewStatus.UNREVIEWED -> null
        }
        statusIcon?.let {
          Icon(
            imageVector = it,
            contentDescription = null,
            tint = if (plan.reviewStatus == PlanReviewStatus.MISSED) palette.danger else baseColor,
            modifier = Modifier.padding(top = 4.dp, end = 4.dp).size(13.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun TimelineActualChip(
  actual: ActualBlockEntity,
  lane: Int,
  laneCount: Int,
  containerWidth: Dp,
  startMin: Int,
  endMin: Int,
  hourHeight: Dp,
  onClick: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val isGlass = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS
  val strings = LocalStrings.current
  val clampedStart = max(actual.startMinuteOfDay, startMin)
  val clampedEnd = actual.endMinuteOfDay.coerceAtMost(endMin)
  if (clampedEnd <= clampedStart) return

  val topDp = hourHeight * ((clampedStart - startMin) / 60f)
  val heightDp = (hourHeight * ((clampedEnd - clampedStart) / 60f)).coerceAtLeast(24.dp)
  val laneWidth = containerWidth / laneCount
  val xOffset = laneWidth * lane
  val bg = subjectColor(actual.colorArgb, palette.isDark)
  val ink = onSubjectColor(bg)

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bg,
    modifier = Modifier
      .offset(x = xOffset, y = topDp + 1.dp)
      .width((laneWidth - 2.dp).coerceAtLeast(36.dp))
      .height((heightDp - 2.dp).coerceAtLeast(22.dp))
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
      verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
      Text(
        text = actual.title,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, lineHeight = 14.sp),
        color = ink,
        maxLines = if (heightDp >= 48.dp) 2 else 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (heightDp >= 42.dp) {
        Text(
          text = JalaliCalendar.formatMinutesShort(actual.durationMinutes, strings.isPersian),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
          color = ink.copy(alpha = 0.85f),
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun PlanAgendaRow(
  plan: PlanBlockEntity,
  progress: com.shipmaster.app.domain.planner.SubTodoProgress?,
  onReview: () -> Unit,
  onStartTimer: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val isGlass = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS
  val strings = LocalStrings.current
  val c = subjectColor(plan.colorSnapshotArgb, palette.isDark)

  GlassAwareCard(
    cornerRadius = 18.dp,
    onClick = onReview,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .width(5.dp)
          .height(42.dp)
          .clip(RoundedCornerShape(100.dp))
          .background(if (plan.reviewStatus == PlanReviewStatus.MISSED) palette.danger else c),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(plan.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Text(
            JalaliCalendar.formatTimeRange(plan.startMinuteOfDay, plan.endMinuteOfDay, strings.isPersian),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
          )
          Text(
            "• ${strings.reviewStatusLabel(plan.reviewStatus)}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = when (plan.reviewStatus) {
              PlanReviewStatus.DONE -> palette.success
              PlanReviewStatus.MISSED -> palette.danger
              PlanReviewStatus.PARTIAL, PlanReviewStatus.REPLACED -> palette.warning
              PlanReviewStatus.UNREVIEWED -> c
            },
          )
        }
        if (progress != null && progress.hasEstimate) {
          val pct = progress.plannedPercent
          Text(
            text = if (strings.isPersian) {
              "زیرتودو: ${strings.formatInt(progress.actualMinutes)} / ${strings.formatInt(progress.estimatedMinutes!!)} د (پلن ${strings.formatInt(pct)}٪)"
            } else {
              "Sub-todo: ${progress.actualMinutes}/${progress.estimatedMinutes}m (planned $pct%)"
            },
            style = MaterialTheme.typography.labelSmall,
            color = c,
          )
        }
      }
      if (onStartTimer != null) {
        Surface(
          shape = CircleShape,
          color = subjectSoftColor(plan.colorSnapshotArgb, palette.isDark),
          modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onStartTimer),
        ) {
          Icon(Icons.Outlined.PlayArrow, contentDescription = strings.startWork, tint = c, modifier = Modifier.padding(8.dp))
        }
      }
    }
  }
}

@Composable
private fun WeekScheduleGridCard(
  weekDays: List<Long>,
  todayEpochDay: Long,
  startHour: Int,
  endHour: Int,
  plansByDay: Map<Long, List<PlanBlockEntity>>,
  onSelectDay: (Long) -> Unit,
  onTapPlan: (PlanBlockEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val isGlass = LocalThemeStyle.current == ThemeStyle.LIQUID_GLASS
  val strings = LocalStrings.current
  val labels = remember(strings.isPersian) { JalaliCalendar.weekdayShortLabels(strings.isPersian) }
  val hourHeight = 36.dp
  val totalHours = (endHour - startHour).coerceAtLeast(4)
  val gridHeight = hourHeight * totalHours
  val startMin = startHour * 60

  GlassAwareCard(
    cornerRadius = 24.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      // Day Headers
      Row(modifier = Modifier.fillMaxWidth().padding(start = 34.dp, bottom = 8.dp)) {
        weekDays.forEachIndexed { idx, day ->
          val jDate = JalaliCalendar.fromEpochDay(day)
          val isToday = day == todayEpochDay
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(if (isToday) palette.monoPrimary else Color.Transparent)
              .clickable { onSelectDay(day) }
              .padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(labels.getOrElse(idx) { "" }, style = MaterialTheme.typography.labelSmall, color = if (isToday) palette.onMonoPrimary.copy(alpha = 0.7f) else palette.textMuted)
            Text(strings.formatInt(jDate.day), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (isToday) palette.onMonoPrimary else palette.textPrimary)
          }
        }
      }

      Row(modifier = Modifier.fillMaxWidth().height(gridHeight)) {
        // Compact Hour Labels
        Box(modifier = Modifier.width(34.dp).fillMaxHeight()) {
          for (h in startHour until endHour step 2) {
            Text(
              text = JalaliCalendar.toPersianDigits(String.format("%02d", h)).let { if (strings.isPersian) it else String.format("%02d", h) },
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = palette.textMuted,
              modifier = Modifier.offset(y = hourHeight * (h - startHour) - 5.dp),
            )
          }
        }

        // 7 Day Columns
        Row(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          weekDays.forEach { day ->
            val dayPlans = plansByDay[day].orEmpty()
            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .background(if (day == todayEpochDay) palette.monoSoft else Color.Transparent)
                .border(0.5.dp, palette.border.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .clickable { onSelectDay(day) },
            ) {
              dayPlans.forEach { plan ->
                val cs = max(plan.startMinuteOfDay, startMin)
                val ce = plan.endMinuteOfDay.coerceAtMost(endHour * 60)
                if (ce > cs) {
                  val topDp = hourHeight * ((cs - startMin) / 60f)
                  val hDp = (hourHeight * ((ce - cs) / 60f)).coerceAtLeast(18.dp)
                  val c = subjectColor(plan.colorSnapshotArgb, palette.isDark)
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 1.dp)
                      .offset(y = topDp)
                      .height(hDp - 1.dp)
                      .clip(RoundedCornerShape(6.dp))
                      .background(if (plan.reviewStatus == PlanReviewStatus.DONE) c else c.copy(alpha = 0.72f))
                      .clickable { onTapPlan(plan) }
                      .padding(2.dp),
                  ) {
                    Text(
                      text = plan.title,
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 10.sp, fontWeight = FontWeight.SemiBold),
                      color = onSubjectColor(c),
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
