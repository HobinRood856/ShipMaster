package com.shipmaster.app.domain.planner

import com.shipmaster.app.data.db.ActualBlockEntity
import com.shipmaster.app.data.db.PlanBlockEntity
import com.shipmaster.app.data.db.PlanReviewStatus
import com.shipmaster.app.data.db.PlanTargetType
import com.shipmaster.app.data.db.TimeEntryEntity
import kotlin.math.max

/**
 * Progress metrics for a single Sub-todo combining optional estimatedMinutes,
 * planned Planner blocks, ShipTime timer entries, and manual Actual blocks.
 * Prevents double counting when a TimeEntry is mirrored into an ActualBlockEntity.
 */
data class SubTodoProgress(
  val subtodoId: Long,
  val estimatedMinutes: Int?,
  val plannedMinutes: Int,
  val actualMinutes: Int,
) {
  val hasEstimate: Boolean get() = estimatedMinutes != null && estimatedMinutes > 0
  val plannedRatio: Float
    get() = if (hasEstimate) (plannedMinutes.toFloat() / estimatedMinutes!!.toFloat()).coerceIn(0f, 1.5f) else 0f
  val actualRatio: Float
    get() = if (hasEstimate) (actualMinutes.toFloat() / estimatedMinutes!!.toFloat()).coerceIn(0f, 1.5f) else 0f
  val plannedPercent: Int
    get() = if (hasEstimate) ((plannedMinutes.toFloat() / estimatedMinutes!!.toFloat()) * 100f).toInt() else 0
  val actualPercent: Int
    get() = if (hasEstimate) ((actualMinutes.toFloat() / estimatedMinutes!!.toFloat()) * 100f).toInt() else 0
  val remainingEstimatedMinutes: Int
    get() = if (hasEstimate) (estimatedMinutes!! - actualMinutes).coerceAtLeast(0) else 0
}

data class SubjectComparisonRow(
  val key: String,
  val label: String,
  val colorArgb: Long,
  val isHabit: Boolean,
  val plannedMinutes: Int,
  val actualMinutes: Int,
  val matchedMinutes: Int,
) {
  val deltaMinutes: Int get() = actualMinutes - plannedMinutes
  val fulfillmentRatio: Float
    get() = if (plannedMinutes <= 0) {
      if (actualMinutes > 0) 1f else 0f
    } else {
      (matchedMinutes.toFloat() / plannedMinutes.toFloat()).coerceIn(0f, 1.5f)
    }
}

data class DayAdherencePoint(
  val epochDay: Long,
  val plannedMinutes: Int,
  val matchedMinutes: Int,
  val actualMinutes: Int,
  val adherenceRatio: Float,
)

data class MissedBlockSummary(
  val block: PlanBlockEntity,
  val reason: String,
)

data class PlanVsActualSummary(
  val totalPlannedMinutes: Int,
  val totalActualMinutes: Int,
  val matchedActualMinutes: Int,
  val unplannedActualMinutes: Int,
  val missedPlannedMinutes: Int,
  val replacedPlannedMinutes: Int,
  val doneCount: Int,
  val partialCount: Int,
  val missedCount: Int,
  val replacedCount: Int,
  val unreviewedCount: Int,
  val adherenceRatio: Float,
  val subjectRows: List<SubjectComparisonRow>,
  val dailyPoints: List<DayAdherencePoint>,
  val missedOrReplacedBlocks: List<MissedBlockSummary>,
) {
  val totalPlans: Int get() = doneCount + partialCount + missedCount + replacedCount + unreviewedCount
  val reviewedPlans: Int get() = doneCount + partialCount + missedCount + replacedCount
}

object PlannerAnalytics {

