package com.shipmaster.app.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.shipmaster.app.data.db.ActualBlockDao
import com.shipmaster.app.data.db.ActualBlockEntity
import com.shipmaster.app.data.db.CategoryDao
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.PlanBlockDao
import com.shipmaster.app.data.db.PlanReviewStatus
import com.shipmaster.app.data.db.PlanTargetType
import com.shipmaster.app.data.db.SubTodoDao
import com.shipmaster.app.data.db.TimeEntryDao
import com.shipmaster.app.data.db.TimeEntryEntity
import com.shipmaster.app.data.db.TodoTaskDao
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.data.prefs.PersistedTimerState
import com.shipmaster.app.data.prefs.PreferencesRepository
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ActiveTimerUiState(
  val category: CategoryEntity? = null,
  val todoId: Long? = null,
  val subtodoId: Long? = null,
  val planBlockId: Long? = null,
  val isRunning: Boolean = false,
  val isPaused: Boolean = false,
  val elapsedMs: Long = 0L,
  val sessionWallStartMs: Long = 0L,
  val showFinishSheet: Boolean = false,
) {
  val isActive: Boolean get() = category != null && (isRunning || isPaused || showFinishSheet)
}

/**
 * App-scoped coordinator supporting multiple concurrent subject timers (one per categoryId).
 * Saves completed sessions into TimeEntries AND optionally mirrors them into ShipPlanner's
 * ActualBlockEntity timeline so Plan vs Actual stays seamlessly up to date.
 */
