package com.shipmaster.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "shipmaster_prefs")

enum class AppLanguage {
  PERSIAN,
  ENGLISH,
}

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class ThemeStyle {
  MINIMAL,
  LIQUID_GLASS,
}

enum class TodoViewType {
  TODAY,
  ALL,
  UPCOMING,
  NO_TIME,
  IMPORTANT,
  COMPLETED,
  CATEGORY,
}

enum class TodoSortMode {
  SMART,
  TIME,
  CATEGORY,
  NEWEST,
}

data class UserSettings(
  val language: AppLanguage = AppLanguage.PERSIAN,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val themeStyle: ThemeStyle = ThemeStyle.MINIMAL,
  val homeViewType: TodoViewType = TodoViewType.TODAY,
  val homeCategoryId: Long? = null,
  val homeShowCompleted: Boolean = true,
  val homeSortMode: TodoSortMode = TodoSortMode.SMART,
  val selectedCategoryId: Long? = null,
  val selectedTodoId: Long? = null,
  val selectedSubtodoId: Long? = null,
  val plannerDayStartHour: Int = 6,
  val plannerDayEndHour: Int = 24,
  val autoSyncTimerToActual: Boolean = true,
  val autoSyncHabitPlanToLog: Boolean = true,
  val hasSelectedLanguage: Boolean = false,
  val hasCompletedTutorial: Boolean = false,
)

data class PersistedTimerState(
  val categoryId: Long? = null,
  val todoId: Long? = null,
  val subtodoId: Long? = null,
  val planBlockId: Long? = null,
  val isRunning: Boolean = false,
  val accumulatedMs: Long = 0L,
  val lastResumeEpochMs: Long = 0L,
  val sessionWallStartMs: Long = 0L,
  val pendingFinishPrompt: Boolean = false,
) {
  val hasActiveSession: Boolean
    get() = categoryId != null && (isRunning || accumulatedMs > 0L || pendingFinishPrompt)
}

/**
 * Pure-Kotlin serializer for storing multiple concurrent subject timers (one per categoryId)
 * inside a single DataStore string key without extra JSON dependencies.
 */
object TimerStateCodec {
  fun encode(timers: Map<Long, PersistedTimerState>): String {
    if (timers.isEmpty()) return ""
    return timers.values
      .filter { it.categoryId != null && it.hasActiveSession }
      .joinToString(separator = ";") { s ->
        listOf(
          s.categoryId ?: 0L,
          s.todoId ?: -1L,
          s.subtodoId ?: -1L,
          s.planBlockId ?: -1L,
          if (s.isRunning) 1 else 0,
          s.accumulatedMs.coerceAtLeast(0L),
          s.lastResumeEpochMs.coerceAtLeast(0L),
          s.sessionWallStartMs.coerceAtLeast(0L),
          if (s.pendingFinishPrompt) 1 else 0,
        ).joinToString(",")
      }
  }

