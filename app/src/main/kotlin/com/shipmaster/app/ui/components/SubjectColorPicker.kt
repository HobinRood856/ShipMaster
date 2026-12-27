package com.shipmaster.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shipmaster.app.domain.color.SubjectColorPalette
import com.shipmaster.app.domain.color.SubjectColorScale
import com.shipmaster.app.ui.i18n.LocalStrings
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.onSubjectColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectColorPicker(
  selectedArgb: Long,
  onSelectArgb: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalShipMasterPalette.current
  val strings = LocalStrings.current
  var showCustom by remember { mutableStateOf(false) }

  val initialHsl = remember(selectedArgb) {
    FloatArray(3).also { SubjectColorScale.argbToHsl(selectedArgb, it) }
  }
  var hue by remember { mutableFloatStateOf(initialHsl[0]) }
  var sat by remember { mutableFloatStateOf(initialHsl[1].coerceIn(0.25f, 1f)) }
  var light by remember { mutableFloatStateOf(initialHsl[2].coerceIn(0.30f, 0.72f)) }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = strings.pickColor,
        style = MaterialTheme.typography.labelLarge,
        color = palette.textSecondary,
      )
      Text(
        text = SubjectColorScale.toHexString(selectedArgb),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.textMuted,
      )
    }

    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(9.dp),
      verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
      SubjectColorPalette.swatches.forEach { swatch ->
        val isSelected = (swatch.argb and 0x00FFFFFFL) == (selectedArgb and 0x00FFFFFFL)
        val c = Color(SubjectColorScale.ensureOpaque(swatch.argb))
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(c)
            .border(
              width = if (isSelected) 2.5.dp else 1.dp,
              color = if (isSelected) palette.textPrimary else Color.Black.copy(alpha = 0.08f),
              shape = CircleShape,
            )
            .clickable {
              onSelectArgb(swatch.argb)
              val hsl = FloatArray(3)
              SubjectColorScale.argbToHsl(swatch.argb, hsl)
              hue = hsl[0]
              sat = hsl[1].coerceIn(0.25f, 1f)
              light = hsl[2].coerceIn(0.30f, 0.72f)
            },
          contentAlignment = Alignment.Center,
        ) {
          if (isSelected) {
            Icon(
              imageVector = Icons.Outlined.Check,
              contentDescription = null,
              tint = onSubjectColor(c),
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier
        .clip(RoundedCornerShape(10.dp))
        .clickable { showCustom = !showCustom }
        .padding(vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(16.dp)
          .clip(CircleShape)
          .background(
            Brush.sweepGradient(
              listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red),
            ),
          ),
      )
      Text(
        text = if (strings.isPersian) {
          if (showCustom) "بستن رنگ سفارشی" else "ساخت رنگ دلخواه…"
        } else {
          if (showCustom) "Hide custom color" else "Custom color…"
        },
        style = MaterialTheme.typography.labelMedium,
        color = palette.textSecondary,
      )
    }

    if (showCustom) {
      val preview = Color(SubjectColorScale.hslToArgb(hue, sat, light))
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(
              Brush.horizontalGradient(
                List(7) { i -> Color(SubjectColorScale.hslToArgb(i * 60f, sat, light)) },
              ),
            ),
        )
        Slider(
          value = hue,
          onValueChange = {
            hue = it
            onSelectArgb(SubjectColorScale.hslToArgb(hue, sat, light).toLong() and 0xFFFFFFFFL)
          },
          valueRange = 0f..359f,
          colors = SliderDefaults.colors(
            thumbColor = preview,
            activeTrackColor = preview,
            inactiveTrackColor = palette.border,
          ),
        )
        Slider(
          value = sat,
          onValueChange = {
            sat = it
            onSelectArgb(SubjectColorScale.hslToArgb(hue, sat, light).toLong() and 0xFFFFFFFFL)
          },
          valueRange = 0.15f..1f,
          colors = SliderDefaults.colors(
            thumbColor = preview,
            activeTrackColor = preview,
            inactiveTrackColor = palette.border,
          ),
        )
        Slider(
          value = light,
          onValueChange = {
            light = it
            onSelectArgb(SubjectColorScale.hslToArgb(hue, sat, light).toLong() and 0xFFFFFFFFL)
          },
          valueRange = 0.25f..0.75f,
          colors = SliderDefaults.colors(
            thumbColor = preview,
            activeTrackColor = preview,
            inactiveTrackColor = palette.border,
          ),
        )
      }
    }
  }
}
