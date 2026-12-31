package com.shipmaster.app.domain.reminder

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pure Kotlin trigger-time calculation for task reminders so it can be unit-tested cleanly.
 */
object ReminderTimeCalculator {

  val presetOffsetsMinutes: List<Int> = listOf(0, 10, 30, 60, 1440)

  fun computeDueEpochMs(
    dueEpochDay: Long?,
    dueMinuteOfDay: Int?,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): Long? {
    if (dueEpochDay == null || dueMinuteOfDay == null) return null
    val clampedMinute = dueMinuteOfDay.coerceIn(0, 1439)
    val date = LocalDate.ofEpochDay(dueEpochDay)
    val time = LocalTime.of(clampedMinute / 60, clampedMinute % 60)
    return date.atTime(time).atZone(zoneId).toInstant().toEpochMilli()
  }

  fun computeTriggerEpochMs(
    dueEpochDay: Long?,
    dueMinuteOfDay: Int?,
    offsetMinutes: Int,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): Long? {
    val dueMs = computeDueEpochMs(dueEpochDay, dueMinuteOfDay, zoneId) ?: return null
    return dueMs - offsetMinutes.coerceAtLeast(0) * 60_000L
  }

  fun shouldSchedule(
    isCompleted: Boolean,
    reminderEnabled: Boolean,
    dueEpochDay: Long?,
    dueMinuteOfDay: Int?,
    offsetMinutes: Int,
    nowEpochMs: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): Boolean {
    if (isCompleted || !reminderEnabled) return false
    val triggerMs = computeTriggerEpochMs(dueEpochDay, dueMinuteOfDay, offsetMinutes, zoneId) ?: return false
    return triggerMs > nowEpochMs
  }
}