class TimerManager(
  private val context: Context,
  private val prefs: PreferencesRepository,
  private val categoryDao: CategoryDao,
  private val timeEntryDao: TimeEntryDao,
  private val todoDao: TodoTaskDao,
  private val subTodoDao: SubTodoDao,
  private val planBlockDao: PlanBlockDao,
  private val actualBlockDao: ActualBlockDao,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _activeTimers = MutableStateFlow<Map<Long, ActiveTimerUiState>>(emptyMap())
  val activeTimers: StateFlow<Map<Long, ActiveTimerUiState>> = _activeTimers.asStateFlow()

  private val persistedMap = LinkedHashMap<Long, PersistedTimerState>()
  private val activeCategories = LinkedHashMap<Long, CategoryEntity>()
  private var currentLanguage: AppLanguage = AppLanguage.PERSIAN
  private var tickerJob: Job? = null

  init {
    scope.launch {
      currentLanguage = prefs.settingsFlow.first().language
      val savedMap = prefs.timersFlow.first()
      var pruned = false
      for ((catId, state) in savedMap) {
        if (!state.hasActiveSession) {
          pruned = true
          continue
        }
        val cat = categoryDao.getById(catId)
        if (cat == null) {
          pruned = true
          continue
        }
        persistedMap[catId] = state
        activeCategories[catId] = cat
      }
      if (pruned) prefs.saveTimersMap(persistedMap)
      publishState()
      updateTickerAndService()
    }

    scope.launch {
      prefs.settingsFlow.collect { settings ->
        val changed = settings.language != currentLanguage
        currentLanguage = settings.language
        if (changed && hasNotificationWorthyTimer()) {
          syncService(ACTION_SYNC)
        }
      }
    }
  }

  fun currentLanguage(): AppLanguage = currentLanguage

  fun start(
    category: CategoryEntity,
    todoId: Long?,
    subtodoId: Long?,
    planBlockId: Long? = null,
  ) {
    if (persistedMap[category.id]?.hasActiveSession == true) {
      scope.launch { prefs.setSelectedCategoryId(category.id) }
      return
    }
    val now = System.currentTimeMillis()
    activeCategories[category.id] = category
    persistedMap[category.id] = PersistedTimerState(
      categoryId = category.id,
      todoId = todoId,
      subtodoId = subtodoId,
      planBlockId = planBlockId,
      isRunning = true,
      accumulatedMs = 0L,
      lastResumeEpochMs = now,
      sessionWallStartMs = now,
      pendingFinishPrompt = false,
    )
    publishState()
    updateTickerAndService()
    val snapshot = HashMap(persistedMap)
    scope.launch {
      prefs.saveTimersMap(snapshot)
      prefs.setSelectedCategoryId(category.id)
      prefs.setSelectedTarget(todoId, subtodoId)
      WidgetUpdater.refreshAll(context)
    }
  }

  fun updateActiveTarget(categoryId: Long, todoId: Long?, subtodoId: Long?) {
    val existing = persistedMap[categoryId] ?: return
    persistedMap[categoryId] = existing.copy(todoId = todoId, subtodoId = subtodoId)
    publishState()
    val snapshot = HashMap(persistedMap)
    scope.launch { prefs.saveTimersMap(snapshot) }
  }

  fun pause(categoryId: Long) {
    val existing = persistedMap[categoryId] ?: return
    if (!existing.isRunning) return
    val now = System.currentTimeMillis()
    val delta = (now - existing.lastResumeEpochMs).coerceAtLeast(0L)
    persistedMap[categoryId] = existing.copy(
      isRunning = false,
      accumulatedMs = existing.accumulatedMs + delta,
      lastResumeEpochMs = 0L,
    )
    persistPublishAndRefresh()
  }

  fun pauseAll() {
    val now = System.currentTimeMillis()
    var changed = false
    for ((catId, existing) in persistedMap.toMap()) {
      if (existing.isRunning && !existing.pendingFinishPrompt) {
        val delta = (now - existing.lastResumeEpochMs).coerceAtLeast(0L)
        persistedMap[catId] = existing.copy(
          isRunning = false,
          accumulatedMs = existing.accumulatedMs + delta,
          lastResumeEpochMs = 0L,
        )
        changed = true
      }
    }
    if (changed) persistPublishAndRefresh()
  }

  fun resume(categoryId: Long) {
    val existing = persistedMap[categoryId] ?: return
    if (existing.isRunning) return
    persistedMap[categoryId] = existing.copy(
      isRunning = true,
      lastResumeEpochMs = System.currentTimeMillis(),
      pendingFinishPrompt = false,
    )
    persistPublishAndRefresh()
  }

  fun resumeAll() {
    val now = System.currentTimeMillis()
    var changed = false
    for ((catId, existing) in persistedMap.toMap()) {
      if (!existing.isRunning && !existing.pendingFinishPrompt && existing.hasActiveSession) {
        persistedMap[catId] = existing.copy(isRunning = true, lastResumeEpochMs = now)
        changed = true
      }
    }
    if (changed) persistPublishAndRefresh()
  }

  fun requestFinish(categoryId: Long? = null) {
    val targetId = categoryId ?: persistedMap.keys.firstOrNull() ?: return
    val existing = persistedMap[targetId] ?: return
    val now = System.currentTimeMillis()
    val totalAccumulated = if (existing.isRunning) {
      existing.accumulatedMs + (now - existing.lastResumeEpochMs).coerceAtLeast(0L)
    } else {
      existing.accumulatedMs
    }
    persistedMap[targetId] = existing.copy(
      isRunning = false,
      accumulatedMs = totalAccumulated,
      lastResumeEpochMs = 0L,
      pendingFinishPrompt = true,
    )
    persistPublishAndRefresh()
  }

  fun resumeFromFinishSheet(categoryId: Long) {
    if (persistedMap[categoryId] == null) return
    resume(categoryId)
  }

  suspend fun saveFinishedSession(
    categoryId: Long,
    todoId: Long?,
    subtodoId: Long?,
    note: String,
    markTargetDone: Boolean,
    syncToPlannerActual: Boolean,
  ) {
    val category = activeCategories[categoryId] ?: categoryDao.getById(categoryId) ?: return
    val persisted = persistedMap[categoryId] ?: return

    val subWithTask = subtodoId?.let { subTodoDao.getWithTaskById(it) }
    val task = subWithTask?.task ?: todoId?.let { todoDao.getById(it) }
    val sub = subWithTask?.subtodo

    val endMs = System.currentTimeMillis()
    val durationMs = computeElapsedMs(persisted, endMs).coerceAtLeast(1_000L)
    val startMs = if (persisted.sessionWallStartMs > 0L) persisted.sessionWallStartMs else (endMs - durationMs)
    val todayEpoch = JalaliCalendar.toEpochDay(startMs)

    val entryId = timeEntryDao.insert(
      TimeEntryEntity(
        categoryId = category.id,
        startEpochMs = startMs,
        endEpochMs = endMs,
        durationMs = durationMs,
        note = note.trim(),
        todoId = task?.id,
        subtodoId = sub?.id,
        planBlockId = persisted.planBlockId,
        categoryNameSnapshot = category.name,
        taskTitleSnapshot = task?.title.orEmpty(),
        subtodoTitleSnapshot = sub?.title.orEmpty(),
        colorSnapshotArgb = category.colorArgb,
      ),
    )

    if (syncToPlannerActual) {
      val startMin = JalaliCalendar.minuteOfDayFromEpochMs(startMs).coerceIn(0, 1439)
      val durMin = ((durationMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
      val endMin = (startMin + durMin).coerceAtMost(1440)
      val displayTitle = sub?.title ?: task?.title ?: category.name
      val targetType = when {
        sub != null -> PlanTargetType.SUBTODO
        task != null -> PlanTargetType.TODO
        else -> PlanTargetType.STANDALONE
      }
      val linkedPlanId = persisted.planBlockId ?: findMatchingPlanBlock(
        epochDay = todayEpoch,
        startMin = startMin,
        endMin = endMin,
        subtodoId = sub?.id,
        todoId = task?.id,
      )
      actualBlockDao.insert(
        ActualBlockEntity(
          epochDay = todayEpoch,
          startMinuteOfDay = startMin,
          endMinuteOfDay = endMin,
          planBlockId = linkedPlanId,
          timeEntryId = entryId,
          targetType = targetType,
          categoryId = category.id,
          todoId = task?.id,
          subtodoId = sub?.id,
          title = displayTitle,
          note = note.trim(),
          colorArgb = category.colorArgb,
        ),
      )
      if (linkedPlanId != null) {
        val plan = planBlockDao.getById(linkedPlanId)
        if (plan != null && plan.reviewStatus == PlanReviewStatus.UNREVIEWED) {
          val totalLinked = actualBlockDao.getForPlanBlock(linkedPlanId).sumOf { it.durationMinutes }
          val nextStatus = if (totalLinked >= (plan.durationMinutes * 0.85f).toInt()) {
            PlanReviewStatus.DONE
          } else {
            PlanReviewStatus.PARTIAL
          }
          planBlockDao.updateReview(linkedPlanId, nextStatus, plan.reviewNote, endMs)
        }
      }
    }

    if (markTargetDone && task != null) {
      if (sub != null) {
        subTodoDao.setCompleted(sub.id, true, endMs, todayEpoch, endMs)
      } else {
        todoDao.setCompleted(task.id, true, endMs, todayEpoch, endMs)
      }
    }

    discardSession(categoryId)
  }

  private suspend fun findMatchingPlanBlock(
    epochDay: Long,
    startMin: Int,
    endMin: Int,
    subtodoId: Long?,
    todoId: Long?,
  ): Long? {
    val dayPlans = planBlockDao.getForDay(epochDay)
    return dayPlans.firstOrNull { p ->
      val sameTarget = (subtodoId != null && p.subtodoId == subtodoId) ||
        (subtodoId == null && todoId != null && p.todoId == todoId)
      val overlaps = p.startMinuteOfDay < endMin && p.endMinuteOfDay > startMin
      sameTarget && overlaps
    }?.id
  }

  suspend fun discardSession(categoryId: Long) {
    persistedMap.remove(categoryId)
    activeCategories.remove(categoryId)
    publishState()
    updateTickerAndService()
    prefs.saveTimersMap(HashMap(persistedMap))
    WidgetUpdater.refreshAll(context)
  }

  suspend fun refreshCategoryIfMatching(updated: CategoryEntity) {
    if (activeCategories.containsKey(updated.id)) {
      activeCategories[updated.id] = updated
      publishState()
      if (hasNotificationWorthyTimer()) syncService(ACTION_SYNC)
      WidgetUpdater.refreshAll(context)
    }
  }

  suspend fun handleCategoryDeleted(categoryId: Long) {
    if (persistedMap.containsKey(categoryId)) discardSession(categoryId)
  }

  private fun persistPublishAndRefresh() {
    publishState()
    updateTickerAndService()
    val snapshot = HashMap(persistedMap)
    scope.launch {
      prefs.saveTimersMap(snapshot)
      WidgetUpdater.refreshAll(context)
    }
  }

  private fun updateTickerAndService() {
    if (persistedMap.values.any { it.isRunning }) {
      if (tickerJob?.isActive != true) startTicker()
    } else {
      tickerJob?.cancel()
      tickerJob = null
    }
    if (hasNotificationWorthyTimer()) syncService(ACTION_SYNC) else stopService()
  }

  private fun hasNotificationWorthyTimer(): Boolean =
    persistedMap.values.any { it.hasActiveSession && !it.pendingFinishPrompt }

  private fun startTicker() {
    tickerJob?.cancel()
    tickerJob = scope.launch {
      while (persistedMap.values.any { it.isRunning }) {
        publishState()
        delay(500L)
      }
    }
  }

  private fun publishState() {
    val now = System.currentTimeMillis()
    val map = LinkedHashMap<Long, ActiveTimerUiState>()
    for ((catId, state) in persistedMap) {
      val cat = activeCategories[catId] ?: continue
      val elapsed = computeElapsedMs(state, now)
      val active = state.isRunning || elapsed > 0L || state.pendingFinishPrompt
      if (!active) continue
      map[catId] = ActiveTimerUiState(
        category = cat,
        todoId = state.todoId,
        subtodoId = state.subtodoId,
        planBlockId = state.planBlockId,
        isRunning = state.isRunning,
        isPaused = !state.isRunning && !state.pendingFinishPrompt,
        elapsedMs = elapsed,
        sessionWallStartMs = state.sessionWallStartMs,
        showFinishSheet = state.pendingFinishPrompt,
      )
    }
    _activeTimers.value = map
  }

  private fun syncService(action: String) {
    val intent = Intent(context, TimerForegroundService::class.java).apply { this.action = action }
    try {
      ContextCompat.startForegroundService(context, intent)
    } catch (_: Throwable) {
      // Service launch restricted in background state
    }
  }

  private fun stopService() {
    try {
      context.stopService(Intent(context, TimerForegroundService::class.java))
    } catch (_: Throwable) {
      // Already stopped
    }
  }

  companion object {
    const val ACTION_PAUSE = "com.shipmaster.app.action.TIMER_PAUSE"
    const val ACTION_RESUME = "com.shipmaster.app.action.TIMER_RESUME"
    const val ACTION_PAUSE_ALL = "com.shipmaster.app.action.TIMER_PAUSE_ALL"
    const val ACTION_RESUME_ALL = "com.shipmaster.app.action.TIMER_RESUME_ALL"
    const val ACTION_FINISH = "com.shipmaster.app.action.TIMER_FINISH"
    const val ACTION_SYNC = "com.shipmaster.app.action.TIMER_SYNC"
    const val EXTRA_CATEGORY_ID = "extra_timer_category_id"

    fun computeElapsedMs(state: PersistedTimerState, now: Long = System.currentTimeMillis()): Long {
      val running = if (state.isRunning && state.lastResumeEpochMs > 0L) {
        (now - state.lastResumeEpochMs).coerceAtLeast(0L)
      } else {
        0L
      }
      return state.accumulatedMs + running
    }
  }
}
