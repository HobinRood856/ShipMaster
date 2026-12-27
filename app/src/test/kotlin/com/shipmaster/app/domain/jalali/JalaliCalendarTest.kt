package com.shipmaster.app.domain.jalali

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JalaliCalendarTest {

  @Test
  fun roundTripNowruz() {
    val g = LocalDate.of(2026, 3, 21)
    val j = JalaliCalendar.toJalali(g)
    assertEquals(JalaliDate(1405, 1, 1), j)
    assertEquals(g, JalaliCalendar.toGregorian(j))
  }

  @Test
  fun leapYearAndMonthLengths() {
    assertTrue(JalaliCalendar.isLeapYear(1403))
    assertEquals(30, JalaliCalendar.daysInMonth(1403, 12))
    assertEquals(29, JalaliCalendar.daysInMonth(1404, 12))
  }

  @Test
  fun persianDigitsAndTimeFormatting() {
    assertEquals("۱۵:۳۰", JalaliCalendar.formatTime(15 * 60 + 30, true))
    assertEquals("15:30", JalaliCalendar.formatTime(15 * 60 + 30, false))
    assertEquals("۰", JalaliCalendar.toPersianDigits(0))
  }
}
