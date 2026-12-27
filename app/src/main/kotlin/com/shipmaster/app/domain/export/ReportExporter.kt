package com.shipmaster.app.domain.export

import com.shipmaster.app.data.db.TimeEntryWithDetails
import com.shipmaster.app.domain.jalali.JalaliCalendar
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportRow(
  val index: Int,
  val jalaliDate: String,
  val weekday: String,
  val startTime: String,
  val endTime: String,
  val durationMinutes: Double,
  val durationFormatted: String,
  val categoryName: String,
  val taskTitle: String,
  val subtodoTitle: String,
  val note: String,
  val status: String,
)

data class ExportSummaryRow(
  val categoryName: String,
  val taskTitle: String,
  val subtodoTitle: String,
  val intervalCount: Int,
  val totalMinutes: Double,
  val totalFormatted: String,
)

object ReportExporter {

  fun buildRows(
    entries: List<TimeEntryWithDetails>,
    isPersian: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): List<ExportRow> {
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US).withZone(zoneId)
    return entries
      .sortedBy { it.entry.startEpochMs }
      .mapIndexed { idx, item ->
        val jalali = JalaliCalendar.toJalali(item.entry.startEpochMs, zoneId)
        val dateRaw = "%04d/%02d/%02d".format(Locale.US, jalali.year, jalali.month, jalali.day)
        val startStr = timeFmt.format(Instant.ofEpochMilli(item.entry.startEpochMs))
        val endStr = timeFmt.format(Instant.ofEpochMilli(item.entry.endEpochMs))
        val durationFormatted = formatHms(item.entry.durationMs)
        val minutes = item.entry.durationMs / 60_000.0
        val statusText = when {
          item.subtodo?.isCompleted == true -> if (isPersian) "انجام‌شده" else "Completed"
          item.subtodo?.isCompleted == false -> if (isPersian) "در حال انجام" else "Open"
          item.task?.isCompleted == true -> if (isPersian) "انجام‌شده" else "Completed"
          item.task?.isCompleted == false -> if (isPersian) "در حال انجام" else "Open"
          else -> "-"
        }
        ExportRow(
          index = idx + 1,
          jalaliDate = if (isPersian) JalaliCalendar.toPersianDigits(dateRaw) else dateRaw,
          weekday = JalaliCalendar.weekdayName(jalali, isPersian),
          startTime = if (isPersian) JalaliCalendar.toPersianDigits(startStr) else startStr,
          endTime = if (isPersian) JalaliCalendar.toPersianDigits(endStr) else endStr,
          durationMinutes = minutes,
          durationFormatted = if (isPersian) JalaliCalendar.toPersianDigits(durationFormatted) else durationFormatted,
          categoryName = item.resolvedCategoryName.ifBlank { "-" },
          taskTitle = item.resolvedTaskTitle.ifBlank { "-" },
          subtodoTitle = item.resolvedSubtodoTitle.ifBlank { "-" },
          note = item.entry.note,
          status = statusText,
        )
      }
  }

  fun buildSummaryRows(
    entries: List<TimeEntryWithDetails>,
    isPersian: Boolean,
  ): List<ExportSummaryRow> {
    data class GroupKey(val cat: String, val task: String, val sub: String)
    return entries
      .groupBy {
        GroupKey(
          cat = it.resolvedCategoryName.ifBlank { "-" },
          task = it.resolvedTaskTitle.ifBlank { "-" },
          sub = it.resolvedSubtodoTitle.ifBlank { "-" },
        )
      }
      .map { (key, list) ->
        val totalMs = list.sumOf { it.entry.durationMs }
        val formatted = formatHms(totalMs)
        ExportSummaryRow(
          categoryName = key.cat,
          taskTitle = key.task,
          subtodoTitle = key.sub,
          intervalCount = list.size,
          totalMinutes = totalMs / 60_000.0,
          totalFormatted = if (isPersian) JalaliCalendar.toPersianDigits(formatted) else formatted,
        )
      }
      .sortedWith(compareByDescending<ExportSummaryRow> { it.totalMinutes }.thenBy { it.categoryName })
  }

  fun writeCsv(
    output: OutputStream,
    entries: List<TimeEntryWithDetails>,
    isPersian: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ) {
    val rows = buildRows(entries, isPersian, zoneId)
    output.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
    val sb = StringBuilder()
    sb.appendCsvRow(intervalHeaders(isPersian))
    for (row in rows) {
      sb.appendCsvRow(
        listOf(
          row.index.toString(),
          row.jalaliDate,
          row.weekday,
          row.startTime,
          row.endTime,
          "%.2f".format(Locale.US, row.durationMinutes),
          row.durationFormatted,
          row.categoryName,
          row.taskTitle,
          row.subtodoTitle,
          row.note,
          row.status,
        ),
      )
    }
    output.write(sb.toString().toByteArray(StandardCharsets.UTF_8))
    output.flush()
  }

  fun writeXlsx(
    output: OutputStream,
    entries: List<TimeEntryWithDetails>,
    isPersian: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ) {
    val rows = buildRows(entries, isPersian, zoneId)
    val summaryRows = buildSummaryRows(entries, isPersian)
    val logSheetName = if (isPersian) "بازه‌های زمانی" else "Time Intervals"
    val summarySheetName = if (isPersian) "خلاصه" else "Summary"

    ZipOutputStream(output).use { zip ->
      zip.putTextEntry("[Content_Types].xml", contentTypesXml())
      zip.putTextEntry("_rels/.rels", rootRelsXml())
      zip.putTextEntry("xl/workbook.xml", workbookXml(logSheetName, summarySheetName))
      zip.putTextEntry("xl/_rels/workbook.xml.rels", workbookRelsXml())
      zip.putTextEntry("xl/styles.xml", stylesXml())
      zip.putTextEntry("xl/worksheets/sheet1.xml", intervalsSheetXml(rows, isPersian))
      zip.putTextEntry("xl/worksheets/sheet2.xml", summarySheetXml(summaryRows, isPersian))
    }
  }

  private fun intervalHeaders(isPersian: Boolean): List<String> = if (isPersian) {
    listOf(
      "ردیف", "تاریخ شمسی", "روز هفته", "شروع", "پایان",
      "مدت (دقیقه)", "مدت (ساعت:دقیقه:ثانیه)", "دسته‌بندی / کار",
      "تودو", "زیرتودو", "توضیحات", "وضعیت",
    )
  } else {
    listOf(
      "#", "Jalali Date", "Weekday", "Start Time", "End Time",
      "Duration (min)", "Duration (HH:MM:SS)", "Category / Work",
      "Task", "Sub-todo", "Note", "Status",
    )
  }

  private fun summaryHeaders(isPersian: Boolean): List<String> = if (isPersian) {
    listOf("دسته‌بندی / کار", "تودو", "زیرتودو", "تعداد بازه", "مجموع (دقیقه)", "مجموع (ساعت:دقیقه:ثانیه)")
  } else {
    listOf("Category / Work", "Task", "Sub-todo", "Intervals", "Total (min)", "Total (HH:MM:SS)")
  }

  private fun intervalsSheetXml(rows: List<ExportRow>, isPersian: Boolean): String {
    val sb = StringBuilder(4096)
    val rtlFlag = if (isPersian) "1" else "0"
    sb.append(
      """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<sheetViews><sheetView workbookViewId="0" rightToLeft="$rtlFlag"/></sheetViews>
<cols>
<col min="1" max="1" width="7" customWidth="1"/>
<col min="2" max="2" width="14" customWidth="1"/>
<col min="3" max="3" width="13" customWidth="1"/>
<col min="4" max="5" width="12" customWidth="1"/>
<col min="6" max="6" width="15" customWidth="1"/>
<col min="7" max="7" width="20" customWidth="1"/>
<col min="8" max="10" width="24" customWidth="1"/>
<col min="11" max="11" width="44" customWidth="1"/>
<col min="12" max="12" width="16" customWidth="1"/>
</cols>
<sheetData>
""",
    )
    sb.appendRow(1) {
      intervalHeaders(isPersian).forEachIndexed { c, t -> appendStringCell(c, 1, t, 1) }
    }
    rows.forEachIndexed { idx, row ->
      val r = idx + 2
      sb.appendRow(r) {
        appendNumberCell(0, r, row.index.toString(), 3)
        appendStringCell(1, r, row.jalaliDate, 0)
        appendStringCell(2, r, row.weekday, 0)
        appendStringCell(3, r, row.startTime, 0)
        appendStringCell(4, r, row.endTime, 0)
        appendNumberCell(5, r, "%.2f".format(Locale.US, row.durationMinutes), 2)
        appendStringCell(6, r, row.durationFormatted, 0)
        appendStringCell(7, r, row.categoryName, 0)
        appendStringCell(8, r, row.taskTitle, 0)
        appendStringCell(9, r, row.subtodoTitle, 0)
        appendStringCell(10, r, row.note, 0)
        appendStringCell(11, r, row.status, 0)
      }
    }
    sb.append("</sheetData></worksheet>")
    return sb.toString()
  }

  private fun summarySheetXml(rows: List<ExportSummaryRow>, isPersian: Boolean): String {
    val sb = StringBuilder(2048)
    val rtlFlag = if (isPersian) "1" else "0"
    sb.append(
      """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<sheetViews><sheetView workbookViewId="0" rightToLeft="$rtlFlag"/></sheetViews>
<cols>
<col min="1" max="3" width="24" customWidth="1"/>
<col min="4" max="4" width="13" customWidth="1"/>
<col min="5" max="5" width="16" customWidth="1"/>
<col min="6" max="6" width="22" customWidth="1"/>
</cols>
<sheetData>
""",
    )
    sb.appendRow(1) {
      summaryHeaders(isPersian).forEachIndexed { c, t -> appendStringCell(c, 1, t, 1) }
    }
    rows.forEachIndexed { idx, row ->
      val r = idx + 2
      sb.appendRow(r) {
        appendStringCell(0, r, row.categoryName, 0)
        appendStringCell(1, r, row.taskTitle, 0)
        appendStringCell(2, r, row.subtodoTitle, 0)
        appendNumberCell(3, r, row.intervalCount.toString(), 3)
        appendNumberCell(4, r, "%.2f".format(Locale.US, row.totalMinutes), 2)
        appendStringCell(5, r, row.totalFormatted, 0)
      }
    }
    sb.append("</sheetData></worksheet>")
    return sb.toString()
  }

  private fun StringBuilder.appendRow(rowIndex: Int, block: StringBuilder.() -> Unit) {
    append("<row r=\"").append(rowIndex).append("\">")
    block()
    append("</row>\n")
  }

  private fun StringBuilder.appendStringCell(col: Int, row: Int, value: String, style: Int) {
    append("<c r=\"").append(colLetter(col)).append(row).append("\" s=\"").append(style)
      .append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
    appendXmlEscaped(value)
    append("</t></is></c>")
  }

  private fun StringBuilder.appendNumberCell(col: Int, row: Int, value: String, style: Int) {
    append("<c r=\"").append(colLetter(col)).append(row).append("\" s=\"").append(style)
      .append("\"><v>").append(value).append("</v></c>")
  }

  private fun colLetter(index: Int): String {
    val sb = StringBuilder()
    var n = index
    while (n >= 0) {
      sb.append(('A' + (n % 26)))
      n = (n / 26) - 1
    }
    return sb.reverse().toString()
  }

  private fun StringBuilder.appendXmlEscaped(text: String) {
    for (ch in text) {
      when {
        ch == '&' -> append("&amp;")
        ch == '<' -> append("&lt;")
        ch == '>' -> append("&gt;")
        ch == '"' -> append("&quot;")
        ch == '\'' -> append("&apos;")
        ch == '\n' || ch == '\r' || ch == '\t' || ch.code >= 0x20 -> append(ch)
      }
    }
  }

  private fun StringBuilder.appendCsvRow(fields: List<String>) {
    fields.forEachIndexed { idx, field ->
      if (idx > 0) append(',')
      val needsQuotes = field.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
      if (needsQuotes) {
        append('"')
        for (ch in field) {
          if (ch == '"') append("\"\"") else append(ch)
        }
        append('"')
      } else {
        append(field)
      }
    }
    append("\r\n")
  }

  private fun formatHms(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%02d:%02d:%02d".format(Locale.US, totalSec / 3600L, (totalSec % 3600L) / 60L, totalSec % 60L)
  }

  private fun ZipOutputStream.putTextEntry(name: String, content: String) {
    putNextEntry(ZipEntry(name))
    write(content.toByteArray(StandardCharsets.UTF_8))
    closeEntry()
  }

  private fun contentTypesXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

  private fun rootRelsXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

  private fun workbookXml(s1: String, s2: String): String {
    val e1 = StringBuilder().apply { appendXmlEscaped(s1) }.toString()
    val e2 = StringBuilder().apply { appendXmlEscaped(s2) }.toString()
    return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="$e1" sheetId="1" r:id="rId1"/>
    <sheet name="$e2" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""
  }

  private fun workbookRelsXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

  private fun stylesXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="2"><numFmt numFmtId="164" formatCode="0.00"/><numFmt numFmtId="165" formatCode="0"/></numFmts>
  <fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>
  <fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FFECECF0"/></patternFill></fill></fills>
  <borders count="2"><border><left/><right/><top/><bottom/><diagonal/></border><border><left/><right/><top/><bottom style="thin"><color rgb="FFC5C5CC"/></bottom><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0" applyAlignment="1"><alignment vertical="top" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1" applyAlignment="1"><alignment vertical="top"/></xf>
    <xf numFmtId="165" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1" applyAlignment="1"><alignment vertical="top"/></xf>
  </cellXfs>
</styleSheet>"""
}
