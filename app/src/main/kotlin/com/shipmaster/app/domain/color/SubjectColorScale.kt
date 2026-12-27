package com.shipmaster.app.domain.color

import kotlin.math.abs
import kotlin.math.roundToInt

data class SubjectColorSwatch(
  val argb: Long,
  val nameFa: String,
  val nameEn: String,
)

/**
 * Shared harmonious color palette for ShipMaster Categories (Jobs) and Habits.
 * App chrome remains strictly monochrome black & white; only subject-related
 * elements carry their assigned color.
 */
object SubjectColorPalette {
  val swatches: List<SubjectColorSwatch> = listOf(
    // Reds & Corals
    SubjectColorSwatch(0xFFEF4444L, "قرمز", "Crimson"),
    SubjectColorSwatch(0xFFDC2626L, "یاقوتی", "Ruby"),
    SubjectColorSwatch(0xFFF43F5EL, "رز", "Rose"),
    SubjectColorSwatch(0xFFFF6B6BL, "مرجانی", "Coral"),
    SubjectColorSwatch(0xFFE11D64L, "توت", "Berry"),

    // Oranges & Ambers
    SubjectColorSwatch(0xFFF97316L, "نارنجی", "Tangerine"),
    SubjectColorSwatch(0xFFEA580CL, "مسی", "Burnt Orange"),
    SubjectColorSwatch(0xFFFB923CL, "هلویی", "Peach"),
    SubjectColorSwatch(0xFFF59E0BL, "کهربایی", "Amber"),
    SubjectColorSwatch(0xFFD97706L, "عسلی", "Honey"),

    // Yellows & Limes
    SubjectColorSwatch(0xFFEAB308L, "زرد", "Sunbeam"),
    SubjectColorSwatch(0xFFC4A000L, "طلایی", "Gold"),
    SubjectColorSwatch(0xFF84CC16L, "لیمو", "Lime"),
    SubjectColorSwatch(0xFF65A30DL, "زیتونی روشن", "Chartreuse"),
    SubjectColorSwatch(0xFF4D7C0FL, "خزه", "Moss"),

    // Greens & Teals
    SubjectColorSwatch(0xFF22C55EL, "سبز", "Green"),
    SubjectColorSwatch(0xFF16A34AL, "زمردی", "Emerald"),
    SubjectColorSwatch(0xFF10B981L, "نعنایی", "Mint"),
    SubjectColorSwatch(0xFF059669L, "یشمی", "Jade"),
    SubjectColorSwatch(0xFF14B8A6L, "فیروزه‌ای", "Teal"),

    // Cyans & Blues
    SubjectColorSwatch(0xFF06B6D4L, "آبی فیروزه‌ای", "Cyan"),
    SubjectColorSwatch(0xFF0EA5E9L, "آسمانی", "Sky"),
    SubjectColorSwatch(0xFF3B82F6L, "آبی", "Blue"),
    SubjectColorSwatch(0xFF2563EBL, "کبالت", "Cobalt"),
    SubjectColorSwatch(0xFF6366F1L, "نیلی", "Indigo"),

    // Purples, Pinks & Neutrals
    SubjectColorSwatch(0xFF8B5CF6L, "بنفش", "Violet"),
    SubjectColorSwatch(0xFFA855F7L, "ارغوانی", "Purple"),
    SubjectColorSwatch(0xFFD946EFL, "سرخابی", "Fuchsia"),
    SubjectColorSwatch(0xFFEC4899L, "صورتی", "Pink"),
    SubjectColorSwatch(0xFF64748BL, "سنگی", "Slate"),
  )

  val defaultCategoryColorArgb: Long = 0xFF2563EBL // Cobalt Blue
  val defaultHabitColorArgb: Long = 0xFF16A34AL    // Emerald Green
  val defaultStandaloneColorArgb: Long = 0xFF64748BL // Neutral Slate
  val distractionColorArgb: Long = 0xFFEF4444L     // Soft Crimson
}

object SubjectColorScale {

  fun adaptArgb(rawArgb: Long, isDark: Boolean): Int {
    val c = ensureOpaque(rawArgb)
    val r = ((c shr 16) and 0xFF) / 255f
    val g = ((c shr 8) and 0xFF) / 255f
    val b = (c and 0xFF) / 255f
    val hsl = FloatArray(3)
    rgbToHsl(r, g, b, hsl)
    val targetL = if (isDark) {
      hsl[2].coerceIn(0.50f, 0.72f)
    } else {
      hsl[2].coerceIn(0.32f, 0.52f)
    }
    val targetS = if (hsl[1] < 0.08f) hsl[1] else hsl[1].coerceIn(0.42f, 0.96f)
    return hslToArgb(hsl[0], targetS, targetL)
  }

