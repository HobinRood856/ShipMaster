package com.shipmaster.app.domain.stats

import com.shipmaster.app.data.db.HabitEntity
import com.shipmaster.app.data.db.HabitLogEntity

data class HabitDayCell(
  val epochDay: Long,
  val actualMinutes: Int,
  val targetMinutes: Int,
) {
  val rawRatio: Float
    get() = if (targetMinutes <= 0) 0f else actualMinutes.toFloat() / targetMinutes.toFloat()
  val clampedRatio: Float
    get() = rawRatio.coerceIn(0f, 1f)
  val isCompleted: Boolean
    get() = actualMinutes > 0 && actualMinutes >= targetMinutes
}

data class HabitPeriodBreakdown(
  val habit: HabitEntity,
  val actualMinutes: Int,
  val targetMinutesTotal: Int,
  val completionRatio: Float,
  val completedDays: Int,
  val loggedDays: Int,
  val totalDaysCounted: Int,
  val currentStreak: Int,
  val cells: List<HabitDayCell>,
)

object HabitStatsCalculator {

  fun ratioFor(actualMinutes: Int, targetMinutes: Int): Float {
    if (actualMinutes <= 0) return 0f
    return actualMinutes.toFloat() / targetMinutes.coerceAtLeast(1).toFloat()
  }

  fun computeCurrentStreak(
    logsByDay: Map<Long, Int>,
    targetMinutes: Int,
    todayEpochDay: Long,
    strictTarget: Boolean = false,
  ): Int {
    val qualifies: (Long) -> Boolean = { day ->
      val mins = logsByDay[day] ?: 0
      if (strictTarget) mins > 0 && mins >= targetMinutes.coerceAtLeast(1) else mins > 0
    }
    var cursor = when {
      qualifies(todayEpochDay) -> todayEpochDay
      qualifies(todayEpochDay - 1L) -> todayEpochDay - 1L
      else -> return 0
    }
    var streak = 0
    while (qualifies(cursor)) {
      streak++
      cursor--
    }
    return streak
  }

  fun computeBestStreak(
    logsByDay: Map<Long, Int>,
    targetMinutes: Int,
    strictTarget: Boolean = false,
  ): Int {
    val qualifiedDays = logsByDay.entries
      .filter { (_, mins) ->
        if (strictTarget) mins > 0 && mins >= targetMinutes.coerceAtLeast(1) else mins > 0
      }
      .map { it.key }
      .sorted()
    if (qualifiedDays.isEmpty()) return 0
    var best = 1
    var run = 1
    for (i in 1 until qualifiedDays.size) {
      if (qualifiedDays[i] == qualifiedDays[i - 1] + 1L) {
        run++
        if (run > best) best = run
      } else {
        run = 1
      }
    }
    return best
  }

  fun buildLogLookup(logs: List<HabitLogEntity>): Map<Long, Map<Long, HabitLogEntity>> {
    val map = HashMap<Long, HashMap<Long, HabitLogEntity>>()
    for (log in logs) {
      map.getOrPut(log.habitId) { HashMap() }[log.epochDay] = log
    }
    return map
  }

  fun buildHabitBreakdown(
    habit: HabitEntity,
    days: LongRange,
    habitLogsByDay: Map<Long, HabitLogEntity>,
    todayEpochDay: Long,
  ): HabitPeriodBreakdown {
    val target = habit.targetMinutes.coerceAtLeast(1)
    val cells = ArrayList<HabitDayCell>(days.count().coerceAtLeast(0))
    var totalActual = 0
    var completedDays = 0
    var loggedDays = 0
    var elapsedDays = 0
    var sumClampedRatios = 0f

    for (day in days) {
      val mins = habitLogsByDay[day]?.actualMinutes ?: 0
      val cell = HabitDayCell(epochDay = day, actualMinutes = mins, targetMinutes = target)
      cells.add(cell)
      totalActual += mins
      if (mins > 0) loggedDays++
      if (mins >= target) completedDays++
      if (day <= todayEpochDay) {
        elapsedDays++
        sumClampedRatios += cell.clampedRatio
      }
    }

    val denomDays = if (elapsedDays > 0) elapsedDays else cells.size.coerceAtLeast(1)
    val avgRatio = (sumClampedRatios / denomDays.toFloat()).coerceIn(0f, 1f)
    val streak = computeCurrentStreak(
      logsByDay = habitLogsByDay.mapValues { it.value.actualMinutes },
      targetMinutes = target,
      todayEpochDay = todayEpochDay,
      strictTarget = false,
    )

    return HabitPeriodBreakdown(
      habit = habit,
      actualMinutes = totalActual,
      targetMinutesTotal = target * denomDays,
      completionRatio = avgRatio,
      completedDays = completedDays,
      loggedDays = loggedDays,
      totalDaysCounted = denomDays,
      currentStreak = streak,
      cells = cells,
    )
  }

  fun overallDayRatio(
    epochDay: Long,
    habits: List<HabitEntity>,
    lookup: Map<Long, Map<Long, HabitLogEntity>>,
  ): Float {
    if (habits.isEmpty()) return 0f
    var sum = 0f
    for (habit in habits) {
      val mins = lookup[habit.id]?.get(epochDay)?.actualMinutes ?: 0
      sum += ratioFor(mins, habit.targetMinutes).coerceIn(0f, 1f)
    }
    return (sum / habits.size.toFloat()).coerceIn(0f, 1f)
  }

  fun overallDayMinutes(
    epochDay: Long,
    habits: List<HabitEntity>,
    lookup: Map<Long, Map<Long, HabitLogEntity>>,
  ): Int = habits.sumOf { lookup[it.id]?.get(epochDay)?.actualMinutes ?: 0 }
}
