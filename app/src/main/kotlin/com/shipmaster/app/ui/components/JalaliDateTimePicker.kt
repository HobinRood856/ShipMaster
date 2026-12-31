package com.shipmaster.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.jalali.JalaliDate
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Minimal monochrome Jalali calendar dialog for picking any specific task date.
 */
@Composable
fun JalaliDatePickerDialog(
  initialEpochDay: Long,
  onSelect: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val todayEpochDay = remember { JalaliCalendar.todayEpochDay() }
  val initialDate = remember(initialEpochDay) { JalaliCalendar.fromEpochDay(initialEpochDay) }

  var selectedEpochDay by remember { mutableStateOf(initialEpochDay) }
  var displayYear by remember { mutableIntStateOf(initialDate.year) }
  var displayMonth by remember { mutableIntStateOf(initialDate.month) }

  val firstOfMonth = remember(displayYear, displayMonth) { JalaliDate(displayYear, displayMonth, 1) }
  val leadingBlanks = remember(firstOfMonth) { JalaliCalendar.dayOfWeekIndex(firstOfMonth) }
  val daysInMonth = remember(displayYear, displayMonth) { JalaliCalendar.daysInMonth(displayYear, displayMonth) }
  val weekdayLabels = remember(strings.isPersian) { JalaliCalendar.weekdayShortLabels(strings.isPersian) }
  val selectedDate = remember(selectedEpochDay) { JalaliCalendar.fromEpochDay(selectedEpochDay) }
  val gregorianFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH) }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = palette.surface,
      border = BorderStroke(1.dp, palette.border),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Selected Date Preview
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
          Text(
            text = JalaliCalendar.formatFullDate(selectedDate, strings.isPersian),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
          )
          Text(
            text = JalaliCalendar.toGregorian(selectedDate).format(gregorianFmt),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
          )
        }

        // Month Navigator
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              val (ny, nm) = JalaliCalendar.shiftMonths(displayYear, displayMonth, -1)
              displayYear = ny
              displayMonth = nm
            },
            modifier = Modifier.size(36.dp),
          ) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null, tint = palette.textPrimary)
          }
          Text(
            text = JalaliCalendar.formatMonthYear(displayYear, displayMonth, strings.isPersian),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
          )
          IconButton(
            onClick = {
              val (ny, nm) = JalaliCalendar.shiftMonths(displayYear, displayMonth, 1)
              displayYear = ny
              displayMonth = nm
            },
            modifier = Modifier.size(36.dp),
          ) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = palette.textPrimary)
          }
        }

        // Weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
          weekdayLabels.forEach { lbl ->
            Text(
              text = lbl,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = palette.textMuted,
              textAlign = TextAlign.Center,
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Day Grid (6 rows max)
        val totalCells = leadingBlanks + daysInMonth
        val rows = (totalCells + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
              for (c in 0 until 7) {
                val cellIndex = r * 7 + c
                val dayNum = cellIndex - leadingBlanks + 1
                if (dayNum in 1..daysInMonth) {
                  val epoch = JalaliDate(displayYear, displayMonth, dayNum).toEpochDay()
                  val isSelected = epoch == selectedEpochDay
                  val isToday = epoch == todayEpochDay
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .aspectRatio(1f)
                      .padding(2.dp)
                      .clip(CircleShape)
                      .background(if (isSelected) palette.monoPrimary else Color.Transparent)
                      .then(
                        if (isToday && !isSelected) {
                          Modifier.border(1.5.dp, palette.monoPrimary, CircleShape)
                        } else Modifier,
                      )
                      .clickable { selectedEpochDay = epoch },
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = strings.formatInt(dayNum),
                      style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                      ),
                      color = if (isSelected) palette.onMonoPrimary else palette.textPrimary,
                    )
                  }
                } else {
                  Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                }
              }
            }
          }
        }

        // Quick action row + Cancel / Done
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = palette.surfaceSubtle,
            modifier = Modifier
              .clip(RoundedCornerShape(100.dp))
              .clickable {
                selectedEpochDay = todayEpochDay
                val t = JalaliCalendar.fromEpochDay(todayEpochDay)
                displayYear = t.year
                displayMonth = t.month
              },
          ) {
            Text(
              strings.today,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = palette.textPrimary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
          Spacer(modifier = Modifier.weight(1f))
          OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(14.dp)) {
            Text(strings.cancel, color = palette.textPrimary)
          }
          Button(
            onClick = { onSelect(selectedEpochDay) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = palette.monoPrimary,
              contentColor = palette.onMonoPrimary,
            ),
          ) {
            Text(strings.done)
          }
        }
      }
    }
  }
}

