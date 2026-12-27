package com.shipmaster.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.view.WindowManager
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object WidgetBitmapUtils {

  fun calculateWidgetMemoryCapBytes(context: Context): Long {
    val (w, h) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = context.getSystemService(WindowManager::class.java)?.currentWindowMetrics?.bounds
      if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
        bounds.width().toLong() to bounds.height().toLong()
      } else {
        val dm = context.resources.displayMetrics
        dm.widthPixels.toLong() to dm.heightPixels.toLong()
      }
    } else {
      val dm = context.resources.displayMetrics
      dm.widthPixels.toLong() to dm.heightPixels.toLong()
    }
    return 6L * max(1L, w) * max(1L, h)
  }

  fun createCappedChartBitmap(
    context: Context,
    widthDp: Int,
    heightDp: Int,
    distinctImageCount: Int = 1,
  ): Bitmap {
    val density = context.resources.displayMetrics.density.coerceIn(1f, 3.5f)
    var targetW = max(1, (widthDp * density).toInt())
    var targetH = max(1, (heightDp * density).toInt())
    val perImageCap = calculateWidgetMemoryCapBytes(context) / max(1, distinctImageCount)
    val bytesNeeded = targetW.toLong() * targetH.toLong() * 4L
    if (bytesNeeded > perImageCap) {
      val ratio = sqrt(perImageCap.toDouble() / bytesNeeded.toDouble()).toFloat().coerceIn(0.25f, 1f)
      targetW = max(1, (targetW * ratio).toInt())
      targetH = max(1, (targetH * ratio).toInt())
    }
    return Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
  }

  fun decodeRoundedLogo(
    context: Context,
    path: String?,
    sizeDp: Int = 44,
    cornerRadiusDp: Int = 14,
  ): Bitmap? {
    if (path.isNullOrBlank()) return null
    val file = File(path)
    if (!file.exists()) return null
    return runCatching {
      val density = context.resources.displayMetrics.density.coerceIn(1f, 3.5f)
      val targetPx = max(1, (sizeDp * density).toInt())
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(file.absolutePath, bounds)
      var sample = 1
      while ((bounds.outWidth / (sample * 2) >= targetPx && bounds.outHeight / (sample * 2) >= targetPx) ||
        bounds.outWidth / sample > targetPx * 2 || bounds.outHeight / sample > targetPx * 2
      ) {
        sample *= 2
      }
      val raw = BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.RGB_565 },
      ) ?: return@runCatching null
      val out = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(out)
      val side = min(raw.width, raw.height)
      val scaled = Bitmap.createScaledBitmap(
        Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side),
        targetPx,
        targetPx,
        true,
      )
      val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
      }
      val r = cornerRadiusDp * density
      canvas.drawRoundRect(RectF(0f, 0f, targetPx.toFloat(), targetPx.toFloat()), r, r, paint)
      raw.recycle()
      scaled.recycle()
      out
    }.getOrNull()
  }
}