  fun shadeArgbForRatio(
    colorArgb: Long,
    ratio: Float,
    emptyTrackArgb: Int,
    isDark: Boolean,
  ): Int {
    if (ratio <= 0f) return emptyTrackArgb
    val fullArgb = adaptArgb(colorArgb, isDark)
    val clamped = ratio.coerceIn(0f, 1f)
    val blendWeight = (0.18f + 0.82f * clamped).coerceIn(0f, 1f)
    val blended = blendArgb(emptyTrackArgb, fullArgb, blendWeight)
    return if (ratio > 1.15f) {
      val boost = ((ratio - 1.15f) * 0.25f).coerceAtMost(0.14f)
      if (isDark) blendArgb(blended, 0xFFFFFFFF.toInt(), boost * 0.45f)
      else blendArgb(blended, 0xFF000000.toInt(), boost * 0.55f)
    } else {
      blended
    }
  }

  fun softContainerArgb(colorArgb: Long, isDark: Boolean): Int {
    val adapted = adaptArgb(colorArgb, isDark)
    val alpha = if (isDark) 0x33 else 0x1C
    return (alpha shl 24) or (adapted and 0x00FFFFFF)
  }

  fun contrastInkArgb(bgArgb: Int): Int {
    val r = ((bgArgb shr 16) and 0xFF) / 255.0
    val g = ((bgArgb shr 8) and 0xFF) / 255.0
    val b = (bgArgb and 0xFF) / 255.0
    val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
    return if (lum > 0.56) 0xFF0A0A0C.toInt() else 0xFFFFFFFF.toInt()
  }

  fun blendArgb(fromArgb: Int, toArgb: Int, t: Float): Int {
    val clamped = t.coerceIn(0f, 1f)
    val inv = 1f - clamped
    val a = (((fromArgb ushr 24) and 0xFF) * inv + ((toArgb ushr 24) and 0xFF) * clamped).roundToInt().coerceIn(0, 255)
    val r = (((fromArgb shr 16) and 0xFF) * inv + ((toArgb shr 16) and 0xFF) * clamped).roundToInt().coerceIn(0, 255)
    val g = (((fromArgb shr 8) and 0xFF) * inv + ((toArgb shr 8) and 0xFF) * clamped).roundToInt().coerceIn(0, 255)
    val b = ((fromArgb and 0xFF) * inv + (toArgb and 0xFF) * clamped).roundToInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
  }

  fun ensureOpaque(argb: Long): Int = argb.toInt() or 0xFF000000.toInt()

  fun toHexString(argb: Long): String = String.format("#%06X", argb.toInt() and 0x00FFFFFF)

  fun hslToArgb(hue: Float, saturation: Float, lightness: Float): Int {
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    val c = (1f - abs(2f * l - 1f)) * s
    val hPrime = ((hue % 360f) + 360f) % 360f / 60f
    val x = c * (1f - abs(hPrime % 2f - 1f))
    val m = l - c / 2f
    val (r1, g1, b1) = when (hPrime.toInt()) {
      0 -> Triple(c, x, 0f)
      1 -> Triple(x, c, 0f)
      2 -> Triple(0f, c, x)
      3 -> Triple(0f, x, c)
      4 -> Triple(x, 0f, c)
      else -> Triple(c, 0f, x)
    }
    val r = ((r1 + m).coerceIn(0f, 1f) * 255f).roundToInt()
    val g = ((g1 + m).coerceIn(0f, 1f) * 255f).roundToInt()
    val b = ((b1 + m).coerceIn(0f, 1f) * 255f).roundToInt()
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
  }

  fun rgbToHsl(r: Float, g: Float, b: Float, out: FloatArray) {
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val l = (max + min) / 2f
    val s = if (delta == 0f) 0f else delta / (1f - abs(2f * l - 1f))
    val h = when {
      delta == 0f -> 0f
      max == r -> 60f * (((g - b) / delta) % 6f)
      max == g -> 60f * (((b - r) / delta) + 2f)
      else -> 60f * (((r - g) / delta) + 4f)
    }
    out[0] = (h + 360f) % 360f
    out[1] = s.coerceIn(0f, 1f)
    out[2] = l.coerceIn(0f, 1f)
  }

  fun argbToHsl(argb: Long, out: FloatArray) {
    val c = ensureOpaque(argb)
    rgbToHsl(
      ((c shr 16) and 0xFF) / 255f,
      ((c shr 8) and 0xFF) / 255f,
      (c and 0xFF) / 255f,
      out,
    )
  }
}
