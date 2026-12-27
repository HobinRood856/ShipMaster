package com.shipmaster.app.domain.color

import com.shipmaster.app.data.prefs.PersistedTimerState
import com.shipmaster.app.data.prefs.TimerStateCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ColorAndCodecTest {

  @Test
  fun shadingProducesDistinctColorFromEmpty() {
    val empty = 0xFFE9E9EE.toInt()
    val half = SubjectColorScale.shadeArgbForRatio(0xFF2563EBL, 0.5f, empty, false)
    val full = SubjectColorScale.shadeArgbForRatio(0xFF2563EBL, 1.0f, empty, false)
    assertNotEquals(empty, half)
    assertNotEquals(half, full)
    assertEquals(empty, SubjectColorScale.shadeArgbForRatio(0xFF2563EBL, 0f, empty, false))
  }

  @Test
  fun timerCodecRoundTripsMultipleTimersWithPlanBlockId() {
    val input = mapOf(
      1L to PersistedTimerState(categoryId = 1L, todoId = 2L, subtodoId = 3L, planBlockId = 99L, isRunning = true, accumulatedMs = 12_000L, lastResumeEpochMs = 5000L, sessionWallStartMs = 4000L, pendingFinishPrompt = false),
      4L to PersistedTimerState(categoryId = 4L, isRunning = false, accumulatedMs = 45_000L, lastResumeEpochMs = 0L, sessionWallStartMs = 1000L, pendingFinishPrompt = true),
    )
    val decoded = TimerStateCodec.decode(TimerStateCodec.encode(input))
    assertEquals(input, decoded)
  }
}
