package com.shipmaster.app.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import com.shipmaster.app.data.prefs.ThemeMode
import com.shipmaster.app.data.prefs.UserSettings
import com.shipmaster.app.ui.theme.buildMonochromePalette
import kotlin.math.min

/**
 * Dynamically scales widget typography based on actual Glance widget dimensions
 * so resizing any widget larger makes titles, items, metadata, and counters
 * crisply larger and effortlessly readable (fixing the tiny-font issue from earlier apps).
 */
data class WidgetTypeScale(
  val title: TextUnit,
  val subtitle: TextUnit,
  val body: TextUnit,
  val meta: TextUnit,
  val badge: TextUnit,
  val hero: TextUnit,
  val iconSizeDp: Int,
  val checkSizeDp: Int,
  val padHDp: Int,
  val padVDp: Int,
  val rowGapDp: Int,
  val rowPadVDp: Int,
  val dotSizeDp: Int,
  val scaleFactor: Float,
)

object WidgetTypography {
  fun fromSize(size: DpSize): WidgetTypeScale {
    val w = size.width.value.coerceAtLeast(60f)
    val h = size.height.value.coerceAtLeast(60f)
    val areaFactor = kotlin.math.sqrt((w * h) / (230f * 150f))
    val axisFactor = min(w / 210f, h / 130f)
    val scale = (0.55f * areaFactor + 0.45f * axisFactor).coerceIn(0.88f, 1.55f)

    fun spScaled(base: Float, minFloor: Float, maxCeil: Float): TextUnit =
      (base * scale).coerceIn(minFloor, maxCeil).sp

    return WidgetTypeScale(
      title = spScaled(17f, 15f, 25f),
      subtitle = spScaled(12.5f, 11.5f, 17f),
      body = spScaled(14f, 12.5f, 19.5f),
      meta = spScaled(11.8f, 11f, 16f),
      badge = spScaled(12f, 11f, 16.5f),
      hero = spScaled(23f, 18f, 34f),
      iconSizeDp = (20f * scale).toInt().coerceIn(16, 28),
      checkSizeDp = (28f * scale).toInt().coerceIn(24, 38),
      padHDp = (14f * scale).toInt().coerceIn(10, 22),
      padVDp = (12f * scale).toInt().coerceIn(9, 20),
      rowGapDp = (6f * scale).toInt().coerceIn(4, 10),
      rowPadVDp = (8f * scale).toInt().coerceIn(6, 13),
      dotSizeDp = (10f * scale).toInt().coerceIn(8, 15),
      scaleFactor = scale,
    )
  }
}

data class WidgetColors(
  val background: GlanceColorProvider,
  val surfacePill: GlanceColorProvider,
  val cellEmpty: GlanceColorProvider,
  val textPrimary: GlanceColorProvider,
  val textSecondary: GlanceColorProvider,
  val textMuted: GlanceColorProvider,
  val monoPrimary: GlanceColorProvider,
  val onMonoPrimary: GlanceColorProvider,
  val danger: GlanceColorProvider,
)

data class WidgetConcretePalette(
  val background: Color,
  val surfacePill: Color,
  val cellEmpty: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val monoPrimary: Color,
  val onMonoPrimary: Color,
  val danger: Color,
  val isDark: Boolean,
)

object WidgetThemeResolver {
  fun resolveGlanceColors(settings: UserSettings): WidgetColors {
    val light = buildMonochromePalette(isDark = false)
    val dark = buildMonochromePalette(isDark = true)
    fun pick(l: Color, d: Color) = when (settings.themeMode) {
      ThemeMode.SYSTEM -> ColorProvider(day = l, night = d)
      ThemeMode.LIGHT -> ColorProvider(day = l, night = l)
      ThemeMode.DARK -> ColorProvider(day = d, night = d)
    }
    return WidgetColors(
      background = pick(light.surface, dark.background),
      surfacePill = pick(light.background, dark.surface),
      cellEmpty = pick(light.cellEmpty, dark.cellEmpty),
      textPrimary = pick(light.textPrimary, dark.textPrimary),
      textSecondary = pick(light.textSecondary, dark.textSecondary),
      textMuted = pick(light.textMuted, dark.textMuted),
      monoPrimary = pick(light.monoPrimary, dark.monoPrimary),
      onMonoPrimary = pick(light.onMonoPrimary, dark.onMonoPrimary),
      danger = pick(light.danger, dark.danger),
    )
  }

  fun resolveConcretePalette(settings: UserSettings, isSystemDark: Boolean): WidgetConcretePalette {
    val isDark = when (settings.themeMode) {
      ThemeMode.SYSTEM -> isSystemDark
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }
    val p = buildMonochromePalette(isDark)
    return WidgetConcretePalette(
      background = if (isDark) p.background else p.surface,
      surfacePill = if (isDark) p.surface else p.background,
      cellEmpty = p.cellEmpty,
      textPrimary = p.textPrimary,
      textSecondary = p.textSecondary,
      textMuted = p.textMuted,
      monoPrimary = p.monoPrimary,
      onMonoPrimary = p.onMonoPrimary,
      danger = p.danger,
      isDark = isDark,
    )
  }
}
