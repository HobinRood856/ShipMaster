package com.shipmaster.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.shipmaster.app.R
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.data.prefs.ThemeMode
import com.shipmaster.app.data.prefs.ThemeStyle
import com.shipmaster.app.domain.color.SubjectColorScale

val VazirmatnFontFamily = FontFamily(
  Font(R.font.vazirmatn_regular, FontWeight.Normal),
  Font(R.font.vazirmatn_medium, FontWeight.Medium),
  Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
  Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

val LoraFontFamily = FontFamily(
  Font(R.font.lora_regular, FontWeight.Normal),
  Font(R.font.lora_medium, FontWeight.Medium),
  Font(R.font.lora_semibold, FontWeight.SemiBold),
  Font(R.font.lora_bold, FontWeight.Bold),
)

/**
 * Strictly monochrome Black & White One UI palette for all ShipMaster chrome.
 * Only subject-scoped elements (categories/jobs, todos, sub-todos, timers,
 * habits, planner blocks, charts, and heatmaps) carry their subject's color.
 */
@Immutable
data class ShipMasterPalette(
  val background: Color,
  val surface: Color,
  val surfaceSubtle: Color,
  val cellEmpty: Color,
  val border: Color,
  val borderStrong: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val monoPrimary: Color,
  val onMonoPrimary: Color,
  val monoSoft: Color,
  val danger: Color,
  val success: Color,
  val warning: Color,
  val isDark: Boolean,
)

val LocalShipMasterPalette = staticCompositionLocalOf {
  buildMonochromePalette(isDark = false)
}

val LocalThemeStyle = staticCompositionLocalOf {
  ThemeStyle.MINIMAL
}

fun buildLiquidGlassPalette(isDark: Boolean): ShipMasterPalette = if (isDark) {
  ShipMasterPalette(
    background = Color(0xFF060911),
    surface = Color(0x1EFFFFFF),
    surfaceSubtle = Color(0x12FFFFFF),
    cellEmpty = Color(0x1CFFFFFF),
    border = Color(0x38FFFFFF),
    borderStrong = Color(0x66FFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFD7DCE8),
    textMuted = Color(0xFF9AA3B8),
    monoPrimary = Color(0xFFFFFFFF),
    onMonoPrimary = Color(0xFF0A101D),
    monoSoft = Color(0x2EFFFFFF),
    danger = Color(0xFFFF7575),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    isDark = true,
  )
} else {
  ShipMasterPalette(
    background = Color(0xFFE7EEF6),
    surface = Color(0xADFFFFFF),
    surfaceSubtle = Color(0x70FFFFFF),
    cellEmpty = Color(0x1E0F172A),
    border = Color(0xD9FFFFFF),
    borderStrong = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF0C1422),
    textSecondary = Color(0xFF39465D),
    textMuted = Color(0xFF66738B),
    monoPrimary = Color(0xFF0C1422),
    onMonoPrimary = Color(0xFFFFFFFF),
    monoSoft = Color(0x99FFFFFF),
    danger = Color(0xFFD63B3B),
    success = Color(0xFF15803D),
    warning = Color(0xFFD97706),
    isDark = false,
  )
}

fun buildMonochromePalette(isDark: Boolean): ShipMasterPalette = if (isDark) {
  ShipMasterPalette(
    background = Color(0xFF000000),
    surface = Color(0xFF111113),
    surfaceSubtle = Color(0xFF1B1B1E),
    cellEmpty = Color(0xFF202024),
    border = Color(0xFF27272C),
    borderStrong = Color(0xFF404048),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFC2C2CA),
    textMuted = Color(0xFF7D7D87),
    monoPrimary = Color(0xFFFFFFFF),
    onMonoPrimary = Color(0xFF09090B),
    monoSoft = Color(0x24FFFFFF),
    danger = Color(0xFFFF6B6B),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    isDark = true,
  )
} else {
  ShipMasterPalette(
    background = Color(0xFFF5F5F7),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEDEDEF),
    cellEmpty = Color(0xFFE9E9EE),
    border = Color(0xFFE0E0E6),
    borderStrong = Color(0xFFC3C3CC),
    textPrimary = Color(0xFF09090B),
    textSecondary = Color(0xFF46464F),
    textMuted = Color(0xFF7C7C86),
    monoPrimary = Color(0xFF09090B),
    onMonoPrimary = Color(0xFFFFFFFF),
    monoSoft = Color(0x14000000),
    danger = Color(0xFFD63B3B),
    success = Color(0xFF15803D),
    warning = Color(0xFFD97706),
    isDark = false,
  )
}

