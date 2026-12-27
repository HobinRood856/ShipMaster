package com.shipmaster.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

object LogoStorage {

  suspend fun copyLogoFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
      val dir = File(context.filesDir, "logos").apply { mkdirs() }
      val tempBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(tempBytes, 0, tempBytes.size, bounds)
      var sample = 1
      val maxDim = max(bounds.outWidth, bounds.outHeight)
      while (maxDim / (sample * 2) >= 512) sample *= 2
      val decoded = BitmapFactory.decodeByteArray(
        tempBytes,
        0,
        tempBytes.size,
        BitmapFactory.Options().apply { inSampleSize = sample },
      ) ?: return@withContext null
      val outFile = File(dir, "logo_${UUID.randomUUID()}.png")
      FileOutputStream(outFile).use { fos ->
        decoded.compress(Bitmap.CompressFormat.PNG, 92, fos)
      }
      decoded.recycle()
      outFile.absolutePath
    }.getOrNull()
  }

  fun deleteIfLocal(path: String?) {
    if (path.isNullOrBlank()) return
    try {
      File(path).takeIf { it.exists() }?.delete()
    } catch (_: Throwable) {
      // Ignore file delete errors
    }
  }
}