/**
 * Minimal monochrome single-time picker dialog with hour/minute steppers and quick presets.
 */
@Composable
fun SingleTimePickerDialog(
  initialMinuteOfDay: Int,
  onSelect: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val safeInit = initialMinuteOfDay.coerceIn(0, 1439)
  var hour by remember { mutableIntStateOf(safeInit / 60) }
  var minute by remember { mutableIntStateOf(safeInit % 60) }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = palette.surface,
      border = BorderStroke(1.dp, palette.border),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
          text = if (strings.isPersian) "انتخاب ساعت" else "Pick Time",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = palette.textPrimary,
        )

        // Hero digital readout
        Text(
          text = JalaliCalendar.formatTime(hour * 60 + minute, strings.isPersian),
          style = MaterialTheme.typography.displayMedium.copy(
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
          ),
          color = palette.textPrimary,
        )

        // Hour & Minute steppers (always LTR so hour stays left of minute matching HH:MM)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            TimeUnitStepper(
              label = if (strings.isPersian) "ساعت" else "Hour",
              value = strings.formatInt(hour).padStart(2, if (strings.isPersian) '۰' else '0'),
              onDec = { hour = (hour - 1 + 24) % 24 },
              onInc = { hour = (hour + 1) % 24 },
              modifier = Modifier.weight(1f),
            )
            TimeUnitStepper(
              label = if (strings.isPersian) "دقیقه" else "Min",
              value = strings.formatInt(minute).padStart(2, if (strings.isPersian) '۰' else '0'),
              onDec = { minute = (minute - 5 + 60) % 60 },
              onInc = { minute = (minute + 5) % 60 },
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Fine 1-minute adjust chips
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = palette.surfaceSubtle,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { minute = (minute - 1 + 60) % 60 },
          ) {
            Text(
              text = if (strings.isPersian) "−۱ دقیقه" else "−1 min",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = palette.textSecondary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = palette.surfaceSubtle,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.clip(RoundedCornerShape(100.dp)).clickable { minute = (minute + 1) % 60 },
          ) {
            Text(
              text = if (strings.isPersian) "+۱ دقیقه" else "+1 min",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = palette.textSecondary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
        }

        // Quick preset chips
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
          listOf(9 * 60, 12 * 60, 15 * 60, 18 * 60, 21 * 60).forEach { preset ->
            val selected = (hour * 60 + minute) == preset
            Surface(
              shape = RoundedCornerShape(100.dp),
              color = if (selected) palette.monoPrimary else palette.surfaceSubtle,
              modifier = Modifier
                .clip(RoundedCornerShape(100.dp))
                .clickable {
                  hour = preset / 60
                  minute = preset % 60
                },
            ) {
              Text(
                text = JalaliCalendar.formatTime(preset, strings.isPersian),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                color = if (selected) palette.onMonoPrimary else palette.textSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
          OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(14.dp)) {
            Text(strings.cancel, color = palette.textPrimary)
          }
          Button(
            onClick = { onSelect(hour * 60 + minute) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = palette.monoPrimary,
              contentColor = palette.onMonoPrimary,
            ),
          ) {
            Text(strings.done)
          }
        }
      }
    }
  }
}

@Composable
private fun TimeUnitStepper(
  label: String,
  value: String,
  onDec: () -> Unit,
  onInc: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = palette.surfaceSubtle,
    border = BorderStroke(1.dp, palette.border),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = CircleShape,
          color = palette.surface,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDec),
        ) {
          Icon(Icons.Outlined.Remove, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.padding(8.dp))
        }
        Text(
          text = value,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
          color = palette.textPrimary,
        )
        Surface(
          shape = CircleShape,
          color = palette.surface,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onInc),
        ) {
          Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.padding(8.dp))
        }
      }
    }
  }
}
