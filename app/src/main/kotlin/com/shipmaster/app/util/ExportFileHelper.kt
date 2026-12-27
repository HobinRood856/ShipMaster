package com.shipmaster.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.shipmaster.app.data.db.TimeEntryWithDetails
import com.shipmaster.app.domain.export.ReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class ExportFormat(val extension: String, val mimeType: String) {
  CSV("csv", "text/csv"),
  XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
}

object ExportFileHelper {

  suspend fun createAndShare(
    context: Context,
    entries: List<TimeEntryWithDetails>,
    format: ExportFormat,
    baseFileName: String,
    isPersian: Boolean,
  ): Boolean = withContext(Dispatchers.IO) {
    runCatching {
      val dir = File(context.cacheDir, "exports").apply { mkdirs() }
      dir.listFiles()?.forEach { if (System.currentTimeMillis() - it.lastModified() > 86_400_000L) it.delete() }
      val safeName = baseFileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
      val outFile = File(dir, "$safeName.${format.extension}")
      FileOutputStream(outFile).use { fos ->
        when (format) {
          ExportFormat.CSV -> ReportExporter.writeCsv(fos, entries, isPersian)
          ExportFormat.XLSX -> ReportExporter.writeXlsx(fos, entries, isPersian)
        }
      }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
      val share = Intent(Intent.ACTION_SEND).apply {
        type = format.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      val chooser = Intent.createChooser(share, if (isPersian) "اشتراک‌گذاری گزارش" else "Share Report").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }
}