  fun decode(raw: String): Map<Long, PersistedTimerState> {
    if (raw.isBlank()) return emptyMap()
    val result = LinkedHashMap<Long, PersistedTimerState>()
    for (entry in raw.split(";")) {
      val parts = entry.split(",")
      if (parts.size != 9) continue
      val categoryId = parts[0].toLongOrNull()?.takeIf { it > 0L } ?: continue
      val todoId = parts[1].toLongOrNull()?.takeIf { it > 0L }
      val subtodoId = parts[2].toLongOrNull()?.takeIf { it > 0L }
      val planBlockId = parts[3].toLongOrNull()?.takeIf { it > 0L }
      val isRunning = parts[4] == "1"
      val accumulatedMs = parts[5].toLongOrNull()?.coerceAtLeast(0L) ?: 0L
      val lastResume = parts[6].toLongOrNull()?.coerceAtLeast(0L) ?: 0L
      val wallStart = parts[7].toLongOrNull()?.coerceAtLeast(0L) ?: 0L
      val pendingFinish = parts[8] == "1"
      val state = PersistedTimerState(
        categoryId = categoryId,
        todoId = todoId,
        subtodoId = subtodoId,
        planBlockId = planBlockId,
        isRunning = isRunning,
        accumulatedMs = accumulatedMs,
        lastResumeEpochMs = lastResume,
        sessionWallStartMs = wallStart,
        pendingFinishPrompt = pendingFinish,
      )
      if (state.hasActiveSession) {
        result[categoryId] = state
      }
    }
    return result
  }
}

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val LANGUAGE = stringPreferencesKey("language")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val THEME_STYLE = stringPreferencesKey("theme_style")
    val HOME_VIEW_TYPE = stringPreferencesKey("home_view_type")
    val HOME_CATEGORY_ID = longPreferencesKey("home_category_id")
    val HOME_SHOW_COMPLETED = booleanPreferencesKey("home_show_completed")
    val HOME_SORT_MODE = stringPreferencesKey("home_sort_mode")
    val SELECTED_CATEGORY_ID = longPreferencesKey("selected_category_id")
    val SELECTED_TODO_ID = longPreferencesKey("selected_todo_id")
    val SELECTED_SUBTODO_ID = longPreferencesKey("selected_subtodo_id")
    val ACTIVE_TIMERS_DATA = stringPreferencesKey("active_timers_data")
    val PLANNER_DAY_START_HOUR = intPreferencesKey("planner_day_start_hour")
    val PLANNER_DAY_END_HOUR = intPreferencesKey("planner_day_end_hour")
    val AUTO_SYNC_TIMER_ACTUAL = booleanPreferencesKey("auto_sync_timer_actual")
    val AUTO_SYNC_HABIT_PLAN_LOG = booleanPreferencesKey("auto_sync_habit_plan_log")
    val HAS_SELECTED_LANGUAGE = booleanPreferencesKey("has_selected_language")
    val HAS_COMPLETED_TUTORIAL = booleanPreferencesKey("has_completed_tutorial")
  }

  val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
    val rawCatId = prefs[Keys.HOME_CATEGORY_ID] ?: -1L
    val viewType = enumOrDefault(prefs[Keys.HOME_VIEW_TYPE], TodoViewType.TODAY)
    val startH = (prefs[Keys.PLANNER_DAY_START_HOUR] ?: 6).coerceIn(0, 12)
    val endH = (prefs[Keys.PLANNER_DAY_END_HOUR] ?: 24).coerceIn(startH + 4, 24)
    UserSettings(
      language = enumOrDefault(prefs[Keys.LANGUAGE], AppLanguage.PERSIAN),
      themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
      themeStyle = enumOrDefault(prefs[Keys.THEME_STYLE], ThemeStyle.MINIMAL),
      homeViewType = if (viewType == TodoViewType.CATEGORY && rawCatId <= 0L) TodoViewType.TODAY else viewType,
      homeCategoryId = rawCatId.takeIf { it > 0L },
      homeShowCompleted = prefs[Keys.HOME_SHOW_COMPLETED] ?: true,
      homeSortMode = enumOrDefault(prefs[Keys.HOME_SORT_MODE], TodoSortMode.SMART),
      selectedCategoryId = prefs[Keys.SELECTED_CATEGORY_ID],
      selectedTodoId = prefs[Keys.SELECTED_TODO_ID],
      selectedSubtodoId = prefs[Keys.SELECTED_SUBTODO_ID],
      plannerDayStartHour = startH,
      plannerDayEndHour = endH,
      autoSyncTimerToActual = prefs[Keys.AUTO_SYNC_TIMER_ACTUAL] ?: true,
      autoSyncHabitPlanToLog = prefs[Keys.AUTO_SYNC_HABIT_PLAN_LOG] ?: true,
      hasSelectedLanguage = prefs[Keys.HAS_SELECTED_LANGUAGE] ?: false,
      hasCompletedTutorial = prefs[Keys.HAS_COMPLETED_TUTORIAL] ?: false,
    )
  }

  val timersFlow: Flow<Map<Long, PersistedTimerState>> = context.dataStore.data.map { prefs ->
    TimerStateCodec.decode(prefs[Keys.ACTIVE_TIMERS_DATA].orEmpty())
  }

  suspend fun getTimersMap(): Map<Long, PersistedTimerState> = timersFlow.first()

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit {
      it[Keys.LANGUAGE] = language.name
      it[Keys.HAS_SELECTED_LANGUAGE] = true
    }
  }

  suspend fun completeLanguageSelection(language: AppLanguage) {
    setLanguage(language)
  }

  suspend fun setHasCompletedTutorial(completed: Boolean) {
    context.dataStore.edit { it[Keys.HAS_COMPLETED_TUTORIAL] = completed }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setThemeStyle(style: ThemeStyle) {
    context.dataStore.edit { it[Keys.THEME_STYLE] = style.name }
  }

  suspend fun setHomeView(viewType: TodoViewType, categoryId: Long? = null) {
    context.dataStore.edit { prefs ->
      prefs[Keys.HOME_VIEW_TYPE] = viewType.name
      if (viewType == TodoViewType.CATEGORY && categoryId != null && categoryId > 0L) {
        prefs[Keys.HOME_CATEGORY_ID] = categoryId
      } else {
        prefs[Keys.HOME_CATEGORY_ID] = -1L
      }
    }
  }

  suspend fun setHomeShowCompleted(show: Boolean) {
    context.dataStore.edit { it[Keys.HOME_SHOW_COMPLETED] = show }
  }

  suspend fun setHomeSortMode(mode: TodoSortMode) {
    context.dataStore.edit { it[Keys.HOME_SORT_MODE] = mode.name }
  }

  suspend fun setSelectedCategoryId(categoryId: Long?) {
    context.dataStore.edit { prefs ->
      if (categoryId == null) prefs.remove(Keys.SELECTED_CATEGORY_ID)
      else prefs[Keys.SELECTED_CATEGORY_ID] = categoryId
      prefs.remove(Keys.SELECTED_TODO_ID)
      prefs.remove(Keys.SELECTED_SUBTODO_ID)
    }
  }

  suspend fun setSelectedTarget(todoId: Long?, subtodoId: Long?) {
    context.dataStore.edit { prefs ->
      if (todoId == null) prefs.remove(Keys.SELECTED_TODO_ID)
      else prefs[Keys.SELECTED_TODO_ID] = todoId
      if (subtodoId == null) prefs.remove(Keys.SELECTED_SUBTODO_ID)
      else prefs[Keys.SELECTED_SUBTODO_ID] = subtodoId
    }
  }

  suspend fun setPlannerHours(startHour: Int, endHour: Int) {
    val s = startHour.coerceIn(0, 12)
    val e = endHour.coerceIn(s + 4, 24)
    context.dataStore.edit { prefs ->
      prefs[Keys.PLANNER_DAY_START_HOUR] = s
      prefs[Keys.PLANNER_DAY_END_HOUR] = e
    }
  }

  suspend fun setAutoSyncTimerToActual(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_SYNC_TIMER_ACTUAL] = enabled }
  }

  suspend fun setAutoSyncHabitPlanToLog(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_SYNC_HABIT_PLAN_LOG] = enabled }
  }

  suspend fun saveTimersMap(timers: Map<Long, PersistedTimerState>) {
    context.dataStore.edit { it[Keys.ACTIVE_TIMERS_DATA] = TimerStateCodec.encode(timers) }
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
    if (raw.isNullOrBlank()) return fallback
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
  }
}