  /**
   * Computes planned and actual minutes for every sub-todo.
   * Any ActualBlock with a non-null [ActualBlockEntity.timeEntryId] is already represented
   * in [timeEntries], so we avoid double counting it.
   */
  fun computeSubTodoProgressMap(
    subtodoIdsWithEstimate: Map<Long, Int?>,
    planBlocks: List<PlanBlockEntity>,
    actualBlocks: List<ActualBlockEntity>,
    timeEntries: List<TimeEntryEntity>,
  ): Map<Long, SubTodoProgress> {
    val planned = HashMap<Long, Int>()
    for (p in planBlocks) {
      val sid = p.subtodoId ?: continue
      planned[sid] = (planned[sid] ?: 0) + p.durationMinutes
    }

    val actual = HashMap<Long, Double>()
    val coveredTimeEntryIds = HashSet<Long>()
    for (entry in timeEntries) {
      val sid = entry.subtodoId ?: continue
      coveredTimeEntryIds.add(entry.id)
      actual[sid] = (actual[sid] ?: 0.0) + (entry.durationMs / 60_000.0)
    }
    for (a in actualBlocks) {
      val sid = a.subtodoId ?: continue
      if (a.timeEntryId != null && a.timeEntryId in coveredTimeEntryIds) continue
      actual[sid] = (actual[sid] ?: 0.0) + a.durationMinutes.toDouble()
    }

    val result = HashMap<Long, SubTodoProgress>()
    val allIds = HashSet<Long>().apply {
      addAll(subtodoIdsWithEstimate.keys)
      addAll(planned.keys)
      actual.keys.forEach(::add)
    }
    for (id in allIds) {
      result[id] = SubTodoProgress(
        subtodoId = id,
        estimatedMinutes = subtodoIdsWithEstimate[id],
        plannedMinutes = planned[id] ?: 0,
        actualMinutes = (actual[id] ?: 0.0).toInt(),
      )
    }
    return result
  }

