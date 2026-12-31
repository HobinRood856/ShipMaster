package com.shipmaster.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
  @Query("SELECT * FROM categories WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
  fun observeActiveCategories(): Flow<List<CategoryEntity>>

  @Query("SELECT * FROM categories ORDER BY isArchived ASC, sortOrder ASC, id ASC")
  fun observeAllCategories(): Flow<List<CategoryEntity>>

  @Query("SELECT * FROM categories WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
  suspend fun getActiveCategories(): List<CategoryEntity>

  @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): CategoryEntity?

  @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM categories")
  suspend fun maxSortOrder(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(category: CategoryEntity): Long

  @Update
  suspend fun update(category: CategoryEntity)

  @Update
  suspend fun updateAll(categories: List<CategoryEntity>)

  @Query("UPDATE categories SET isArchived = :archived WHERE id = :id")
  suspend fun setArchived(id: Long, archived: Boolean)

  @Query("DELETE FROM categories WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface TodoTaskDao {
  @Transaction
  @Query("SELECT * FROM todos ORDER BY isCompleted ASC, sortOrder ASC, id DESC")
  fun observeAllTodosWithDetails(): Flow<List<TodoWithDetails>>

  @Query("SELECT * FROM todos ORDER BY isCompleted ASC, sortOrder ASC, id DESC")
  fun observeAllTodos(): Flow<List<TodoTaskEntity>>

  @Query("SELECT * FROM todos WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): TodoTaskEntity?

  @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM todos")
  suspend fun maxSortOrder(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(todo: TodoTaskEntity): Long

  @Update
  suspend fun update(todo: TodoTaskEntity)

  @Query(
    """
    UPDATE todos
    SET isCompleted = :isCompleted,
        completedAt = :completedAt,
        completedEpochDay = :completedEpochDay,
        updatedAt = :updatedAt
    WHERE id = :id
    """,
  )
  suspend fun setCompleted(
    id: Long,
    isCompleted: Boolean,
    completedAt: Long?,
    completedEpochDay: Long?,
    updatedAt: Long,
  )

  @Query("DELETE FROM todos WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM todos WHERE categoryId = :categoryId AND isCompleted = 1")
  suspend fun clearCompletedInCategory(categoryId: Long)

  @Query("DELETE FROM todos WHERE isCompleted = 1")
  suspend fun clearAllCompleted()

  @Query("SELECT id FROM todos WHERE isCompleted = 1")
  suspend fun getCompletedIds(): List<Long>

  @Query(
    """
    SELECT * FROM todos
    WHERE isCompleted = 0
      AND reminderEnabled = 1
      AND dueEpochDay IS NOT NULL
      AND dueMinuteOfDay IS NOT NULL
    """,
  )
  suspend fun getPendingReminderTodos(): List<TodoTaskEntity>
}

@Dao
interface SubTodoDao {
  @Query("SELECT * FROM subtodos ORDER BY isCompleted ASC, sortOrder ASC, id ASC")
  fun observeAllSubTodos(): Flow<List<SubTodoEntity>>

  @Query("SELECT * FROM subtodos WHERE todoId = :todoId ORDER BY isCompleted ASC, sortOrder ASC, id ASC")
  fun observeForTodo(todoId: Long): Flow<List<SubTodoEntity>>

  @Query("SELECT * FROM subtodos WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): SubTodoEntity?

  @Transaction
  @Query("SELECT * FROM subtodos WHERE id = :id LIMIT 1")
  suspend fun getWithTaskById(id: Long): SubTodoWithTask?

  @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM subtodos WHERE todoId = :todoId")
  suspend fun maxSortOrder(todoId: Long): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(subtodo: SubTodoEntity): Long

  @Update
  suspend fun update(subtodo: SubTodoEntity)

  @Query(
    """
    UPDATE subtodos
    SET isCompleted = :isCompleted,
        completedAt = :completedAt,
        completedEpochDay = :completedEpochDay,
        updatedAt = :updatedAt
    WHERE id = :id
    """,
  )
  suspend fun setCompleted(
    id: Long,
    isCompleted: Boolean,
    completedAt: Long?,
    completedEpochDay: Long?,
    updatedAt: Long,
  )

  @Query("DELETE FROM subtodos WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface TimeEntryDao {
  @Transaction
  @Query(
    """
    SELECT * FROM time_entries
    WHERE startEpochMs >= :startMs AND startEpochMs < :endMs
    ORDER BY startEpochMs DESC
    """,
  )
  fun observeEntriesBetween(startMs: Long, endMs: Long): Flow<List<TimeEntryWithDetails>>

  @Query("SELECT * FROM time_entries ORDER BY startEpochMs DESC")
  fun observeAllEntriesRaw(): Flow<List<TimeEntryEntity>>

  @Transaction
  @Query("SELECT * FROM time_entries ORDER BY startEpochMs ASC")
  suspend fun getAllEntriesChronological(): List<TimeEntryWithDetails>

  @Transaction
  @Query(
    """
    SELECT * FROM time_entries
    WHERE startEpochMs >= :startMs AND startEpochMs < :endMs
    ORDER BY startEpochMs ASC
    """,
  )
  suspend fun getEntriesBetweenChronological(startMs: Long, endMs: Long): List<TimeEntryWithDetails>

  @Query("SELECT * FROM time_entries WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): TimeEntryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entry: TimeEntryEntity): Long

  @Update
  suspend fun update(entry: TimeEntryEntity)

  @Query("DELETE FROM time_entries WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface HabitDao {
  @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
  fun observeActiveHabits(): Flow<List<HabitEntity>>

  @Query("SELECT * FROM habits ORDER BY isArchived ASC, sortOrder ASC, id ASC")
  fun observeAllHabits(): Flow<List<HabitEntity>>

  @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
  suspend fun getActiveHabits(): List<HabitEntity>

  @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
  suspend fun getHabitById(id: Long): HabitEntity?

  @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM habits")
  suspend fun nextSortOrder(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHabit(habit: HabitEntity): Long

  @Update
  suspend fun updateHabit(habit: HabitEntity)

  @Update
  suspend fun updateAll(habits: List<HabitEntity>)

  @Query("UPDATE habits SET isArchived = :archived WHERE id = :id")
  suspend fun setArchived(id: Long, archived: Boolean)

  @Query("DELETE FROM habits WHERE id = :id")
  suspend fun deleteHabit(id: Long)
}

@Dao
interface HabitLogDao {
  @Query("SELECT * FROM habit_logs WHERE epochDay = :epochDay")
  fun observeLogsForDay(epochDay: Long): Flow<List<HabitLogEntity>>

  @Query("SELECT * FROM habit_logs WHERE epochDay BETWEEN :startDay AND :endDay")
  fun observeLogsBetween(startDay: Long, endDay: Long): Flow<List<HabitLogEntity>>

  @Query("SELECT * FROM habit_logs")
  fun observeAllLogs(): Flow<List<HabitLogEntity>>

  @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay LIMIT 1")
  suspend fun getLog(habitId: Long, epochDay: Long): HabitLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLog(log: HabitLogEntity): Long

  @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
  suspend fun deleteLog(habitId: Long, epochDay: Long)
}

@Dao
interface PlanBlockDao {
  @Query("SELECT * FROM plan_blocks WHERE epochDay = :epochDay ORDER BY startMinuteOfDay ASC, id ASC")
  fun observeForDay(epochDay: Long): Flow<List<PlanBlockEntity>>

  @Query("SELECT * FROM plan_blocks WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY epochDay ASC, startMinuteOfDay ASC, id ASC")
  fun observeBetween(startDay: Long, endDay: Long): Flow<List<PlanBlockEntity>>

  @Query("SELECT * FROM plan_blocks ORDER BY epochDay ASC, startMinuteOfDay ASC")
  fun observeAll(): Flow<List<PlanBlockEntity>>

  @Query("SELECT * FROM plan_blocks WHERE epochDay = :epochDay ORDER BY startMinuteOfDay ASC")
  suspend fun getForDay(epochDay: Long): List<PlanBlockEntity>

  @Query("SELECT * FROM plan_blocks WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): PlanBlockEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(block: PlanBlockEntity): Long

  @Update
  suspend fun update(block: PlanBlockEntity)

  @Query("UPDATE plan_blocks SET reviewStatus = :status, reviewNote = :note, updatedAt = :updatedAt WHERE id = :id")
  suspend fun updateReview(id: Long, status: PlanReviewStatus, note: String, updatedAt: Long)

  @Query("DELETE FROM plan_blocks WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface ActualBlockDao {
  @Query("SELECT * FROM actual_blocks WHERE epochDay = :epochDay ORDER BY startMinuteOfDay ASC, id ASC")
  fun observeForDay(epochDay: Long): Flow<List<ActualBlockEntity>>

  @Query("SELECT * FROM actual_blocks WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY epochDay ASC, startMinuteOfDay ASC, id ASC")
  fun observeBetween(startDay: Long, endDay: Long): Flow<List<ActualBlockEntity>>

  @Query("SELECT * FROM actual_blocks ORDER BY epochDay ASC, startMinuteOfDay ASC")
  fun observeAll(): Flow<List<ActualBlockEntity>>

  @Query("SELECT * FROM actual_blocks WHERE planBlockId = :planBlockId ORDER BY startMinuteOfDay ASC")
  suspend fun getForPlanBlock(planBlockId: Long): List<ActualBlockEntity>

  @Query("SELECT * FROM actual_blocks WHERE timeEntryId = :timeEntryId LIMIT 1")
  suspend fun getByTimeEntryId(timeEntryId: Long): ActualBlockEntity?

  @Query("SELECT * FROM actual_blocks WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): ActualBlockEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(block: ActualBlockEntity): Long

  @Update
  suspend fun update(block: ActualBlockEntity)

  @Query("DELETE FROM actual_blocks WHERE planBlockId = :planBlockId")
  suspend fun deleteByPlanBlockId(planBlockId: Long)

  @Query("DELETE FROM actual_blocks WHERE timeEntryId = :timeEntryId")
  suspend fun deleteByTimeEntryId(timeEntryId: Long)

  @Query("DELETE FROM actual_blocks WHERE id = :id")
  suspend fun deleteById(id: Long)
}
