package com.shipmaster.app.domain.jalali

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class JalaliDate(
  val year: Int,
  val month: Int, // 1..12
  val day: Int,   // 1..31
) : Comparable<JalaliDate> {
  override fun compareTo(other: JalaliDate): Int =
    compareValuesBy(this, other, JalaliDate::year, JalaliDate::month, JalaliDate::day)

  fun toEpochDay(): Long = JalaliCalendar.toGregorian(this).toEpochDay()
}

/**
 * Pure, exact Solar Hijri (Jalali) <-> Gregorian calendar converter.
 * Week always starts on Saturday (index 0) and ends on Friday (index 6).
 */
object JalaliCalendar {

  private val persianMonths = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
  )

  private val persianMonthsShort = listOf(
    "فرو", "ارد", "خرد", "تیر", "مرد", "شهر",
    "مهر", "آبا", "آذر", "دی", "بهم", "اسف",
  )

  private val englishMonths = listOf(
    "Farvardin", "Ordibehesht", "Khordad", "Tir", "Mordad", "Shahrivar",
    "Mehr", "Aban", "Azar", "Dey", "Bahman", "Esfand",
  )

  private val englishMonthsShort = listOf(
    "Far", "Ord", "Kho", "Tir", "Mor", "Sha",
    "Meh", "Aba", "Aza", "Dey", "Bah", "Esf",
  )

  private val persianWeekdays = listOf(
    "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه",
  )

  private val englishWeekdaysShort = listOf(
    "Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri",
  )

  private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

  fun today(zoneId: ZoneId = ZoneId.systemDefault()): JalaliDate =
    toJalali(LocalDate.now(zoneId))

  fun todayEpochDay(zoneId: ZoneId = ZoneId.systemDefault()): Long =
    LocalDate.now(zoneId).toEpochDay()

  fun currentMinuteOfDay(zoneId: ZoneId = ZoneId.systemDefault()): Int {
    val zdt = Instant.now().atZone(zoneId)
    return zdt.hour * 60 + zdt.minute
  }

  fun fromEpochDay(epochDay: Long): JalaliDate =
    toJalali(LocalDate.ofEpochDay(epochDay))

  fun toEpochDay(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long =
    Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate().toEpochDay()

  fun minuteOfDayFromEpochMs(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Int {
    val zdt = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
    return zdt.hour * 60 + zdt.minute
  }

  fun toJalali(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): JalaliDate =
    toJalali(Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate())

  fun toJalali(date: LocalDate): JalaliDate {
    val gy = date.year
    val gm = date.monthValue
    val gd = date.dayOfMonth
    val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)

    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
      ((gy2 + 399) / 400) + gd + gDaysInMonth[gm - 1]
    var jy = -1595 + 33 * (days / 12053)
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
      jy += (days - 1) / 365
      days = (days - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (days < 186) {
      jm = 1 + (days / 31)
      jd = 1 + (days % 31)
    } else {
      jm = 7 + ((days - 186) / 30)
      jd = 1 + ((days - 186) % 30)
    }
    return JalaliDate(jy, jm, jd)
  }

  fun toGregorian(jalali: JalaliDate): LocalDate {
    var jy = jalali.year + 1595
    var days = -355668 + (365 * jy) + ((jy / 33) * 8) + (((jy % 33) + 3) / 4) + jalali.day +
      if (jalali.month < 7) (jalali.month - 1) * 31 else ((jalali.month - 7) * 30) + 186
    var gy = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
      gy += 100 * (--days / 36524)
      days %= 36524
      if (days >= 365) days++
    }
    gy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
      gy += (days - 1) / 365
      days = (days - 1) % 365
    }
    var gd = days + 1
    val isGregorianLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
    val salA = intArrayOf(0, 31, if (isGregorianLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var gm = 1
    while (gm <= 12 && gd > salA[gm]) {
      gd -= salA[gm]
      gm++
    }
    return LocalDate.of(gy, gm, gd)
  }

  fun isLeapYear(jalaliYear: Int): Boolean {
    val esfand30 = JalaliDate(jalaliYear, 12, 30)
    return toJalali(toGregorian(esfand30)) == esfand30
  }

  fun daysInMonth(year: Int, month: Int): Int = when (month) {
    in 1..6 -> 31
    in 7..11 -> 30
    12 -> if (isLeapYear(year)) 30 else 29
    else -> throw IllegalArgumentException("Invalid Jalali month: $month")
  }

  fun daysInYear(year: Int): Int = if (isLeapYear(year)) 366 else 365

  /** Saturday = 0, Sunday = 1, ..., Friday = 6 */
  fun dayOfWeekIndex(date: JalaliDate): Int = dayOfWeekIndex(toGregorian(date))

  fun dayOfWeekIndex(epochDay: Long): Int = dayOfWeekIndex(LocalDate.ofEpochDay(epochDay))

  private fun dayOfWeekIndex(gDate: LocalDate): Int = when (gDate.dayOfWeek.value) {
    6 -> 0
    7 -> 1
    else -> gDate.dayOfWeek.value + 1
  }

  fun startOfWeek(date: JalaliDate): JalaliDate =
    shiftDays(date, -dayOfWeekIndex(date))

  fun endOfWeek(date: JalaliDate): JalaliDate =
    shiftDays(startOfWeek(date), 6)

  fun shiftDays(date: JalaliDate, deltaDays: Int): JalaliDate =
    toJalali(toGregorian(date).plusDays(deltaDays.toLong()))

  fun shiftWeeks(date: JalaliDate, deltaWeeks: Int): JalaliDate =
    shiftDays(date, deltaWeeks * 7)

  fun shiftMonths(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
    val totalMonths = (year * 12) + (month - 1) + deltaMonths
    val newYear = Math.floorDiv(totalMonths, 12)
    val newMonth = Math.floorMod(totalMonths, 12) + 1
    return newYear to newMonth
  }

  fun weekEpochDayRange(anyDayInWeek: JalaliDate): LongRange {
    val start = startOfWeek(anyDayInWeek).toEpochDay()
    return start..(start + 6L)
  }

  fun monthEpochDayRange(year: Int, month: Int): LongRange {
    val start = JalaliDate(year, month, 1).toEpochDay()
    val count = daysInMonth(year, month)
    return start..(start + count - 1L)
  }

  fun yearEpochDayRange(year: Int): LongRange {
    val start = JalaliDate(year, 1, 1).toEpochDay()
    val count = daysInYear(year)
    return start..(start + count - 1L)
  }

  fun dayRangeMillis(date: JalaliDate, zoneId: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
    val gStart = toGregorian(date)
    return gStart.atStartOfDay(zoneId).toInstant().toEpochMilli() to
      gStart.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
  }

  fun weekRangeMillis(anyDayInWeek: JalaliDate, zoneId: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
    val sat = toGregorian(startOfWeek(anyDayInWeek))
    return sat.atStartOfDay(zoneId).toInstant().toEpochMilli() to
      sat.plusDays(7).atStartOfDay(zoneId).toInstant().toEpochMilli()
  }

  fun monthRangeMillis(year: Int, month: Int, zoneId: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
    val gStart = toGregorian(JalaliDate(year, month, 1))
    val (nextY, nextM) = shiftMonths(year, month, 1)
    val gEnd = toGregorian(JalaliDate(nextY, nextM, 1))
    return gStart.atStartOfDay(zoneId).toInstant().toEpochMilli() to
      gEnd.atStartOfDay(zoneId).toInstant().toEpochMilli()
  }

  fun epochRangeToMillis(range: LongRange, zoneId: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
    val startMs = LocalDate.ofEpochDay(range.first).atStartOfDay(zoneId).toInstant().toEpochMilli()
    val endMs = LocalDate.ofEpochDay(range.last + 1L).atStartOfDay(zoneId).toInstant().toEpochMilli()
    return startMs to endMs
  }

  fun monthName(month: Int, isPersian: Boolean): String =
    if (isPersian) persianMonths[month - 1] else englishMonths[month - 1]

  fun monthShortName(month: Int, isPersian: Boolean): String =
    if (isPersian) persianMonthsShort[month - 1] else englishMonthsShort[month - 1]

  fun weekdayName(date: JalaliDate, isPersian: Boolean): String {
    val idx = dayOfWeekIndex(date)
    return if (isPersian) persianWeekdays[idx] else englishWeekdaysShort[idx]
  }

  fun weekdayShortLabels(isPersian: Boolean): List<String> =
    if (isPersian) listOf("ش", "ی", "د", "س", "چ", "پ", "ج") else listOf("S", "S", "M", "T", "W", "T", "F")

  fun weekdayHeaderLabels(isPersian: Boolean): List<String> =
    if (isPersian) listOf("شن", "یک", "دو", "سه", "چها", "پنج", "جم") else englishWeekdaysShort

  fun formatFullDate(date: JalaliDate, isPersian: Boolean): String = if (isPersian) {
    "${weekdayName(date, true)}، ${toPersianDigits(date.day)} ${monthName(date.month, true)} ${toPersianDigits(date.year)}"
  } else {
    "${weekdayName(date, false)}, ${date.day} ${monthName(date.month, false)} ${date.year}"
  }

  fun formatShortDate(date: JalaliDate, isPersian: Boolean): String = if (isPersian) {
    "${toPersianDigits(date.day)} ${monthName(date.month, true)}"
  } else {
    "${date.day} ${monthShortName(date.month, false)}"
  }

  fun formatRelativeDate(epochDay: Long, todayEpochDay: Long, isPersian: Boolean): String =
    when (epochDay - todayEpochDay) {
      0L -> if (isPersian) "امروز" else "Today"
      1L -> if (isPersian) "فردا" else "Tomorrow"
      -1L -> if (isPersian) "دیروز" else "Yesterday"
      else -> formatShortDate(fromEpochDay(epochDay), isPersian)
    }

  fun formatTime(minuteOfDay: Int, isPersian: Boolean): String {
    val clamped = minuteOfDay.coerceIn(0, 1440)
    val h = if (clamped == 1440) 24 else clamped / 60
    val m = if (clamped == 1440) 0 else clamped % 60
    val raw = String.format("%02d:%02d", h, m)
    return if (isPersian) toPersianDigits(raw) else raw
  }

  fun formatTimeRange(startMinute: Int, endMinute: Int, isPersian: Boolean): String =
    "${formatTime(startMinute, isPersian)} – ${formatTime(endMinute, isPersian)}"

  fun formatMinutesShort(minutes: Int, isPersian: Boolean): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    val raw = when {
      h > 0 && m > 0 -> if (isPersian) "${h}س ${m}د" else "${h}h ${m}m"
      h > 0 -> if (isPersian) "${h}س" else "${h}h"
      else -> if (isPersian) "${m}د" else "${m}m"
    }
    return if (isPersian) toPersianDigits(raw) else raw
  }

  fun formatMinutesVerbose(minutes: Int, isPersian: Boolean): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    val raw = when {
      h > 0 && m > 0 -> if (isPersian) "$h ساعت و $m دقیقه" else "${h}h ${m}m"
      h > 0 -> if (isPersian) "$h ساعت" else "${h}h"
      else -> if (isPersian) "$m دقیقه" else "${m}m"
    }
    return if (isPersian) toPersianDigits(raw) else raw
  }

  fun formatWeekRange(anyDayInWeek: JalaliDate, isPersian: Boolean): String {
    val start = startOfWeek(anyDayInWeek)
    val end = endOfWeek(anyDayInWeek)
    return if (isPersian) {
      if (start.month == end.month) {
        "${toPersianDigits(start.day)} تا ${toPersianDigits(end.day)} ${monthName(end.month, true)} ${toPersianDigits(end.year)}"
      } else {
        "${toPersianDigits(start.day)} ${monthName(start.month, true)} – ${toPersianDigits(end.day)} ${monthName(end.month, true)} ${toPersianDigits(end.year)}"
      }
    } else {
      if (start.month == end.month) {
        "${start.day}–${end.day} ${monthName(end.month, false)} ${end.year}"
      } else {
        "${start.day} ${monthShortName(start.month, false)} – ${end.day} ${monthShortName(end.month, false)} ${end.year}"
      }
    }
  }

  fun formatMonthYear(year: Int, month: Int, isPersian: Boolean): String =
    if (isPersian) "${monthName(month, true)} ${toPersianDigits(year)}"
    else "${monthName(month, false)} $year"

  fun formatYear(year: Int, isPersian: Boolean): String =
    if (isPersian) toPersianDigits(year) else year.toString()

  fun toPersianDigits(value: Int): String = toPersianDigits(value.toString())

  fun toPersianDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      if (ch in '0'..'9') sb.append(persianDigits[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
  }
}
