package com.shipmaster.app.ui.habits

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.HabitEntity
import com.shipmaster.app.data.db.HabitLogEntity
import com.shipmaster.app.data.db.SubjectLogoType
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.stats.HabitStatsCalculator
import com.shipmaster.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayHabitItem(
  val habit: HabitEntity,
  val actualMinutes: Int,
  val ratio: Float,
  val isDone: Boolean,
  val note: String,
  val streak: Int,
  val bestStreak: Int,
)

data class HabitsUiState(
  val todayEpochDay: Long = JalaliCalendar.todayEpochDay(),
  val items: List<TodayHabitItem> = emptyList(),
  val allHabits: List<HabitEntity> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val doneCount: Int = 0,
  val overallProgress: Float = 0f,
)

class HabitsViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as ShipMasterApp
  private val db = app.database

  private val todayDay = MutableStateFlow(JalaliCalendar.todayEpochDay())

  val uiState: StateFlow<HabitsUiState> = combine(
    todayDay,
    db.habitDao().observeAllHabits(),
    db.habitLogDao().observeAllLogs(),
    db.categoryDao().observeActiveCategories(),
  ) { today, allHabits, allLogs, cats ->
    val active = allHabits.filter { !it.isArchived }
    val lookup = HabitStatsCalculator.buildLogLookup(allLogs)
    val items = active.map { habit ->
      val logsByDay = lookup[habit.id].orEmpty()
      val minsByDay = logsByDay.mapValues { it.value.actualMinutes }
      val todayLog = logsByDay[today]
      val actual = todayLog?.actualMinutes ?: 0
      val target = habit.targetMinutes.coerceAtLeast(1)
      TodayHabitItem(
        habit = habit,
        actualMinutes = actual,
        ratio = HabitStatsCalculator.ratioFor(actual, target),
        isDone = actual >= target && actual > 0,
        note = todayLog?.note.orEmpty(),
        streak = HabitStatsCalculator.computeCurrentStreak(minsByDay, target, today),
        bestStreak = HabitStatsCalculator.computeBestStreak(minsByDay, target),
      )
    }
    HabitsUiState(
      todayEpochDay = today,
      items = items,
      allHabits = allHabits,
      categories = cats,
      doneCount = items.count { it.isDone },
      overallProgress = HabitStatsCalculator.overallDayRatio(today, active, lookup),
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HabitsUiState())

  fun refreshToday() {
    todayDay.value = JalaliCalendar.todayEpochDay()
  }

  fun logToday(habitId: Long, actualMinutes: Int, note: String) {
    viewModelScope.launch(Dispatchers.IO) {
      val today = JalaliCalendar.todayEpochDay()
      if (actualMinutes <= 0) {
        db.habitLogDao().deleteLog(habitId, today)
      } else {
        val existing = db.habitLogDao().getLog(habitId, today)
        db.habitLogDao().upsertLog(
          HabitLogEntity(
            id = existing?.id ?: 0L,
            habitId = habitId,
            epochDay = today,
            actualMinutes = actualMinutes.coerceIn(1, 1440),
            note = note.trim(),
            updatedAt = System.currentTimeMillis(),
          ),
        )
      }
      WidgetUpdater.refreshAll(app)
    }
  }

  fun addHabit(
    name: String,
    colorArgb: Long,
    logoType: SubjectLogoType,
    iconKey: String?,
    imagePath: String?,
    targetMinutes: Int,
    categoryId: Long?,
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      val order = db.habitDao().nextSortOrder()
      db.habitDao().insertHabit(
        HabitEntity(
          name = name,
          colorArgb = colorArgb,
          logoType = logoType,
          iconKey = iconKey,
          imagePath = imagePath,
          targetMinutes = targetMinutes.coerceAtLeast(1),
          categoryId = categoryId,
          sortOrder = order,
        ),
      )
      WidgetUpdater.refreshAll(app)
    }
  }

  fun updateHabit(
    existing: HabitEntity,
    name: String,
    colorArgb: Long,
    logoType: SubjectLogoType,
    iconKey: String?,
    imagePath: String?,
    targetMinutes: Int,
    categoryId: Long?,
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      db.habitDao().updateHabit(
        existing.copy(
          name = name,
          colorArgb = colorArgb,
          logoType = logoType,
          iconKey = iconKey,
          imagePath = imagePath,
          targetMinutes = targetMinutes.coerceAtLeast(1),
          categoryId = categoryId,
        ),
      )
      WidgetUpdater.refreshAll(app)
    }
  }

  fun toggleArchived(habit: HabitEntity) {
    viewModelScope.launch(Dispatchers.IO) {
      db.habitDao().setArchived(habit.id, !habit.isArchived)
      WidgetUpdater.refreshAll(app)
    }
  }

  fun deleteHabit(id: Long) {
    viewModelScope.launch(Dispatchers.IO) {
      db.habitDao().deleteHabit(id)
      WidgetUpdater.refreshAll(app)
    }
  }
}