  /**
   * Computes exact Plan vs Actual metrics for a single day or multi-day range.
   */
  fun comparePlanVsActual(
    days: LongRange,
    plans: List<PlanBlockEntity>,
    actuals: List<ActualBlockEntity>,
    categoryNames: Map<Long, Pair<String, Long>>,
    habitNames: Map<Long, Pair<String, Long>>,
    defaultStandaloneLabel: String,
    defaultDistractionLabel: String,
  ): PlanVsActualSummary {
    val scopedPlans = plans.filter { it.epochDay in days }
    val scopedActuals = actuals.filter { it.epochDay in days }
    val actualsByPlanId = scopedActuals.filter { it.planBlockId != null }.groupBy { it.planBlockId!! }

    var totalPlanned = 0
    var totalActual = 0
    var matchedActual = 0
    var unplannedActual = 0
    var missedPlanned = 0
    var replacedPlanned = 0
    var doneCount = 0
    var partialCount = 0
    var missedCount = 0
    var replacedCount = 0
    var unreviewedCount = 0

    val missedList = mutableListOf<MissedBlockSummary>()

    data class SubjectAcc(
      val key: String,
      val label: String,
      val colorArgb: Long,
      val isHabit: Boolean,
      var planned: Int = 0,
      var actual: Int = 0,
      var matched: Int = 0,
    )
    val subjectMap = LinkedHashMap<String, SubjectAcc>()

    fun resolveSubject(
      targetType: PlanTargetType,
      categoryId: Long?,
      habitId: Long?,
      fallbackTitle: String,
      fallbackColor: Long,
    ): SubjectAcc {
      val (key, label, color, isHabit) = when {
        habitId != null && habitNames.containsKey(habitId) -> {
          val (n, c) = habitNames.getValue(habitId)
          Quad("habit_$habitId", n, c, true)
        }
        targetType == PlanTargetType.HABIT && habitId != null -> {
          Quad("habit_$habitId", fallbackTitle.ifBlank { "Habit" }, fallbackColor, true)
        }
        categoryId != null && categoryNames.containsKey(categoryId) -> {
          val (n, c) = categoryNames.getValue(categoryId)
          Quad("cat_$categoryId", n, c, false)
        }
        targetType == PlanTargetType.DISTRACTION -> {
          Quad("distraction", defaultDistractionLabel, fallbackColor, false)
        }
        else -> {
          val clean = fallbackTitle.trim().ifBlank { defaultStandaloneLabel }
          Quad("standalone_$clean", clean, fallbackColor, false)
        }
      }
      return subjectMap.getOrPut(key) { SubjectAcc(key, label, color, isHabit) }
    }

    val dayPlanned = HashMap<Long, Int>()
    val dayMatched = HashMap<Long, Int>()
    val dayActual = HashMap<Long, Int>()

    for (plan in scopedPlans) {
      val pDur = plan.durationMinutes
      totalPlanned += pDur
      dayPlanned[plan.epochDay] = (dayPlanned[plan.epochDay] ?: 0) + pDur

      val subj = resolveSubject(plan.targetType, plan.categoryId, plan.habitId, plan.title, plan.colorSnapshotArgb)
      subj.planned += pDur

      val linked = actualsByPlanId[plan.id].orEmpty()
      val matchedForThisPlan = linked
        .filter { isSameTarget(plan, it) }
        .sumOf { it.durationMinutes }
        .coerceAtMost(pDur)

      when (plan.reviewStatus) {
        PlanReviewStatus.DONE -> {
          doneCount++
          val credit = if (linked.isNotEmpty()) max(matchedForThisPlan, pDur.coerceAtMost(linked.sumOf { it.durationMinutes })) else pDur
          matchedActual += credit
          subj.matched += credit
          dayMatched[plan.epochDay] = (dayMatched[plan.epochDay] ?: 0) + credit
        }
        PlanReviewStatus.PARTIAL -> {
          partialCount++
          matchedActual += matchedForThisPlan
          subj.matched += matchedForThisPlan
          dayMatched[plan.epochDay] = (dayMatched[plan.epochDay] ?: 0) + matchedForThisPlan
          val remaining = (pDur - matchedForThisPlan).coerceAtLeast(0)
          missedPlanned += remaining
          if (plan.reviewNote.isNotBlank()) missedList.add(MissedBlockSummary(plan, plan.reviewNote))
        }
        PlanReviewStatus.MISSED -> {
          missedCount++
          missedPlanned += pDur
          missedList.add(MissedBlockSummary(plan, plan.reviewNote))
        }
        PlanReviewStatus.REPLACED -> {
          replacedCount++
          replacedPlanned += pDur
          missedList.add(MissedBlockSummary(plan, plan.reviewNote))
        }
        PlanReviewStatus.UNREVIEWED -> {
          unreviewedCount++
          // If linked timer/actual exists even before explicit review, still credit it gracefully
          if (matchedForThisPlan > 0) {
            matchedActual += matchedForThisPlan
            subj.matched += matchedForThisPlan
            dayMatched[plan.epochDay] = (dayMatched[plan.epochDay] ?: 0) + matchedForThisPlan
          }
        }
      }
    }

    for (act in scopedActuals) {
      val aDur = act.durationMinutes
      totalActual += aDur
      dayActual[act.epochDay] = (dayActual[act.epochDay] ?: 0) + aDur
      if (act.planBlockId == null) unplannedActual += aDur
      val subj = resolveSubject(act.targetType, act.categoryId, act.habitId, act.title, act.colorArgb)
      subj.actual += aDur
    }

    // Also include synthetic actual duration for plans marked DONE without a separate ActualBlock row
    for (plan in scopedPlans) {
      if (plan.reviewStatus == PlanReviewStatus.DONE && actualsByPlanId[plan.id].isNullOrEmpty()) {
        val dur = plan.durationMinutes
        totalActual += dur
        dayActual[plan.epochDay] = (dayActual[plan.epochDay] ?: 0) + dur
        val subj = resolveSubject(plan.targetType, plan.categoryId, plan.habitId, plan.title, plan.colorSnapshotArgb)
        subj.actual += dur
      }
    }

    val reviewedDenom = scopedPlans
      .filter { it.reviewStatus != PlanReviewStatus.UNREVIEWED || !actualsByPlanId[it.id].isNullOrEmpty() }
      .sumOf { it.durationMinutes }
    val adherence = if (reviewedDenom > 0) {
      (matchedActual.toFloat() / reviewedDenom.toFloat()).coerceIn(0f, 1f)
    } else if (totalPlanned > 0) {
      (matchedActual.toFloat() / totalPlanned.toFloat()).coerceIn(0f, 1f)
    } else {
      0f
    }

    val dailyPoints = days.map { day ->
      val p = dayPlanned[day] ?: 0
      val m = dayMatched[day] ?: 0
      val a = dayActual[day] ?: 0
      DayAdherencePoint(
        epochDay = day,
        plannedMinutes = p,
        matchedMinutes = m,
        actualMinutes = a,
        adherenceRatio = if (p > 0) (m.toFloat() / p.toFloat()).coerceIn(0f, 1f) else 0f,
      )
    }

    val rows = subjectMap.values
      .map {
        SubjectComparisonRow(
          key = it.key,
          label = it.label,
          colorArgb = it.colorArgb,
          isHabit = it.isHabit,
          plannedMinutes = it.planned,
          actualMinutes = it.actual,
          matchedMinutes = it.matched,
        )
      }
      .sortedWith(compareByDescending<SubjectComparisonRow> { max(it.plannedMinutes, it.actualMinutes) }.thenBy { it.label })

    return PlanVsActualSummary(
      totalPlannedMinutes = totalPlanned,
      totalActualMinutes = totalActual,
      matchedActualMinutes = matchedActual,
      unplannedActualMinutes = unplannedActual,
      missedPlannedMinutes = missedPlanned,
      replacedPlannedMinutes = replacedPlanned,
      doneCount = doneCount,
      partialCount = partialCount,
      missedCount = missedCount,
      replacedCount = replacedCount,
      unreviewedCount = unreviewedCount,
      adherenceRatio = adherence,
      subjectRows = rows,
      dailyPoints = dailyPoints,
      missedOrReplacedBlocks = missedList,
    )
  }

