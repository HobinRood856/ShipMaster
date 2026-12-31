package com.shipmaster.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class SubjectLogoType {
  ICON,
  MONOGRAM,
  IMAGE,
}

enum class PlanTargetType {
  SUBTODO,
  TODO,
  HABIT,
  STANDALONE,
  DISTRACTION,
}

enum class PlanReviewStatus {
  UNREVIEWED,
  DONE,
  PARTIAL,
  MISSED,
  REPLACED,
}

/**
 * Unified "Subject / Category / Work" entity merging ShipTime's JobEntity
 * and ShipToDo's TodoCategoryEntity.
 * Every todo, sub-todo, time entry, and linked plan block inherits this color.
 */
@Entity(tableName = "categories")
data class CategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val colorArgb: Long = 0xFF2563EBL,
  val logoType: SubjectLogoType = SubjectLogoType.ICON,
  val iconKey: String? = "work",
  val imagePath: String? = null,
  val sortOrder: Int = 0,
  val isArchived: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Unified Todo / Task entity inside a Category (Subject).
 */
@Entity(
  tableName = "todos",
  foreignKeys = [
    ForeignKey(
      entity = CategoryEntity::class,
      parentColumns = ["id"],
      childColumns = ["categoryId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index("categoryId"),
    Index("dueEpochDay"),
    Index("completedEpochDay"),
  ],
)
data class TodoTaskEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val categoryId: Long,
  val title: String,
  val note: String = "",
  val dueEpochDay: Long? = null,
  val dueMinuteOfDay: Int? = null,
  @ColumnInfo(defaultValue = "0") val reminderEnabled: Boolean = false,
  @ColumnInfo(defaultValue = "0") val reminderOffsetMinutes: Int = 0,
  @ColumnInfo(defaultValue = "1") val reminderSound: Boolean = true,
  val isImportant: Boolean = false,
  val isCompleted: Boolean = false,
  val completedAt: Long? = null,
  val completedEpochDay: Long? = null,
  val sortOrder: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Unified Sub-todo / Subtask entity merging ShipTime's SubtaskEntity
 * and ShipToDo's sub-todo hierarchy.
 * Time entries and Planner blocks link directly here.
 * [estimatedMinutes] is optional; when set, progress % is calculated from planned & actual minutes.
 */
@Entity(
  tableName = "subtodos",
  foreignKeys = [
    ForeignKey(
      entity = TodoTaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["todoId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index("todoId"),
    Index("completedEpochDay"),
  ],
)
data class SubTodoEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val todoId: Long,
  val title: String,
  val note: String = "",
  val estimatedMinutes: Int? = null,
  val isCompleted: Boolean = false,
  val completedAt: Long? = null,
  val completedEpochDay: Long? = null,
  val sortOrder: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * ShipTime recorded time session linked to a Category and optionally a Todo, Sub-todo, and PlanBlock.
 * Uses SET_NULL on delete + title snapshots so historical reports remain intact.
 */
@Entity(
  tableName = "time_entries",
  foreignKeys = [
    ForeignKey(
      entity = CategoryEntity::class,
      parentColumns = ["id"],
      childColumns = ["categoryId"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = TodoTaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["todoId"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = SubTodoEntity::class,
      parentColumns = ["id"],
      childColumns = ["subtodoId"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index("categoryId"),
    Index("todoId"),
    Index("subtodoId"),
    Index("planBlockId"),
    Index("startEpochMs"),
  ],
)
data class TimeEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val categoryId: Long?,
  val startEpochMs: Long,
  val endEpochMs: Long,
  val durationMs: Long,
  val note: String = "",
  val todoId: Long? = null,
  val subtodoId: Long? = null,
  val planBlockId: Long? = null,
  @ColumnInfo(defaultValue = "") val categoryNameSnapshot: String = "",
  @ColumnInfo(defaultValue = "") val taskTitleSnapshot: String = "",
  @ColumnInfo(defaultValue = "") val subtodoTitleSnapshot: String = "",
  val colorSnapshotArgb: Long = 0xFF64748BL,
)

/**
 * ShipHabbit Habit entity. Each habit has its own dedicated color and optional link to a Category.
 */
@Entity(
  tableName = "habits",
  foreignKeys = [
    ForeignKey(
      entity = CategoryEntity::class,
      parentColumns = ["id"],
      childColumns = ["categoryId"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [Index("categoryId")],
)
data class HabitEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val colorArgb: Long = 0xFF16A34AL,
  val logoType: SubjectLogoType = SubjectLogoType.ICON,
  val iconKey: String? = "book",
  val imagePath: String? = null,
  val targetMinutes: Int = 30,
  val categoryId: Long? = null,
  val sortOrder: Int = 0,
  val isArchived: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Daily habit log (one row per habit per epochDay).
 */
@Entity(
  tableName = "habit_logs",
  foreignKeys = [
    ForeignKey(
      entity = HabitEntity::class,
      parentColumns = ["id"],
      childColumns = ["habitId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["habitId", "epochDay"], unique = true),
    Index(value = ["epochDay"]),
  ],
)
data class HabitLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val habitId: Long,
  val epochDay: Long,
  val actualMinutes: Int,
  val note: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * ShipPlanner planned time block.
 * Can link to a Sub-todo, Todo, Habit, or be Standalone (e.g. Lunch / ناهار).
 */
@Entity(
  tableName = "plan_blocks",
  foreignKeys = [
    ForeignKey(
      entity = CategoryEntity::class,
      parentColumns = ["id"],
      childColumns = ["categoryId"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = TodoTaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["todoId"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = SubTodoEntity::class,
      parentColumns = ["id"],
      childColumns = ["subtodoId"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = HabitEntity::class,
      parentColumns = ["id"],
      childColumns = ["habitId"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index("epochDay"),
    Index("categoryId"),
    Index("todoId"),
    Index("subtodoId"),
    Index("habitId"),
  ],
)
data class PlanBlockEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val epochDay: Long,
  val startMinuteOfDay: Int, // 0..1439
  val endMinuteOfDay: Int,   // 1..1440 (> startMinuteOfDay)
  val targetType: PlanTargetType = PlanTargetType.STANDALONE,
  val categoryId: Long? = null,
  val todoId: Long? = null,
  val subtodoId: Long? = null,
  val habitId: Long? = null,
  val title: String,
  val note: String = "",
  val colorSnapshotArgb: Long = 0xFF64748BL,
  val reviewStatus: PlanReviewStatus = PlanReviewStatus.UNREVIEWED,
  val reviewNote: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
) {
  val durationMinutes: Int get() = (endMinuteOfDay - startMinuteOfDay).coerceAtLeast(1)
}

/**
 * ShipPlanner actual executed block ("what really happened" during a time window).
 * Linked to [planBlockId] when fulfilling/partially fulfilling/replacing a plan,
 * or null for unplanned activities. Can also be auto-created by ShipTime via [timeEntryId].
 */
@Entity(
  tableName = "actual_blocks",
  foreignKeys = [
    ForeignKey(
      entity = PlanBlockEntity::class,
      parentColumns = ["id"],
      childColumns = ["planBlockId"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = TimeEntryEntity::class,
      parentColumns = ["id"],
      childColumns = ["timeEntryId"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = CategoryEntity::class,
      parentColumns = ["id"],
      childColumns = ["categoryId"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = TodoTaskEntity::class,
      parentColumns = ["id"],
      childColumns = ["todoId"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = SubTodoEntity::class,
      parentColumns = ["id"],
      childColumns = ["subtodoId"],
      onDelete = ForeignKey.SET_NULL,
    ),
    ForeignKey(
      entity = HabitEntity::class,
      parentColumns = ["id"],
      childColumns = ["habitId"],
      onDelete = ForeignKey.SET_NULL,
    ),
  ],
  indices = [
    Index("epochDay"),
    Index("planBlockId"),
    Index("timeEntryId"),
    Index("categoryId"),
    Index("todoId"),
    Index("subtodoId"),
    Index("habitId"),
  ],
)
data class ActualBlockEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val epochDay: Long,
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val planBlockId: Long? = null,
  val timeEntryId: Long? = null,
  val targetType: PlanTargetType = PlanTargetType.STANDALONE,
  val categoryId: Long? = null,
  val todoId: Long? = null,
  val subtodoId: Long? = null,
  val habitId: Long? = null,
  val title: String,
  val note: String = "",
  val colorArgb: Long = 0xFF64748BL,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
) {
  val durationMinutes: Int get() = (endMinuteOfDay - startMinuteOfDay).coerceAtLeast(1)
}

data class TodoWithDetails(
  @Embedded val task: TodoTaskEntity,
  @Relation(parentColumn = "categoryId", entityColumn = "id")
  val category: CategoryEntity,
  @Relation(parentColumn = "id", entityColumn = "todoId")
  val subtodos: List<SubTodoEntity>,
)

data class SubTodoWithTask(
  @Embedded val subtodo: SubTodoEntity,
  @Relation(parentColumn = "todoId", entityColumn = "id")
  val task: TodoTaskEntity,
)

data class TimeEntryWithDetails(
  @Embedded val entry: TimeEntryEntity,
  @Relation(parentColumn = "categoryId", entityColumn = "id")
  val category: CategoryEntity?,
  @Relation(parentColumn = "todoId", entityColumn = "id")
  val task: TodoTaskEntity?,
  @Relation(parentColumn = "subtodoId", entityColumn = "id")
  val subtodo: SubTodoEntity?,
) {
  val resolvedCategoryName: String
    get() = category?.name ?: entry.categoryNameSnapshot

  val resolvedTaskTitle: String
    get() = task?.title ?: entry.taskTitleSnapshot

  val resolvedSubtodoTitle: String
    get() = subtodo?.title ?: entry.subtodoTitleSnapshot

  val resolvedColorArgb: Long
    get() = category?.colorArgb ?: entry.colorSnapshotArgb
}
