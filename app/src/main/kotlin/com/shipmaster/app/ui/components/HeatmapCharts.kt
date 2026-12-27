package com.shipmaster.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.jalali.JalaliDate
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.onSubjectColor
import com.shipmaster.app.ui.theme.subjectColor
import com.shipmaster.app.ui.theme.subjectShadeColor

data class HeatmapMatrixRow(
  val id: Long,
  val title: String,
  val colorArgb: Long,
  val iconKey: String?,
  val ratios: List<Float>,
  val labels: List<String>,
)

data class CapsuleBarItem(
  val label: String,
  val value: Float,
  val colorArgb: Long? = null,
  val isHighlighted: Boolean = false,
)

@Composable
fun IntensityLegendRow(
  colorArgb: Long?,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(strings.intensityLow, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
    listOf(0f, 0.25f, 0.5f, 0.75f, 1.0f).forEach { r ->
      val bg = if (colorArgb != null) {
        subjectShadeColor(colorArgb, r, palette)
      } else {
        if (r <= 0f) palette.cellEmpty else palette.monoPrimary.copy(alpha = 0.20f + 0.80f * r)
      }
      Box(
        modifier = Modifier
          .size(11.dp)
          .clip(RoundedCornerShape(3.dp))
          .background(bg),
      )
    }
    Text(strings.intensityHigh, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
  }
}

@Composable
fun WeeklyMatrixCard(
  title: String,
  rows: List<HeatmapMatrixRow>,
  weekDays: LongRange,
  todayEpochDay: Long,
  onSelectRow: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val weekdayLabels = remember(strings.isPersian) { JalaliCalendar.weekdayShortLabels(strings.isPersian) }
  val daysList = remember(weekDays) { weekDays.toList() }

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, palette.border),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)

      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Spacer(modifier = Modifier.width(104.dp))
        daysList.forEachIndexed { idx, day ->
          val isToday = day == todayEpochDay
          Text(
            text = weekdayLabels.getOrElse(idx) { "" },
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (isToday) palette.textPrimary else palette.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }

      rows.forEach { row ->
        val accent = subjectColor(row.colorArgb, palette.isDark)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelectRow(row.id) }
            .padding(vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.width(100.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accent),
            )
            Text(
              text = row.title,
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = palette.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
          daysList.forEachIndexed { idx, day ->
            val ratio = row.ratios.getOrElse(idx) { 0f }
            val cellLabel = row.labels.getOrElse(idx) { "" }
            val bg = subjectShadeColor(row.colorArgb, ratio, palette)
            val isToday = day == todayEpochDay
            Box(
              modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .padding(1.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(bg)
                .border(
                  width = if (isToday) 1.5.dp else 0.dp,
                  color = if (isToday) {
                    if (ratio > 0f) accent else palette.borderStrong
                  } else Color.Transparent,
                  shape = RoundedCornerShape(7.dp),
                ),
              contentAlignment = Alignment.Center,
            ) {
              if (cellLabel.isNotBlank()) {
                Text(
                  text = cellLabel,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = onSubjectColor(bg),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CapsuleBarChartCard(
  title: String,
  items: List<CapsuleBarItem>,
  accentColorArgb: Long?,
  barHeight: Dp = 112.dp,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val maxValue = remember(items) { items.maxOfOrNull { it.value }?.coerceAtLeast(1f) ?: 1f }
  val defaultBase = if (accentColorArgb != null) subjectColor(accentColorArgb, palette.isDark) else palette.monoPrimary

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = palette.surface,
    border = BorderStroke(1.dp, palette.border),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(barHeight + 24.dp),
        horizontalArrangement = Arrangement.spacedBy(if (items.size > 10) 3.dp else 8.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        items.forEach { bar ->
          val ratio = (bar.value / maxValue).coerceIn(0f, 1f)
          val colorArgb = bar.colorArgb ?: accentColorArgb
          val fill = if (colorArgb != null) {
            subjectShadeColor(colorArgb, if (bar.value > 0f) ratio.coerceAtLeast(0.24f) else 0f, palette)
          } else {
            if (bar.isHighlighted) defaultBase
            else defaultBase.copy(alpha = (0.28f + 0.55f * ratio).coerceIn(0.28f, 0.88f))
          }
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .padding(horizontal = if (items.size > 10) 1.dp else 5.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(palette.cellEmpty),
              contentAlignment = Alignment.BottomCenter,
            ) {
              if (bar.value > 0f) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(ratio.coerceIn(0.08f, 1f))
                    .clip(RoundedCornerShape(100.dp))
                    .background(fill),
                )
              }
            }
            Text(
              text = bar.label,
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (bar.isHighlighted) FontWeight.Bold else FontWeight.Normal,
              ),
              color = if (bar.isHighlighted) palette.textPrimary else palette.textMuted,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
fun MonthlyCalendarHeatmap(
  year: Int,
  month: Int,
  ratiosByDay: Map<Long, Float>,
  colorArgb: Long?,
  todayEpochDay: Long,
  selectedEpochDay: Long? = null,
  onSelectDay: ((Long) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val weekdayLabels = remember(strings.isPersian) { JalaliCalendar.weekdayShortLabels(strings.isPersian) }
  val dayCount = remember(year, month) { JalaliCalendar.daysInMonth(year, month) }
  val firstDay = remember(year, month) { JalaliDate(year, month, 1) }
  val firstEpoch = remember(firstDay) { firstDay.toEpochDay() }
  val leading = remember(firstDay) { JalaliCalendar.dayOfWeekIndex(firstDay) }
  val weeks = (leading + dayCount + 6) / 7

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth()) {
      weekdayLabels.forEach { lbl ->
        Text(
          text = lbl,
          style = MaterialTheme.typography.labelSmall,
          color = palette.textMuted,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(1f),
        )
      }
    }
    for (week in 0 until weeks) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        for (col in 0 until 7) {
          val dayOfMonth = week * 7 + col - leading + 1
          if (dayOfMonth !in 1..dayCount) {
            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
          } else {
            val epoch = firstEpoch + (dayOfMonth - 1)
            val ratio = ratiosByDay[epoch] ?: 0f
            val bg = if (colorArgb != null) {
              subjectShadeColor(colorArgb, ratio, palette)
            } else {
              if (ratio <= 0f) palette.cellEmpty
              else palette.monoPrimary.copy(alpha = 0.18f + 0.82f * ratio.coerceIn(0f, 1f))
            }
            val isToday = epoch == todayEpochDay
            val isSelected = epoch == selectedEpochDay
            val ringColor = when {
              isSelected -> palette.monoPrimary
              isToday && colorArgb != null -> subjectColor(colorArgb, palette.isDark)
              isToday -> palette.monoPrimary
              else -> Color.Transparent
            }
            val ink = if (ratio > 0.45f) {
              if (colorArgb != null) onSubjectColor(bg) else palette.onMonoPrimary
            } else {
              palette.textSecondary
            }
            Box(
              modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .border(
                  width = if (isSelected) 2.dp else if (isToday) 1.5.dp else 0.dp,
                  color = ringColor,
                  shape = RoundedCornerShape(10.dp),
                )
                .then(if (onSelectDay != null) Modifier.clickable { onSelectDay(epoch) } else Modifier),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = strings.formatInt(dayOfMonth),
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = ink,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun YearlyContributionHeatmap(
  year: Int,
  ratiosByDay: Map<Long, Float>,
  colorArgb: Long?,
  todayEpochDay: Long,
  cellSize: Dp = 11.dp,
  cellGap: Dp = 3.dp,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current

  val gridData = remember(year) {
    val range = JalaliCalendar.yearEpochDayRange(year)
    val start = range.first
    val end = range.last
    val leading = JalaliCalendar.dayOfWeekIndex(start)
    val total = (end - start + 1L).toInt()
    Triple(start, leading, ((leading + total + 6) / 7) to end)
  }
  val startDay = gridData.first
  val leadingPad = gridData.second
  val weekCount = gridData.third.first
  val endDay = gridData.third.second

  val monthHeaders = remember(year, weekCount, strings.isPersian) {
    val map = HashMap<Int, String>()
    for (m in 1..12) {
      val firstOfMonth = JalaliDate(year, m, 1).toEpochDay()
      val col = ((firstOfMonth - startDay).toInt() + leadingPad) / 7
      if (!map.containsKey(col)) map[col] = JalaliCalendar.monthShortName(m, strings.isPersian)
    }
    map
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(cellGap)) {
      for (col in 0 until weekCount) {
        val label = monthHeaders[col]
        Box(modifier = Modifier.width(cellSize), contentAlignment = Alignment.CenterStart) {
          if (label != null) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, softWrap = false)
          }
        }
      }
    }
    for (row in 0 until 7) {
      Row(horizontalArrangement = Arrangement.spacedBy(cellGap)) {
        for (col in 0 until weekCount) {
          val epoch = startDay + (col * 7 + row - leadingPad).toLong()
          if (epoch < startDay || epoch > endDay) {
            Spacer(modifier = Modifier.size(cellSize))
          } else {
            val ratio = ratiosByDay[epoch] ?: 0f
            val bg = if (colorArgb != null) {
              subjectShadeColor(colorArgb, ratio, palette)
            } else {
              if (ratio <= 0f) palette.cellEmpty
              else palette.monoPrimary.copy(alpha = 0.18f + 0.82f * ratio.coerceIn(0f, 1f))
            }
            Box(
              modifier = Modifier
                .size(cellSize)
                .clip(RoundedCornerShape(3.dp))
                .background(bg)
                .border(
                  width = if (epoch == todayEpochDay) 1.dp else 0.dp,
                  color = if (epoch == todayEpochDay) palette.monoPrimary else Color.Transparent,
                  shape = RoundedCornerShape(3.dp),
                ),
            )
          }
        }
      }
    }
  }
}

@Composable
fun DualComparisonBarRow(
  label: String,
  colorArgb: Long,
  plannedMinutes: Int,
  actualMinutes: Int,
  maxMinutes: Int,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val subjColor = subjectColor(colorArgb, palette.isDark)
  val denom = maxMinutes.coerceAtLeast(1).toFloat()
  val pRatio = (plannedMinutes / denom).coerceIn(0f, 1f)
  val aRatio = (actualMinutes / denom).coerceIn(0f, 1f)

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(subjColor))
        Text(
          text = label,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          color = palette.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = "${JalaliCalendar.formatMinutesShort(actualMinutes, strings.isPersian)} / ${JalaliCalendar.formatMinutesShort(plannedMinutes, strings.isPersian)}",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = palette.textSecondary,
      )
    }

    // Planned bar (soft translucent tint)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(7.dp)
        .clip(RoundedCornerShape(100.dp))
        .background(palette.cellEmpty),
    ) {
      if (plannedMinutes > 0) {
        Box(
          modifier = Modifier
            .fillMaxWidth(pRatio.coerceAtLeast(0.03f))
            .fillMaxHeight()
            .clip(RoundedCornerShape(100.dp))
            .background(subjColor.copy(alpha = 0.34f)),
        )
      }
    }

    // Actual bar (solid vivid subject color)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(RoundedCornerShape(100.dp))
        .background(palette.cellEmpty),
    ) {
      if (actualMinutes > 0) {
        Box(
          modifier = Modifier
            .fillMaxWidth(aRatio.coerceAtLeast(0.03f))
            .fillMaxHeight()
            .clip(RoundedCornerShape(100.dp))
            .background(subjColor),
        )
      }
    }
  }
}

@Composable
fun MonochromePillSegmentBar(
  options: List<String>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  Surface(
    shape = RoundedCornerShape(100.dp),
    color = palette.surfaceSubtle,
    border = BorderStroke(1.dp, palette.border),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      options.forEachIndexed { idx, label ->
        val selected = idx == selectedIndex
        Surface(
          shape = RoundedCornerShape(100.dp),
          color = if (selected) palette.monoPrimary else Color.Transparent,
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(100.dp))
            .clickable { onSelect(idx) },
        ) {
          Box(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              ),
              color = if (selected) palette.onMonoPrimary else palette.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