fun subjectColor(colorArgb: Long, isDark: Boolean): Color =
  Color(SubjectColorScale.adaptArgb(colorArgb, isDark))

fun subjectShadeColor(
  colorArgb: Long,
  ratio: Float,
  palette: ShipMasterPalette,
): Color = Color(SubjectColorScale.shadeArgbForRatio(colorArgb, ratio, colorToArgbInt(palette.cellEmpty), palette.isDark))

fun subjectSoftColor(colorArgb: Long, isDark: Boolean): Color =
  Color(SubjectColorScale.softContainerArgb(colorArgb, isDark))

fun onSubjectColor(color: Color): Color =
  Color(SubjectColorScale.contrastInkArgb(colorToArgbInt(color)))

fun colorToArgbInt(color: Color): Int {
  val a = (color.alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
  val r = (color.red * 255f + 0.5f).toInt().coerceIn(0, 255)
  val g = (color.green * 255f + 0.5f).toInt().coerceIn(0, 255)
  val b = (color.blue * 255f + 0.5f).toInt().coerceIn(0, 255)
  return (a shl 24) or (r shl 16) or (g shl 8) or b
}

private fun buildTypography(isPersian: Boolean): Typography {
  val displayFamily = if (isPersian) VazirmatnFontFamily else LoraFontFamily
  val bodyFamily = VazirmatnFontFamily
  return Typography(
    displayLarge = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 48.sp,
      lineHeight = 54.sp,
      fontFeatureSettings = "tnum",
    ),
    headlineLarge = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 28.sp,
      lineHeight = 36.sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 24.sp,
      lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 19.sp,
      lineHeight = 27.sp,
    ),
    titleMedium = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 16.sp,
      lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 15.sp,
      lineHeight = 23.sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 14.sp,
      lineHeight = 21.sp,
    ),
    bodySmall = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 12.sp,
      lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 14.sp,
      lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 12.sp,
      lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 11.sp,
      lineHeight = 14.sp,
    ),
  )
}

@Composable
fun ShipMasterTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  themeStyle: ThemeStyle = ThemeStyle.MINIMAL,
  language: AppLanguage = AppLanguage.PERSIAN,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }
  val palette = when (themeStyle) {
    ThemeStyle.MINIMAL -> buildMonochromePalette(isDark)
    ThemeStyle.LIQUID_GLASS -> buildLiquidGlassPalette(isDark)
  }
  val colorScheme = if (isDark) {
    darkColorScheme(
      primary = palette.monoPrimary,
      onPrimary = palette.onMonoPrimary,
      primaryContainer = palette.monoSoft,
      onPrimaryContainer = palette.textPrimary,
      background = palette.background,
      onBackground = palette.textPrimary,
      surface = palette.surface,
      onSurface = palette.textPrimary,
      surfaceVariant = palette.surfaceSubtle,
      onSurfaceVariant = palette.textSecondary,
      outline = palette.border,
      error = palette.danger,
    )
  } else {
    lightColorScheme(
      primary = palette.monoPrimary,
      onPrimary = palette.onMonoPrimary,
      primaryContainer = palette.monoSoft,
      onPrimaryContainer = palette.textPrimary,
      background = palette.background,
      onBackground = palette.textPrimary,
      surface = palette.surface,
      onSurface = palette.textPrimary,
      surfaceVariant = palette.surfaceSubtle,
      onSurfaceVariant = palette.textSecondary,
      outline = palette.border,
      error = palette.danger,
    )
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !isDark
      controller.isAppearanceLightNavigationBars = !isDark
    }
  }

  CompositionLocalProvider(
    LocalShipMasterPalette provides palette,
    LocalThemeStyle provides themeStyle,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = buildTypography(language == AppLanguage.PERSIAN),
      content = content,
    )
  }
}
