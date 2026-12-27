package com.shipmaster.app.domain.stats

import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.TodoTaskEntity
import kotlin.math.max

data class CategoryDayCell(
  val epochDay: Long,
  val completedCount: Int,
  val ratio: Float,
)

data class CategoryBreakdown(
  val category: CategoryEntity,
  val completedCount: Int,
  val pendingCount: Int,
  val totalInPeriod: Int,
  val shareRatio: Float,
)

object TodoStatsCalculator {

  fun completedCountByDay(
    items: List<TodoTaskEntity>,
    categoryId: Long?,
    days: LongRange,
  ): Map<Long, Int> {
    val map = HashMap<Long, Int>()
    for (item in items) {
      if (!item.isCompleted) continue
      if (categoryId != null && item.categoryId != categoryId) continue
      val day = item.completedEpochDay ?: continue
      if (day !in days) continue
      map[day] = (map[day] ?: 0) + 1
    }
    return map
  }

  fun ratiosFromCounts(
    countsByDay: Map<Long, Int>,
    minPeak: Int = 3,
  ): Map<Long, Float> {
    val peak = max(minPeak, countsByDay.values.maxOrNull() ?: 0).toFloat()
    return countsByDay.mapValues { (_, c) ->
      if (c <= 0) 0f else (c.toFloat() / peak).coerceIn(0f, 1f)
    }
  }

  fun buildMatrixCells(
    categories: List<CategoryEntity>,
    items: List<TodoTaskEntity>,
    days: LongRange,
  ): Map<Long, List<CategoryDayCell>> {
    val perCatDay = HashMap<Long, HashMap<Long, Int>>()
    for (item in items) {
      if (!item.isCompleted) continue
      val day = item.completedEpochDay ?: continue
      if (day !in days) continue
      val bucket = perCatDay.getOrPut(item.categoryId) { HashMap() }
      bucket[day] = (bucket[day] ?: 0) + 1
    }
    val globalPeak = max(
      1,
      perCatDay.values.flatMap { it.values }.maxOrNull() ?: 1,
    ).toFloat()

    return categories.associate { cat ->
      val dayMap = perCatDay[cat.id].orEmpty()
      val cells = days.map { day ->
        val count = dayMap[day] ?: 0
        CategoryDayCell(
          epochDay = day,
          completedCount = count,
          ratio = if (count <= 0) 0f else (count.toFloat() / globalPeak).coerceIn(0.22f, 1f),
        )
      }
      cat.id to cells
    }
  }

  fun buildCategoryBreakdowns(
    categories: List<CategoryEntity>,
    items: List<TodoTaskEntity>,
    days: LongRange,
  ): List<CategoryBreakdown> {
    val completedInRange = items.filter { it.isCompleted && (it.completedEpochDay ?: -1L) in days }
    val totalDone = completedInRange.size.coerceAtLeast(1)
    return categories.map { cat ->
      val done = completedInRange.count { it.categoryId == cat.id }
      val pending = items.count { it.categoryId == cat.id && !it.isCompleted }
      CategoryBreakdown(
        category = cat,
        completedCount = done,
        pendingCount = pending,
        totalInPeriod = done,
        shareRatio = done.toFloat() / totalDone.toFloat(),
      )
    }.sortedByDescending { it.completedCount }
  }

  fun computeCurrentStreak(
    countsByDay: Map<Long, Int>,
    todayEpochDay: Long,
  ): Int {
    var cursor = when {
      (countsByDay[todayEpochDay] ?: 0) > 0 -> todayEpochDay
      (countsByDay[todayEpochDay - 1L] ?: 0) > 0 -> todayEpochDay - 1L
      else -> return 0
    }
    var streak = 0
    while ((countsByDay[cursor] ?: 0) > 0) {
      streak++
      cursor--
    }
    return streak
  }
}
