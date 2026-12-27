package com.shipmaster.app.domain.filter

import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.SubTodoEntity
import com.shipmaster.app.data.db.TodoTaskEntity
import com.shipmaster.app.data.prefs.TodoSortMode
import com.shipmaster.app.data.prefs.TodoViewType

enum class TodoSectionKey {
  OVERDUE,
  TODAY,
  TOMORROW,
  UPCOMING,
  NO_TIME,
  COMPLETED,
}

data class TodoBundle(
  val item: TodoTaskEntity,
  val category: CategoryEntity,
  val subtodos: List<SubTodoEntity>,
)

data class TodoSection(
  val key: TodoSectionKey,
  val items: List<TodoBundle>,
)

data class FilteredTodoResult(
  val flatItems: List<TodoBundle>,
  val sections: List<TodoSection>,
  val totalCount: Int,
  val completedCount: Int,
  val overdueCount: Int,
) {
  val pendingCount: Int get() = (totalCount - completedCount).coerceAtLeast(0)
  val completionRatio: Float
    get() = if (totalCount == 0) 0f else (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}

object TodoFilterEngine {

  fun filter(
    items: List<TodoTaskEntity>,
    subtodosByTodo: Map<Long, List<SubTodoEntity>>,
    categories: List<CategoryEntity>,
    viewType: TodoViewType,
    categoryId: Long?,
    showCompleted: Boolean,
    sortMode: TodoSortMode,
    todayEpochDay: Long,
  ): FilteredTodoResult {
    val activeCategoryMap = categories.associateBy { it.id }

    fun matchesBase(item: TodoTaskEntity): Boolean {
      val cat = activeCategoryMap[item.categoryId] ?: return false
      if (cat.isArchived && viewType != TodoViewType.CATEGORY && viewType != TodoViewType.COMPLETED) {
        return false
      }
      return when (viewType) {
        TodoViewType.TODAY -> {
          val due = item.dueEpochDay
          val isDueTodayOrOverdue = due != null && due <= todayEpochDay
          val completedToday = item.isCompleted && item.completedEpochDay == todayEpochDay
          isDueTodayOrOverdue || completedToday
        }
        TodoViewType.ALL -> true
        TodoViewType.UPCOMING -> item.dueEpochDay != null && item.dueEpochDay > todayEpochDay
        TodoViewType.NO_TIME -> item.dueEpochDay == null
        TodoViewType.IMPORTANT -> item.isImportant
        TodoViewType.COMPLETED -> item.isCompleted
        TodoViewType.CATEGORY -> categoryId != null && item.categoryId == categoryId
      }
    }

    val allMatchingForSummary = items.filter(::matchesBase)
    val matchingRaw = allMatchingForSummary.filter { item ->
      if (viewType == TodoViewType.COMPLETED) true else (showCompleted || !item.isCompleted)
    }

    val totalCount = allMatchingForSummary.size
    val completedCount = allMatchingForSummary.count { it.isCompleted }
    val overdueCount = allMatchingForSummary.count {
      !it.isCompleted && it.dueEpochDay != null && it.dueEpochDay < todayEpochDay
    }

    val joined = matchingRaw.mapNotNull { item ->
      val cat = activeCategoryMap[item.categoryId] ?: return@mapNotNull null
      val subs = subtodosByTodo[item.id].orEmpty()
        .sortedWith(compareBy<SubTodoEntity> { it.isCompleted }.thenBy { it.sortOrder }.thenBy { it.id })
      TodoBundle(item = item, category = cat, subtodos = subs)
    }

    val sorted = joined.sortedWith(comparatorFor(sortMode))
    val sections = buildSections(sorted, viewType, todayEpochDay)

    return FilteredTodoResult(
      flatItems = sorted,
      sections = sections,
      totalCount = totalCount,
      completedCount = completedCount,
      overdueCount = overdueCount,
    )
  }

  fun isOverdue(item: TodoTaskEntity, todayEpochDay: Long): Boolean =
    !item.isCompleted && item.dueEpochDay != null && item.dueEpochDay < todayEpochDay

  private fun comparatorFor(sortMode: TodoSortMode): Comparator<TodoBundle> {
    return Comparator { a, b ->
      val compDone = a.item.isCompleted.compareTo(b.item.isCompleted)
      if (compDone != 0) return@Comparator compDone

      if (a.item.isCompleted && b.item.isCompleted) {
        val ca = a.item.completedAt ?: a.item.updatedAt
        val cb = b.item.completedAt ?: b.item.updatedAt
        return@Comparator cb.compareTo(ca)
      }

      when (sortMode) {
        TodoSortMode.SMART -> {
          val imp = b.item.isImportant.compareTo(a.item.isImportant)
          if (imp != 0) return@Comparator imp
          compareDueDateTime(a.item, b.item).takeIf { it != 0 }
            ?: b.item.createdAt.compareTo(a.item.createdAt)
        }
        TodoSortMode.TIME -> {
          compareDueDateTime(a.item, b.item).takeIf { it != 0 }
            ?: b.item.isImportant.compareTo(a.item.isImportant).takeIf { it != 0 }
            ?: b.item.createdAt.compareTo(a.item.createdAt)
        }
        TodoSortMode.CATEGORY -> {
          a.category.sortOrder.compareTo(b.category.sortOrder).takeIf { it != 0 }
            ?: a.category.id.compareTo(b.category.id).takeIf { it != 0 }
            ?: compareDueDateTime(a.item, b.item)
        }
        TodoSortMode.NEWEST -> {
          b.item.createdAt.compareTo(a.item.createdAt)
        }
      }
    }
  }

  private fun compareDueDateTime(a: TodoTaskEntity, b: TodoTaskEntity): Int {
    val da = a.dueEpochDay ?: Long.MAX_VALUE
    val db = b.dueEpochDay ?: Long.MAX_VALUE
    val cmpDay = da.compareTo(db)
    if (cmpDay != 0) return cmpDay
    val ta = a.dueMinuteOfDay ?: Int.MAX_VALUE
    val tb = b.dueMinuteOfDay ?: Int.MAX_VALUE
    return ta.compareTo(tb)
  }

  private fun buildSections(
    sorted: List<TodoBundle>,
    viewType: TodoViewType,
    todayEpochDay: Long,
  ): List<TodoSection> {
    if (sorted.isEmpty()) return emptyList()
    if (viewType == TodoViewType.COMPLETED) {
      return listOf(TodoSection(TodoSectionKey.COMPLETED, sorted))
    }

    val buckets = LinkedHashMap<TodoSectionKey, MutableList<TodoBundle>>()
    TodoSectionKey.entries.forEach { buckets[it] = mutableListOf() }

    sorted.forEach { entry ->
      val key = when {
        entry.item.isCompleted -> TodoSectionKey.COMPLETED
        entry.item.dueEpochDay == null -> TodoSectionKey.NO_TIME
        entry.item.dueEpochDay < todayEpochDay -> TodoSectionKey.OVERDUE
        entry.item.dueEpochDay == todayEpochDay -> TodoSectionKey.TODAY
        entry.item.dueEpochDay == todayEpochDay + 1L -> TodoSectionKey.TOMORROW
        else -> TodoSectionKey.UPCOMING
      }
      buckets.getValue(key).add(entry)
    }

    return buckets.mapNotNull { (key, list) ->
      if (list.isEmpty()) null else TodoSection(key, list)
    }
  }
}
