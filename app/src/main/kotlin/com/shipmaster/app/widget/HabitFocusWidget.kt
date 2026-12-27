package com.shipmaster.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.shipmaster.app.MainActivity
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.db.HabitLogEntity
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.data.prefs.ThemeMode
import com.shipmaster.app.domain.color.SubjectColorScale
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.stats.HabitStatsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class HabitFocusWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = HabitFocusWidget()
}

class HabitFocusWidget : GlanceAppWidget() {
  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val app = context.applicationContext as ShipMasterApp
    val todayEpoch = JalaliCalendar.todayEpochDay()
    val (initSettings, initHabits, initLogs) = withContext(Dispatchers.IO) {
      Triple(
        app.preferences.settingsFlow.first(),
        app.database.habitDao().observeActiveHabits().first(),
        app.database.habitLogDao().observeLogsBetween(todayEpoch - 60L, todayEpoch).first(),
      )
    }
    var ringKey: Key? = null
    var ringBmp: Bitmap? = null

    provideContent {
      val prefs = currentState<Preferences>()
      val configuredId = prefs[KEY_HABIT_ID] ?: -1L
      val settings by app.preferences.settingsFlow.collectAsState(initial = initSettings)
      val habits by app.database.habitDao().observeActiveHabits().collectAsState(initial = initHabits)
      val logs by app.database.habitLogDao().observeLogsBetween(todayEpoch - 60L, todayEpoch).collectAsState(initial = initLogs)

      val habit = habits.firstOrNull { it.id == configuredId } ?: habits.firstOrNull()
      val isSystemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
      val isPersian = settings.language == AppLanguage.PERSIAN
      val colors = WidgetThemeResolver.resolveGlanceColors(settings)
      val concrete = WidgetThemeResolver.resolveConcretePalette(settings, isSystemDark)
      val size = LocalSize.current
      val ts = WidgetTypography.fromSize(size)

      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_TAB, "HABITS")
      }

      GlanceTheme {
        if (habit == null) {
          Box(modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(24.dp).background(colors.background).clickable(actionStartActivity(openIntent)).padding(14.dp), contentAlignment = Alignment.Center) {
            Text(if (isPersian) "عادتی بسازید" else "Add a habit", style = TextStyle(color = colors.textMuted, fontSize = ts.body))
          }
          return@GlanceTheme
        }

        val hLogs = logs.filter { it.habitId == habit.id }.associateBy { it.epochDay }
        val actual = hLogs[todayEpoch]?.actualMinutes ?: 0
        val target = habit.targetMinutes.coerceAtLeast(1)
        val ratio = HabitStatsCalculator.ratioFor(actual, target)
        val streak = HabitStatsCalculator.computeCurrentStreak(hLogs.mapValues { it.value.actualMinutes }, target, todayEpoch)
        val pctLabel = if (isPersian) "${JalaliCalendar.toPersianDigits((ratio * 100).toInt())}٪" else "${(ratio * 100).toInt()}%"

        val ringSizeDp = (minOf(size.width.value, size.height.value) * 0.44f).toInt().coerceIn(58, 128)
        val k = Key(habit.id, habit.colorArgb, ratio, ringSizeDp, settings.themeMode, isSystemDark, isPersian)
        val bmp = if (ringBmp == null || ringKey != k) {
          WidgetHeatmapRenderer.renderFocusRing(context, habit.colorArgb, ratio, pctLabel, concrete, ringSizeDp).also { ringBmp = it; ringKey = k }
        } else ringBmp!!

        val accent = ColorProvider(day = Color(SubjectColorScale.adaptArgb(habit.colorArgb, false)), night = Color(SubjectColorScale.adaptArgb(habit.colorArgb, true)))
        val onAccent = ColorProvider(
          day = Color(SubjectColorScale.contrastInkArgb(SubjectColorScale.adaptArgb(habit.colorArgb, false))),
          night = Color(SubjectColorScale.contrastInkArgb(SubjectColorScale.adaptArgb(habit.colorArgb, true))),
        )

        Column(
          modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(26.dp)
            .background(colors.background).padding(horizontal = ts.padHDp.dp, vertical = ts.padVDp.dp),
          horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
          verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
          Row(modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)), verticalAlignment = Alignment.Vertical.CenterVertically) {
            Image(provider = ImageProvider(bmp), contentDescription = habit.name, contentScale = ContentScale.Fit, modifier = GlanceModifier.size(ringSizeDp.dp))
            Spacer(GlanceModifier.width(10.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
              Text(habit.name, style = TextStyle(color = colors.textPrimary, fontSize = ts.title, fontWeight = FontWeight.Bold), maxLines = 1)
              val info = "${JalaliCalendar.formatMinutesShort(actual, isPersian)}/${JalaliCalendar.formatMinutesShort(target, isPersian)}"
              Text(info, style = TextStyle(color = accent, fontSize = ts.body, fontWeight = FontWeight.Bold), maxLines = 1)
              if (streak > 0) {
                val sText = if (isPersian) "زنجیره: ${JalaliCalendar.toPersianDigits(streak)} روز" else "$streak day streak"
                Text(sText, style = TextStyle(color = colors.textMuted, fontSize = ts.meta), maxLines = 1)
              }
            }
          }

          Spacer(GlanceModifier.height(10.dp))

          Row(modifier = GlanceModifier.fillMaxWidth()) {
            Box(
              modifier = GlanceModifier.defaultWeight().height((ts.checkSizeDp + 6).dp).cornerRadius(100.dp).background(colors.surfacePill)
                .clickable(actionRunCallback<AddMasterHabitMinutesAction>(actionParametersOf(AddMasterHabitMinutesAction.KEY_HABIT_ID to habit.id, AddMasterHabitMinutesAction.KEY_DELTA to 10))),
              contentAlignment = Alignment.Center,
            ) {
              Text(if (isPersian) "+۱۰ دقیقه" else "+10m", style = TextStyle(color = colors.textPrimary, fontSize = ts.badge, fontWeight = FontWeight.Bold))
            }
            Spacer(GlanceModifier.width(8.dp))
            Box(
              modifier = GlanceModifier.defaultWeight().height((ts.checkSizeDp + 6).dp).cornerRadius(100.dp).background(accent)
                .clickable(actionRunCallback<ToggleMasterHabitAction>(actionParametersOf(ToggleMasterHabitAction.KEY_HABIT_ID to habit.id, ToggleMasterHabitAction.KEY_TARGET to target))),
              contentAlignment = Alignment.Center,
            ) {
              Text(if (actual >= target) (if (isPersian) "انجام ✓" else "Done ✓") else (if (isPersian) "کامل" else "Complete"), style = TextStyle(color = onAccent, fontSize = ts.badge, fontWeight = FontWeight.Bold))
            }
          }
        }
      }
    }
  }

  override fun onCompositionError(context: Context, glanceId: GlanceId, appWidgetId: Int, throwable: Throwable) {
    val rv = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
      setTextViewText(android.R.id.text1, "ShipMaster Focus")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
  }

  private data class Key(val id: Long, val color: Long, val ratio: Float, val sz: Int, val theme: ThemeMode, val dark: Boolean, val fa: Boolean)
  companion object { val KEY_HABIT_ID = longPreferencesKey("habit_id") }
}

class AddMasterHabitMinutesAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val habitId = parameters[KEY_HABIT_ID] ?: return
    val delta = parameters[KEY_DELTA] ?: 10
    val app = context.applicationContext as ShipMasterApp
    val today = JalaliCalendar.todayEpochDay()
    withContext(Dispatchers.IO) {
      val dao = app.database.habitLogDao()
      val existing = dao.getLog(habitId, today)
      dao.upsertLog(HabitLogEntity(id = existing?.id ?: 0L, habitId = habitId, epochDay = today, actualMinutes = ((existing?.actualMinutes ?: 0) + delta).coerceIn(1, 1440), note = existing?.note.orEmpty()))
    }
    WidgetUpdater.refreshAll(context)
  }
  companion object {
    val KEY_HABIT_ID = ActionParameters.Key<Long>("habit_id")
    val KEY_DELTA = ActionParameters.Key<Int>("delta")
  }
}
