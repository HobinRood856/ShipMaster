package com.shipmaster.app.domain.planner

import com.shipmaster.app.data.db.ActualBlockEntity
import com.shipmaster.app.data.db.PlanBlockEntity
import com.shipmaster.app.data.db.PlanReviewStatus
import com.shipmaster.app.data.db.PlanTargetType
import com.shipmaster.app.data.db.TimeEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class PlannerAnalyticsTest {

  @Test
  fun subTodoProgressComputesPlannedAndActualPercentWithoutDoubleCounting() {
    val subId = 42L
    val plans = listOf(
      PlanBlockEntity(
        id = 1L,
        epochDay = 20000L,
        startMinuteOfDay = 15 * 60 + 30,
        endMinuteOfDay = 16 * 60 + 50, // 80 minutes
        targetType = PlanTargetType.SUBTODO,
        subtodoId = subId,
        title = "UI polish",
      ),
    )
    val timeEntries = listOf(
      TimeEntryEntity(
        id = 10L,
        categoryId = 1L,
        subtodoId = subId,
        startEpochMs = 0L,
        endEpochMs = 80 * 60_000L,
        durationMs = 80 * 60_000L,
      ),
    )
    val mirroredActuals = listOf(
      ActualBlockEntity(
        id = 20L,
        epochDay = 20000L,
        startMinuteOfDay = 15 * 60 + 30,
        endMinuteOfDay = 16 * 60 + 50,
        planBlockId = 1L,
        timeEntryId = 10L, // mirrored from timeEntry 10
        targetType = PlanTargetType.SUBTODO,
        subtodoId = subId,
        title = "UI polish",
      ),
    )

    val map = PlannerAnalytics.computeSubTodoProgressMap(
      subtodoIdsWithEstimate = mapOf(subId to 100),
      planBlocks = plans,
      actualBlocks = mirroredActuals,
      timeEntries = timeEntries,
    )
    val progress = map.getValue(subId)
    assertEquals(80, progress.plannedMinutes)
    assertEquals(80, progress.plannedPercent)
    assertEquals(80, progress.actualMinutes)
    assertEquals(80, progress.actualPercent)
    assertEquals(20, progress.remainingEstimatedMinutes)
  }

  @Test
  fun comparePlanVsActualHandlesSplitPartialBlock() {
    val day = 20001L
    val plan = PlanBlockEntity(
      id = 1L,
      epochDay = day,
      startMinuteOfDay = 9 * 60,
      endMinuteOfDay = 10 * 60, // 60m planned
      targetType = PlanTargetType.SUBTODO,
      categoryId = 1L,
      todoId = 2L,
      subtodoId = 3L,
      title = "Deep Work",
      colorSnapshotArgb = 0xFF2563EBL,
      reviewStatus = PlanReviewStatus.PARTIAL,
      reviewNote = "Got distracted halfway",
    )
    val actuals = listOf(
      ActualBlockEntity(
        id = 10L,
        epochDay = day,
        startMinuteOfDay = 9 * 60,
        endMinuteOfDay = 9 * 60 + 30, // 30m matched
        planBlockId = 1L,
        targetType = PlanTargetType.SUBTODO,
        categoryId = 1L,
        todoId = 2L,
        subtodoId = 3L,
        title = "Deep Work",
        colorArgb = 0xFF2563EBL,
      ),
      ActualBlockEntity(
        id = 11L,
        epochDay = day,
        startMinuteOfDay = 9 * 60 + 30,
        endMinuteOfDay = 10 * 60, // 30m distraction
        planBlockId = 1L,
        targetType = PlanTargetType.DISTRACTION,
        title = "Scrolling",
        colorArgb = 0xFFEF4444L,
      ),
    )

    val summary = PlannerAnalytics.comparePlanVsActual(
      days = day..day,
      plans = listOf(plan),
      actuals = actuals,
      categoryNames = mapOf(1L to ("Work" to 0xFF2563EBL)),
      habitNames = emptyMap(),
      defaultStandaloneLabel = "Other",
      defaultDistractionLabel = "Distraction",
    )
    assertEquals(60, summary.totalPlannedMinutes)
    assertEquals(60, summary.totalActualMinutes)
    assertEquals(30, summary.matchedActualMinutes)
    assertEquals(30, summary.missedPlannedMinutes)
    assertEquals(0.5f, summary.adherenceRatio, 0.01f)
    assertEquals(1, summary.partialCount)
    assertEquals(1, summary.missedOrReplacedBlocks.size)
  }

  @Test
  fun assignLanesSeparatesOverlappingBlocks() {
    data class Slot(val s: Int, val e: Int)
    val slots = listOf(Slot(60, 120), Slot(90, 150), Slot(180, 240))
    val placed = PlannerAnalytics.assignLanes(slots, { it.s }, { it.e })
    assertEquals(3, placed.size)
    assertEquals(2, placed[0].laneCount)
    assertEquals(2, placed[1].laneCount)
    assertEquals(1, placed[2].laneCount)
  }
}
