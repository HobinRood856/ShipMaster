package com.shipmaster.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.theme.LocalShipMasterPalette

@Composable
fun TimeRangeStepperRow(
  startMinute: Int,
  endMinute: Int,
  onStartChange: (Int) -> Unit,
  onEndChange: (Int) -> Unit,
  stepMinutes: Int = 15,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  val duration = (endMinute - startMinute).coerceAtLeast(15)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      MinuteStepperCard(
        label = strings.startTimeLabel,
        minute = startMinute,
        onDecrement = { onStartChange((startMinute - stepMinutes).coerceAtLeast(0)) },
        onIncrement = { onStartChange((startMinute + stepMinutes).coerceAtMost(endMinute - 15).coerceAtLeast(0)) },
        modifier = Modifier.weight(1f),
      )
      MinuteStepperCard(
        label = strings.endTimeLabel,
        minute = endMinute,
        onDecrement = { onEndChange((endMinute - stepMinutes).coerceAtLeast(startMinute + 15)) },
        onIncrement = { onEndChange((endMinute + stepMinutes).coerceAtMost(1440)) },
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(30, 45, 60, 90, 120).forEach { dur ->
          val active = duration == dur
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = if (active) palette.monoPrimary else palette.surfaceSubtle,
            modifier = Modifier
              .clip(RoundedCornerShape(100.dp))
              .clickable {
                onEndChange((startMinute + dur).coerceAtMost(1440))
              },
          ) {
            Text(
              text = JalaliCalendar.formatMinutesShort(dur, strings.isPersian),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = if (active) palette.onMonoPrimary else palette.textSecondary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
      }
      Text(
        text = JalaliCalendar.formatMinutesVerbose(duration, strings.isPersian),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.textPrimary,
      )
    }
  }
}

@Composable
private fun MinuteStepperCard(
  label: String,
  minute: Int,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current

  Surface(
    shape = RoundedCornerShape(16.dp),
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
          modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onDecrement),
        ) {
          Icon(Icons.Outlined.Remove, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.padding(7.dp))
        }
        Text(
          text = JalaliCalendar.formatTime(minute, strings.isPersian),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
          color = palette.textPrimary,
        )
        Surface(
          shape = CircleShape,
          color = palette.surface,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onIncrement),
        ) {
          Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.padding(7.dp))
        }
      }
    }
  }
}
