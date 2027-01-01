package com.shipmaster.app.ui.reports

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shipmaster.app.data.db.TimeEntryWithDetails
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.stats.HabitStatsCalculator
import com.shipmaster.app.domain.stats.TodoStatsCalculator
import com.shipmaster.app.ui.components.CapsuleBarChartCard
import com.shipmaster.app.ui.components.CapsuleBarItem
import com.shipmaster.app.ui.components.DualComparisonBarRow
import com.shipmaster.app.ui.components.HeatmapMatrixRow
import com.shipmaster.app.ui.components.IntensityLegendRow
import com.shipmaster.app.ui.components.MonochromePillSegmentBar
import com.shipmaster.app.ui.components.MonthlyCalendarHeatmap
import com.shipmaster.app.ui.components.ShipMasterEaseOut
import com.shipmaster.app.ui.components.WeeklyMatrixCard
import com.shipmaster.app.ui.components.YearlyContributionHeatmap
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.onboarding.CoachMarkTarget
import com.shipmaster.app.ui.onboarding.coachMarkTarget
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.subjectColor
import com.shipmaster.app.util.ExportFileHelper
import com.shipmaster.app.util.ExportFormat
import kotlinx.coroutines.launch

@Composable
fun ReportsScreen(
  uiState: ReportsUiState,
  onOpenSettings: () -> Unit,
  onSelectTab: (ReportTab) -> Unit,
  onSelectPeriod: (ReportPeriod) -> Unit,
  onStepPeriod: (Int) -> Unit,
  onGoToToday: () -> Unit,
  onDeleteEntry: (Long) -> Unit,
  onLoadExportEntries: suspend () -> List<TimeEntryWithDetails>,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val aDate = uiState.anchorDate
  val periodTitle = when (uiState.period) {
    ReportPeriod.DAILY -> JalaliCalendar.formatFullDate(aDate, strings.isPersian)
    ReportPeriod.WEEKLY -> JalaliCalendar.formatWeekRange(aDate, strings.isPersian)
    ReportPeriod.MONTHLY -> JalaliCalendar.formatMonthYear(aDate.year, aDate.month, strings.isPersian)
    ReportPeriod.YEARLY -> JalaliCalendar.formatYear(aDate.year, strings.isPersian)
  }

  LazyColumn(
    modifier = modifier.fillMaxSize().background(palette.background),
    contentPadding = PaddingValues(
      top = contentPadding.calculateTopPadding() + 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 28.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "header") {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(strings.reportsTitle, style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
        IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
          Icon(Icons.Outlined.Settings, contentDescription = strings.settingsTitle, tint = palette.textSecondary)
        }
      }
    }

    item(key = "report_tabs") {
      MonochromePillSegmentBar(
        options = listOf(strings.reportTabCompare, strings.reportTabTime, strings.reportTabTasks, strings.reportTabHabits),
        selectedIndex = uiState.tab.ordinal,
        onSelect = { onSelectTab(ReportTab.entries[it]) },
        modifier = Modifier
          .padding(horizontal = 20.dp)
          .coachMarkTarget(CoachMarkTarget.REPORTS_TABS, cornerRadius = 100.dp),
      )
    }

    item(key = "period_bar") {
      Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MonochromePillSegmentBar(
          options = listOf(strings.periodDaily, strings.periodWeekly, strings.periodMonthly, strings.periodYearly),
          selectedIndex = uiState.period.ordinal,
          onSelect = { onSelectPeriod(ReportPeriod.entries[it]) },
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(shape = RoundedCornerShape(100.dp), color = palette.surface, border = BorderStroke(1.dp, palette.border)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = { onStepPeriod(-1) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
              }
              Text(periodTitle, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary, modifier = Modifier.padding(horizontal = 6.dp))
              IconButton(onClick = { onStepPeriod(1) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
              }
            }
          }
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = palette.monoSoft,
            modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable(onClick = onGoToToday),
          ) {
            Text(strings.today, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
          }
        }
      }
    }

    when (uiState.tab) {
      ReportTab.COMPARE -> {
        val summary = uiState.planVsActual
        if (summary == null || (summary.totalPlans == 0 && summary.totalActualMinutes == 0)) {
          item(key = "cmp_empty") { EmptyReportCard(strings.noDataForPeriod) }
        } else {
          // Hero Adherence Card
          item(key = "cmp_hero") {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = palette.surface,
              border = BorderStroke(1.dp, palette.border),
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .animateItem(fadeInSpec = tween(260, easing = ShipMasterEaseOut), fadeOutSpec = tween(140)),
            ) {
              Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                  Column {
                    Text(strings.adherenceLabel, style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
                    AnimatedContent(
                      targetState = strings.formatPct(summary.adherenceRatio),
                      transitionSpec = {
                        (fadeIn(tween(220, easing = ShipMasterEaseOut)) + scaleIn(tween(220, easing = ShipMasterEaseOut), initialScale = 0.92f)) togetherWith
                          fadeOut(tween(120))
                      },
                      label = "adherencePct",
                    ) { pctText ->
                      Text(
                        pctText,
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                        color = palette.textPrimary,
                      )
                    }
                  }
                  Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${strings.plannedLabel}: ${JalaliCalendar.formatMinutesShort(summary.totalPlannedMinutes, strings.isPersian)}", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Text("${strings.actualLabel}: ${JalaliCalendar.formatMinutesShort(summary.totalActualMinutes, strings.isPersian)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                  }
                }

                // Breakdown metric chips
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  MetricPill(strings.statusDone, strings.formatInt(summary.doneCount), Modifier.weight(1f))
                  MetricPill(if (strings.isPersian) "نیمه‌کاره" else "Partial", strings.formatInt(summary.partialCount), Modifier.weight(1f))
                  MetricPill(strings.statusMissed, strings.formatInt(summary.missedCount), Modifier.weight(1f))
                  MetricPill(strings.unplannedLabel, JalaliCalendar.formatMinutesShort(summary.unplannedActualMinutes, strings.isPersian), Modifier.weight(1f))
                }
              }
            }
          }

          // Dual Subject Comparison Bars
          if (summary.subjectRows.isNotEmpty()) {
            item(key = "cmp_subjects") {
              val maxMin = summary.subjectRows.maxOf { maxOf(it.plannedMinutes, it.actualMinutes) }.coerceAtLeast(1)
              Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp)
                  .animateItem(fadeInSpec = tween(260, easing = ShipMasterEaseOut), fadeOutSpec = tween(140)),
              ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                  Text(strings.subjectComparisonTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                  summary.subjectRows.forEach { row ->
                    DualComparisonBarRow(
                      label = row.label,
                      colorArgb = row.colorArgb,
                      plannedMinutes = row.plannedMinutes,
                      actualMinutes = row.actualMinutes,
                      maxMinutes = maxMin,
                    )
                  }
                }
              }
            }
          }

          // Daily Adherence Trend
          if (summary.dailyPoints.size > 1 && summary.dailyPoints.size <= 31) {
            item(key = "cmp_trend") {
              val barItems = summary.dailyPoints.map { pt ->
                val jd = JalaliCalendar.fromEpochDay(pt.epochDay)
                val lbl = if (summary.dailyPoints.size <= 7) {
                  JalaliCalendar.weekdayShortLabels(strings.isPersian)[JalaliCalendar.dayOfWeekIndex(jd)]
                } else {
                  if (jd.day % 5 == 1 || jd.day == 1) strings.formatInt(jd.day) else ""
                }
                CapsuleBarItem(
                  label = lbl,
                  value = pt.adherenceRatio * 100f,
                  isHighlighted = pt.epochDay == uiState.todayEpochDay,
                )
              }
              CapsuleBarChartCard(
                title = strings.dailyAdherenceTitle,
                items = barItems,
                accentColorArgb = null,
                modifier = Modifier
                  .padding(horizontal = 20.dp)
                  .animateItem(fadeInSpec = tween(280, easing = ShipMasterEaseOut), fadeOutSpec = tween(140)),
              )
            }
          }

          // Missed / Replaced Reflection Log
          if (summary.missedOrReplacedBlocks.isNotEmpty()) {
            item(key = "cmp_missed") {
              Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp)
                  .animateItem(fadeInSpec = tween(260, easing = ShipMasterEaseOut), fadeOutSpec = tween(140)),
              ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text(strings.missedReviewTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                  summary.missedOrReplacedBlocks.take(12).forEach { m ->
                    val c = subjectColor(m.block.colorSnapshotArgb, palette.isDark)
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                      Box(modifier = Modifier.padding(top = 5.dp).width(4.dp).height(26.dp).clip(RoundedCornerShape(100.dp)).background(c))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(m.block.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                        val meta = "${JalaliCalendar.formatShortDate(JalaliCalendar.fromEpochDay(m.block.epochDay), strings.isPersian)} · ${strings.reviewStatusLabel(m.block.reviewStatus)}"
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = palette.danger)
                        if (m.reason.isNotBlank()) {
                          Text(m.reason, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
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

      ReportTab.TIME -> {
        item(key = "time_hero") {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
          ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(
                strings.formatDurationVerbose(uiState.timeTotalMs),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = {
                    scope.launch {
                      val all = onLoadExportEntries()
                      ExportFileHelper.createAndShare(context, all, ExportFormat.CSV, "shipmaster_time_report", strings.isPersian)
                    }
                  },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(strings.exportCsv, color = palette.textPrimary, maxLines = 1)
                }
                OutlinedButton(
                  onClick = {
                    scope.launch {
                      val all = onLoadExportEntries()
                      ExportFileHelper.createAndShare(context, all, ExportFormat.XLSX, "shipmaster_time_report", strings.isPersian)
                    }
                  },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(strings.exportXlsx, color = palette.textPrimary, maxLines = 1)
                }
              }
              if (uiState.timeByCategoryMs.isNotEmpty()) {
                val maxMs = uiState.timeByCategoryMs.maxOf { it.second }.coerceAtLeast(1L).toFloat()
                uiState.timeByCategoryMs.forEach { (cat, ms) ->
                  val c = subjectColor(cat.colorArgb, palette.isDark)
                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Text(cat.name, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                      Text(strings.formatDurationShort(ms), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = c)
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(100.dp)).background(palette.cellEmpty)) {
                      Box(modifier = Modifier.fillMaxWidth((ms / maxMs).coerceIn(0.04f, 1f)).fillMaxHeight().clip(RoundedCornerShape(100.dp)).background(c))
                    }
                  }
                }
              }
            }
          }
        }

        if (uiState.periodEntries.isNotEmpty()) {
          item(key = "entries_hdr") {
            Text(strings.timeEntriesTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, modifier = Modifier.padding(horizontal = 20.dp))
          }
          items(uiState.periodEntries.take(40), key = { "entry_${it.entry.id}" }) { item ->
            val c = subjectColor(item.resolvedColorArgb, palette.isDark)
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = palette.surface,
              border = BorderStroke(1.dp, palette.border),
              modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            ) {
              Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.width(4.dp).height(34.dp).clip(RoundedCornerShape(100.dp)).background(c))
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.resolvedSubtodoTitle.ifBlank { item.resolvedTaskTitle.ifBlank { item.resolvedCategoryName } }, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(JalaliCalendar.formatShortDate(JalaliCalendar.toJalali(item.entry.startEpochMs), strings.isPersian) + " · " + item.resolvedCategoryName, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                }
                Text(strings.formatDurationShort(item.entry.durationMs), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = c)
                IconButton(onClick = { onDeleteEntry(item.entry.id) }, modifier = Modifier.size(26.dp)) {
                  Icon(Icons.Outlined.Close, contentDescription = strings.delete, tint = palette.textMuted, modifier = Modifier.size(15.dp))
                }
              }
            }
          }
        }
      }

      ReportTab.TASKS -> {
        item(key = "tasks_stats") {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
          ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                "${strings.formatInt(uiState.todoCompletedCount)} ${if (strings.isPersian) "کار انجام‌شده" else "tasks completed"}",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
              )
              when (uiState.period) {
                ReportPeriod.MONTHLY -> {
                  MonthlyCalendarHeatmap(
                    year = aDate.year,
                    month = aDate.month,
                    ratiosByDay = uiState.todoRatiosByDay,
                    colorArgb = null,
                    todayEpochDay = uiState.todayEpochDay,
                  )
                  IntensityLegendRow(null)
                }
                ReportPeriod.YEARLY -> {
                  YearlyContributionHeatmap(
                    year = aDate.year,
                    ratiosByDay = uiState.todoRatiosByDay,
                    colorArgb = null,
                    todayEpochDay = uiState.todayEpochDay,
                  )
                  IntensityLegendRow(null)
                }
                else -> Unit
              }
            }
          }
        }
        if (uiState.period == ReportPeriod.WEEKLY && uiState.categories.isNotEmpty()) {
          val cells = TodoStatsCalculator.buildMatrixCells(uiState.categories, uiState.todos, uiState.dayRange)
          val rows = uiState.categories.map { cat ->
            val list = cells[cat.id].orEmpty()
            HeatmapMatrixRow(
              id = cat.id,
              title = cat.name,
              colorArgb = cat.colorArgb,
              iconKey = cat.iconKey,
              ratios = list.map { it.ratio },
              labels = list.map { if (it.completedCount > 0) strings.formatInt(it.completedCount) else "" },
            )
          }
          item(key = "tasks_matrix") {
            WeeklyMatrixCard(
              title = strings.weeklyMatrixTitle,
              rows = rows,
              weekDays = uiState.dayRange,
              todayEpochDay = uiState.todayEpochDay,
              onSelectRow = {},
              modifier = Modifier.padding(horizontal = 20.dp),
            )
          }
        }
      }

      ReportTab.HABITS -> {
        item(key = "habits_stats") {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
          ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                JalaliCalendar.formatMinutesVerbose(uiState.habitTotalMinutes, strings.isPersian),
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
              )
              when (uiState.period) {
                ReportPeriod.MONTHLY -> {
                  MonthlyCalendarHeatmap(
                    year = aDate.year,
                    month = aDate.month,
                    ratiosByDay = uiState.habitRatiosByDay,
                    colorArgb = null,
                    todayEpochDay = uiState.todayEpochDay,
                  )
                  IntensityLegendRow(null)
                }
                ReportPeriod.YEARLY -> {
                  YearlyContributionHeatmap(
                    year = aDate.year,
                    ratiosByDay = uiState.habitRatiosByDay,
                    colorArgb = null,
                    todayEpochDay = uiState.todayEpochDay,
                  )
                  IntensityLegendRow(null)
                }
                else -> Unit
              }
            }
          }
        }
        if (uiState.period == ReportPeriod.WEEKLY && uiState.habits.isNotEmpty()) {
          val lookup = HabitStatsCalculator.buildLogLookup(uiState.habitLogs)
          val rows = uiState.habits.map { h ->
            val bd = HabitStatsCalculator.buildHabitBreakdown(h, uiState.dayRange, lookup[h.id].orEmpty(), uiState.todayEpochDay)
            HeatmapMatrixRow(
              id = h.id,
              title = h.name,
              colorArgb = h.colorArgb,
              iconKey = h.iconKey,
              ratios = bd.cells.map { it.rawRatio },
              labels = bd.cells.map { if (it.actualMinutes > 0) strings.formatInt(it.actualMinutes) else "" },
            )
          }
          item(key = "habits_matrix") {
            WeeklyMatrixCard(
              title = strings.weeklyMatrixTitle,
              rows = rows,
              weekDays = uiState.dayRange,
              todayEpochDay = uiState.todayEpochDay,
              onSelectRow = {},
              modifier = Modifier.padding(horizontal = 20.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MetricPill(label: String, value: String, modifier: Modifier = Modifier) {
  val palette = LocalShipMasterPalette.current
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = palette.surfaceSubtle,
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary, maxLines = 1)
      Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun EmptyReportCard(message: String) {
  val palette = LocalShipMasterPalette.current
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, palette.border),
    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
  ) {
    Text(message, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted, modifier = Modifier.padding(24.dp))
  }
}
