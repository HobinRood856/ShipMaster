package com.shipmaster.app.domain.reminder

import com.shipmaster.app.domain.jalali.JalaliDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderTimeCalculatorTest {

  private val tehran = ZoneId.of("Asia/Tehran")

  @Test
  fun returnsNullWhenDateOrTimeMissing() {
    val day = JalaliDate(1405, 10, 10).toEpochDay()
    assertNull(ReminderTimeCalculator.computeTriggerEpochMs(null, 540, 0, tehran))
    assertNull(ReminderTimeCalculator.computeTriggerEpochMs(day, null, 10, tehran))
  }

  @Test
  fun subtractsOffsetMinutesFromDueTime() {
    val day = JalaliDate(1405, 10, 10).toEpochDay()
    val due = ReminderTimeCalculator.computeDueEpochMs(day, 15 * 60 + 30, tehran)!!
    val tenBefore = ReminderTimeCalculator.computeTriggerEpochMs(day, 15 * 60 + 30, 10, tehran)!!
    val dayBefore = ReminderTimeCalculator.computeTriggerEpochMs(day, 15 * 60 + 30, 1440, tehran)!!

    assertEquals(10 * 60_000L, due - tenBefore)
    assertEquals(1440 * 60_000L, due - dayBefore)
  }

  @Test
  fun shouldScheduleChecksCompletedEnabledAndFuture() {
    val day = JalaliDate(1405, 10, 10).toEpochDay()
    val due = ReminderTimeCalculator.computeDueEpochMs(day, 10 * 60, tehran)!!

    assertTrue(
      ReminderTimeCalculator.shouldSchedule(
        isCompleted = false,
        reminderEnabled = true,
        dueEpochDay = day,
        dueMinuteOfDay = 10 * 60,
        offsetMinutes = 10,
        nowEpochMs = due - 30 * 60_000L,
        zoneId = tehran,
      ),
    )
    assertFalse(
      ReminderTimeCalculator.shouldSchedule(
        isCompleted = true,
        reminderEnabled = true,
        dueEpochDay = day,
        dueMinuteOfDay = 10 * 60,
        offsetMinutes = 10,
        nowEpochMs = due - 30 * 60_000L,
        zoneId = tehran,
      ),
    )
    assertFalse(
      ReminderTimeCalculator.shouldSchedule(
        isCompleted = false,
        reminderEnabled = true,
        dueEpochDay = day,
        dueMinuteOfDay = 10 * 60,
        offsetMinutes = 10,
        nowEpochMs = due - 5 * 60_000L,
        zoneId = tehran,
      ),
    )
  }
}