  private fun isSameTarget(plan: PlanBlockEntity, actual: ActualBlockEntity): Boolean = when (plan.targetType) {
    PlanTargetType.SUBTODO -> actual.subtodoId != null && actual.subtodoId == plan.subtodoId
    PlanTargetType.TODO -> actual.todoId != null && actual.todoId == plan.todoId
    PlanTargetType.HABIT -> actual.habitId != null && actual.habitId == plan.habitId
    PlanTargetType.STANDALONE -> actual.targetType == PlanTargetType.STANDALONE &&
      actual.planBlockId == plan.id &&
      (actual.title.isBlank() || actual.title.equals(plan.title, ignoreCase = true))
    PlanTargetType.DISTRACTION -> actual.targetType == PlanTargetType.DISTRACTION
  }

  private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

  /**
   * Computes non-overlapping side-by-side lane indices for visual timeline rendering.
   */
  data class PositionedBlock<T>(
    val item: T,
    val lane: Int,
    val laneCount: Int,
  )

  fun <T> assignLanes(
    items: List<T>,
    startOf: (T) -> Int,
    endOf: (T) -> Int,
  ): List<PositionedBlock<T>> {
    if (items.isEmpty()) return emptyList()
    val sorted = items.sortedWith(compareBy<T>(startOf).thenByDescending(endOf))
    val clusters = mutableListOf<MutableList<T>>()
    var currentEnd = -1

    for (item in sorted) {
      val s = startOf(item)
      val e = endOf(item)
      if (clusters.isEmpty() || s >= currentEnd) {
        clusters.add(mutableListOf(item))
        currentEnd = e
      } else {
        clusters.last().add(item)
        if (e > currentEnd) currentEnd = e
      }
    }

    val out = mutableListOf<PositionedBlock<T>>()
    for (cluster in clusters) {
      val laneEnds = mutableListOf<Int>()
      val assigned = mutableListOf<Pair<T, Int>>()
      for (item in cluster) {
        val s = startOf(item)
        val e = endOf(item)
        val freeLane = laneEnds.indexOfFirst { it <= s }
        if (freeLane >= 0) {
          laneEnds[freeLane] = e
          assigned.add(item to freeLane)
        } else {
          laneEnds.add(e)
          assigned.add(item to laneEnds.lastIndex)
        }
      }
      val totalLanes = laneEnds.size.coerceAtLeast(1)
      assigned.forEach { (item, lane) ->
        out.add(PositionedBlock(item, lane, totalLanes))
      }
    }
    return out
  }
}
