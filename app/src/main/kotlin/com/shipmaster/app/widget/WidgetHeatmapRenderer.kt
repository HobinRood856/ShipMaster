package com.shipmaster.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.shipmaster.app.R
import com.shipmaster.app.domain.color.SubjectColorScale
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.jalali.JalaliDate
import kotlin.math.max
import kotlin.math.min

data class WidgetBarPoint(
  val label: String,
  val value: Float,
  val colorArgb: Long? = null,
  val isHighlighted: Boolean = false,
)

data class WidgetMatrixRowData(
  val title: String,
  val colorArgb: Long,
  val ratios: List<Float>,
  val labels: List<String>,
)

/**
 * Shared memory-capped Canvas renderer with dynamically scaled LARGE readable fonts
 * so widgets stay crisp and legible at every grid span!
 */
object WidgetHeatmapRenderer {

  fun renderCapsuleBars(
    context: Context,
    bars: List<WidgetBarPoint>,
    palette: WidgetConcretePalette,
    isPersian: Boolean,
    widthDp: Int,
    heightDp: Int,
    emptyText: String,
  ): Bitmap {
    val bmp = WidgetBitmapUtils.createCappedChartBitmap(context, widthDp, heightDp)
    val canvas = Canvas(bmp)
    val w = bmp.width.toFloat()
    val h = bmp.height.toFloat()
    val s = w / widthDp.coerceAtLeast(1).toFloat()

    val medFont = ResourcesCompat.getFont(context, R.font.vazirmatn_medium) ?: Typeface.DEFAULT
    val boldFont = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD

    if (bars.isEmpty()) {
      val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.textMuted.toArgb()
        typeface = medFont
        textSize = (13f * s).coerceIn(11f * s, 18f * s)
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText(emptyText, w / 2f, h * 0.55f, p)
      return bmp
    }

    val lblSize = (min(12.5f, heightDp * 0.11f) * s).coerceAtLeast(10.5f * s)
    val lblSpace = lblSize + 7f * s
    val chartTop = 6f * s
    val chartBottom = h - lblSpace
    val chartH = max(24f, chartBottom - chartTop)
    val peak = max(1f, bars.maxOf { it.value })
    val step = w / bars.size.toFloat()
    val maxBarW = if (bars.size <= 7) 26f * s else 12f * s
    val barW = min(step * 0.62f, maxBarW)
    val r = barW / 2f

    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cellEmpty.toArgb() }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = medFont
      textSize = lblSize
      textAlign = Paint.Align.CENTER
    }

    bars.forEachIndexed { idx, bar ->
      val visualIdx = if (isPersian) (bars.size - 1 - idx) else idx
      val cx = (visualIdx + 0.5f) * step
      val left = cx - barW / 2f
      val right = cx + barW / 2f
      canvas.drawRoundRect(RectF(left, chartTop, right, chartBottom), r, r, trackPaint)
      if (bar.value > 0f) {
        val ratio = (bar.value / peak).coerceIn(0.10f, 1f)
        val fillH = max(barW, ratio * chartH)
        val top = max(chartTop, chartBottom - fillH)
        fillPaint.color = if (bar.colorArgb != null) {
          SubjectColorScale.shadeArgbForRatio(bar.colorArgb, ratio, palette.cellEmpty.toArgb(), palette.isDark)
        } else {
          SubjectColorScale.blendArgb(palette.cellEmpty.toArgb(), palette.monoPrimary.toArgb(), if (bar.isHighlighted) 1f else 0.35f + 0.65f * ratio)
        }
        canvas.drawRoundRect(RectF(left, top, right, chartBottom), r, r, fillPaint)
      }
      if (bar.label.isNotEmpty()) {
        lblPaint.color = if (bar.isHighlighted) palette.textPrimary.toArgb() else palette.textMuted.toArgb()
        lblPaint.typeface = if (bar.isHighlighted) boldFont else medFont
        canvas.drawText(bar.label, cx, h - 3f * s, lblPaint)
      }
    }
    return bmp
  }

  fun renderWeeklyMatrix(
    context: Context,
    rows: List<WidgetMatrixRowData>,
    weekDays: LongRange,
    todayEpochDay: Long,
    palette: WidgetConcretePalette,
    isPersian: Boolean,
    widthDp: Int,
    heightDp: Int,
    emptyText: String,
  ): Bitmap {
    val bmp = WidgetBitmapUtils.createCappedChartBitmap(context, widthDp, heightDp)
    val canvas = Canvas(bmp)
    val w = bmp.width.toFloat()
    val h = bmp.height.toFloat()
    val s = w / widthDp.coerceAtLeast(1).toFloat()

    val medFont = ResourcesCompat.getFont(context, R.font.vazirmatn_medium) ?: Typeface.DEFAULT
    val boldFont = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD
    val emptyArgb = palette.cellEmpty.toArgb()

    if (rows.isEmpty()) {
      val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.textMuted.toArgb()
        typeface = medFont
        textSize = 13f * s
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText(emptyText, w / 2f, h * 0.55f, p)
      return bmp
    }

    val days = weekDays.toList()
    val wkLabels = JalaliCalendar.weekdayShortLabels(isPersian)
    val maxRows = when {
      heightDp >= 200 -> min(rows.size, 7)
      heightDp >= 145 -> min(rows.size, 5)
      else -> min(rows.size, 4)
    }

    val headerH = (min(22f, heightDp * 0.14f) * s).coerceAtLeast(16f * s)
    val nameColW = min(w * 0.36f, 128f * s)
    val gridW = w - nameColW - 6f * s
    val colStep = gridW / 7f
    val rowStep = (h - headerH) / maxRows.toFloat()
    val cellSize = min(colStep * 0.84f, rowStep * 0.80f)
    val radius = cellSize * 0.28f

    val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = medFont
      textSize = min(13f * s, colStep * 0.44f).coerceAtLeast(10.5f * s)
      textAlign = Paint.Align.CENTER
    }
    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.textPrimary.toArgb()
      typeface = medFont
      textSize = min(14f * s, rowStep * 0.48f).coerceAtLeast(11f * s)
      textAlign = if (isPersian) Paint.Align.RIGHT else Paint.Align.LEFT
    }
    val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.6f * s
    }

    val gridLeft = if (isPersian) 0f else nameColW + 6f * s
    for (i in 0 until 7) {
      val visualCol = if (isPersian) (6 - i) else i
      val cx = gridLeft + (visualCol + 0.5f) * colStep
      val isToday = days[i] == todayEpochDay
      lblPaint.color = if (isToday) palette.textPrimary.toArgb() else palette.textMuted.toArgb()
      lblPaint.typeface = if (isToday) boldFont else medFont
      canvas.drawText(wkLabels.getOrElse(i) { "" }, cx, headerH - 4f * s, lblPaint)
    }

    for (rIdx in 0 until maxRows) {
      val row = rows[rIdx]
      val cy = headerH + (rIdx + 0.5f) * rowStep
      val dotR = min(5.5f * s, cellSize * 0.25f)
      val base = SubjectColorScale.adaptArgb(row.colorArgb, palette.isDark)
      dotPaint.color = base
      val fm = namePaint.fontMetrics
      val baseY = cy - (fm.ascent + fm.descent) / 2f
      val shortName = if (row.title.length > 13) row.title.take(12) + "…" else row.title
      if (isPersian) {
        val dx = w - dotR - 2f * s
        canvas.drawCircle(dx, cy, dotR, dotPaint)
        canvas.drawText(shortName, dx - dotR - 6f * s, baseY, namePaint)
      } else {
        val dx = dotR + 2f * s
        canvas.drawCircle(dx, cy, dotR, dotPaint)
        canvas.drawText(shortName, dx + dotR + 6f * s, baseY, namePaint)
      }
      for (i in 0 until 7) {
        val visualCol = if (isPersian) (6 - i) else i
        val cx = gridLeft + (visualCol + 0.5f) * colStep
        val rect = RectF(cx - cellSize / 2f, cy - cellSize / 2f, cx + cellSize / 2f, cy + cellSize / 2f)
        val ratio = row.ratios.getOrElse(i) { 0f }
        cellPaint.color = SubjectColorScale.shadeArgbForRatio(row.colorArgb, ratio, emptyArgb, palette.isDark)
        canvas.drawRoundRect(rect, radius, radius, cellPaint)
        if (days[i] == todayEpochDay) {
          ringPaint.color = if (ratio > 0f) base else palette.textMuted.toArgb()
          canvas.drawRoundRect(rect, radius, radius, ringPaint)
        }
      }
    }
    return bmp
  }

  fun renderMonthlyCalendar(
    context: Context,
    year: Int,
    month: Int,
    ratiosByDay: Map<Long, Float>,
    colorArgb: Long?,
    todayEpochDay: Long,
    palette: WidgetConcretePalette,
    isPersian: Boolean,
    widthDp: Int,
    heightDp: Int,
  ): Bitmap {
    val bmp = WidgetBitmapUtils.createCappedChartBitmap(context, widthDp, heightDp)
    val canvas = Canvas(bmp)
    val w = bmp.width.toFloat()
    val h = bmp.height.toFloat()
    val s = w / widthDp.coerceAtLeast(1).toFloat()

    val medFont = ResourcesCompat.getFont(context, R.font.vazirmatn_medium) ?: Typeface.DEFAULT
    val boldFont = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD
    val emptyArgb = palette.cellEmpty.toArgb()

    val dayCount = JalaliCalendar.daysInMonth(year, month)
    val firstDate = JalaliDate(year, month, 1)
    val firstEpoch = firstDate.toEpochDay()
    val leading = JalaliCalendar.dayOfWeekIndex(firstDate)
    val rows = (leading + dayCount + 6) / 7

    val showHeaders = heightDp >= 100
    val headerH = if (showHeaders) (min(22f, heightDp * 0.12f) * s).coerceAtLeast(16f * s) else 0f
    val colStep = w / 7f
    val rowStep = (h - headerH) / rows.toFloat()
    val gap = min(colStep, rowStep) * 0.13f
    val cellSize = min(colStep - gap, rowStep - gap)
    val corner = cellSize * 0.28f

    if (showHeaders) {
      val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = medFont
        color = palette.textMuted.toArgb()
        textSize = min(13f * s, cellSize * 0.44f).coerceAtLeast(10.5f * s)
        textAlign = Paint.Align.CENTER
      }
      val wk = JalaliCalendar.weekdayShortLabels(isPersian)
      for (col in 0 until 7) {
        val visualCol = if (isPersian) (6 - col) else col
        canvas.drawText(wk[col], (visualCol + 0.5f) * colStep, headerH - 4f * s, lblPaint)
      }
    }

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = medFont
      textSize = min(14f * s, cellSize * 0.46f).coerceAtLeast(10f * s)
      textAlign = Paint.Align.CENTER
    }
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.6f * s
    }

    for (dayOfMonth in 1..dayCount) {
      val slot = leading + (dayOfMonth - 1)
      val row = slot / 7
      val col = slot % 7
      val visualCol = if (isPersian) (6 - col) else col
      val cx = (visualCol + 0.5f) * colStep
      val cy = headerH + (row + 0.5f) * rowStep
      val rect = RectF(cx - cellSize / 2f, cy - cellSize / 2f, cx + cellSize / 2f, cy + cellSize / 2f)
      val epoch = firstEpoch + (dayOfMonth - 1)
      val ratio = ratiosByDay[epoch] ?: 0f
      val cellArgb = if (colorArgb != null) {
        SubjectColorScale.shadeArgbForRatio(colorArgb, ratio, emptyArgb, palette.isDark)
      } else {
        if (ratio <= 0f) emptyArgb
        else SubjectColorScale.blendArgb(emptyArgb, palette.monoPrimary.toArgb(), 0.20f + 0.80f * ratio.coerceIn(0f, 1f))
      }
      fillPaint.color = cellArgb
      canvas.drawRoundRect(rect, corner, corner, fillPaint)
      if (epoch == todayEpochDay) {
        ringPaint.color = palette.monoPrimary.toArgb()
        canvas.drawRoundRect(rect, corner, corner, ringPaint)
      }
      if (cellSize >= 15f * s) {
        numPaint.color = if (ratio > 0.45f) SubjectColorScale.contrastInkArgb(cellArgb) else palette.textSecondary.toArgb()
        numPaint.typeface = if (epoch == todayEpochDay) boldFont else medFont
        val fm = numPaint.fontMetrics
        val txt = if (isPersian) JalaliCalendar.toPersianDigits(dayOfMonth) else dayOfMonth.toString()
        canvas.drawText(txt, cx, cy - (fm.ascent + fm.descent) / 2f, numPaint)
      }
    }
    return bmp
  }

  fun renderYearlyContribution(
    context: Context,
    ratiosByDay: Map<Long, Float>,
    colorArgb: Long?,
    todayEpochDay: Long,
    palette: WidgetConcretePalette,
    isPersian: Boolean,
    widthDp: Int,
    heightDp: Int,
  ): Bitmap {
    val bmp = WidgetBitmapUtils.createCappedChartBitmap(context, widthDp, heightDp)
    val canvas = Canvas(bmp)
    val w = bmp.width.toFloat()
    val h = bmp.height.toFloat()
    val rows = 7
    val gapRatio = 0.22f
    val rowUnit = h / (rows + (rows - 1) * gapRatio)
    val cellSize = rowUnit
    val gap = rowUnit * gapRatio
    val step = cellSize + gap
    val maxCols = max(7, min(53, ((w + gap) / step).toInt()))
    val actualW = maxCols * cellSize + (maxCols - 1) * gap
    val startX = (w - actualW) / 2f

    val endDate = JalaliCalendar.fromEpochDay(todayEpochDay)
    val firstGridDay = JalaliCalendar.endOfWeek(endDate).toEpochDay() - (maxCols * 7L - 1L)
    val emptyArgb = palette.cellEmpty.toArgb()
    val corner = cellSize * 0.26f
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = max(1.4f, cellSize * 0.13f)
    }

    for (col in 0 until maxCols) {
      val visualCol = if (isPersian) (maxCols - 1 - col) else col
      val x = startX + visualCol * step
      for (row in 0 until 7) {
        val y = row * step
        val epoch = firstGridDay + col * 7L + row
        val rect = RectF(x, y, x + cellSize, y + cellSize)
        if (epoch > todayEpochDay) {
          fillPaint.color = SubjectColorScale.blendArgb(palette.background.toArgb(), emptyArgb, 0.35f)
          canvas.drawRoundRect(rect, corner, corner, fillPaint)
        } else {
          val ratio = ratiosByDay[epoch] ?: 0f
          fillPaint.color = if (colorArgb != null) {
            SubjectColorScale.shadeArgbForRatio(colorArgb, ratio, emptyArgb, palette.isDark)
          } else {
            if (ratio <= 0f) emptyArgb
            else SubjectColorScale.blendArgb(emptyArgb, palette.monoPrimary.toArgb(), 0.18f + 0.82f * ratio.coerceIn(0f, 1f))
          }
          canvas.drawRoundRect(rect, corner, corner, fillPaint)
          if (epoch == todayEpochDay) {
            ringPaint.color = palette.monoPrimary.toArgb()
            canvas.drawRoundRect(rect, corner, corner, ringPaint)
          }
        }
      }
    }
    return bmp
  }

  fun renderFocusRing(
    context: Context,
    colorArgb: Long,
    ratio: Float,
    centerLabel: String,
    palette: WidgetConcretePalette,
    sizeDp: Int = 80,
  ): Bitmap {
    val bmp = WidgetBitmapUtils.createCappedChartBitmap(context, sizeDp, sizeDp)
    val canvas = Canvas(bmp)
    val side = min(bmp.width, bmp.height).toFloat()
    val stroke = side * 0.13f
    val pad = stroke / 2f + 2f
    val oval = RectF(pad, pad, side - pad, side - pad)
    val emptyArgb = palette.cellEmpty.toArgb()
    val shadedArgb = SubjectColorScale.shadeArgbForRatio(colorArgb, ratio, emptyArgb, palette.isDark)

    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = emptyArgb
      style = Paint.Style.STROKE
      strokeWidth = stroke
      strokeCap = Paint.Cap.ROUND
    }
    canvas.drawArc(oval, 0f, 360f, false, trackPaint)
    if (ratio > 0f) {
      val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = shadedArgb
        style = Paint.Style.STROKE
        strokeWidth = stroke
        strokeCap = Paint.Cap.ROUND
      }
      canvas.drawArc(oval, -90f, ratio.coerceIn(0.03f, 1f) * 360f, false, arcPaint)
    }
    val boldFont = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD
    val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.textPrimary.toArgb()
      typeface = boldFont
      textSize = side * 0.25f
      textAlign = Paint.Align.CENTER
    }
    val fm = txtPaint.fontMetrics
    canvas.drawText(centerLabel, side / 2f, side / 2f - (fm.ascent + fm.descent) / 2f, txtPaint)
    return bmp
  }
}
