package com.shipmaster.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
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
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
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
import com.shipmaster.app.R
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.db.HabitLogEntity
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.domain.color.SubjectColorScale
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.stats.HabitStatsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class DailyCheckInWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = DailyCheckInWidget()
}

class DailyCheckInWidget : GlanceAppWidget() {
  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val app = context.applicationContext as ShipMasterApp
    val todayEpoch = JalaliCalendar.todayEpochDay()

    val (initSettings, initHabits, initLogs) = withContext(Dispatchers.IO) {
      Triple(
        app.preferences.settingsFlow.first(),
        app.database.habitDao().observeActiveHabits().first(),
        app.database.habitLogDao().observeLogsForDay(todayEpoch).first(),
      )
    }

    provideContent {
      val settings by app.preferences.settingsFlow.collectAsState(initial = initSettings)
      val habits by app.database.habitDao().observeActiveHabits().collectAsState(initial = initHabits)
      val logs by app.database.habitLogDao().observeLogsForDay(todayEpoch).collectAsState(initial = initLogs)
      val isPersian = settings.language == AppLanguage.PERSIAN
      val colors = WidgetThemeResolver.resolveGlanceColors(settings)
      val ts = WidgetTypography.fromSize(LocalSize.current)
      val logsMap = logs.associateBy { it.habitId }
      val doneCount = habits.count { h -> (logsMap[h.id]?.actualMinutes ?: 0) >= h.targetMinutes.coerceAtLeast(1) }

      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_TAB, "HABITS")
      }

      GlanceTheme {
        Column(
          modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(26.dp)
            .background(colors.background).padding(horizontal = ts.padHDp.dp, vertical = ts.padVDp.dp),
        ) {
          Row(modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)), verticalAlignment = Alignment.Vertical.CenterVertically) {
            Column(modifier = GlanceModifier.defaultWeight()) {
              Text(if (isPersian) "عادت‌های امروز" else "Today's Habits", style = TextStyle(color = colors.textPrimary, fontSize = ts.title, fontWeight = FontWeight.Bold), maxLines = 1)
              Text(JalaliCalendar.formatShortDate(JalaliCalendar.fromEpochDay(todayEpoch), isPersian), style = TextStyle(color = colors.textMuted, fontSize = ts.meta), maxLines = 1)
            }
            Box(modifier = GlanceModifier.cornerRadius(100.dp).background(colors.surfacePill).padding(horizontal = 10.dp, vertical = 5.dp)) {
              val badge = if (isPersian) "${JalaliCalendar.toPersianDigits(doneCount)}/${JalaliCalendar.toPersianDigits(habits.size)}" else "$doneCount/${habits.size}"
              Text(badge, style = TextStyle(color = colors.textPrimary, fontSize = ts.badge, fontWeight = FontWeight.Bold))
            }
          }

          Spacer(GlanceModifier.height(ts.rowGapDp.dp))

          LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
            items(items = habits, itemId = { it.id }) { habit ->
              val actual = logsMap[habit.id]?.actualMinutes ?: 0
              val target = habit.targetMinutes.coerceAtLeast(1)
              val ratio = HabitStatsCalculator.ratioFor(actual, target)
              val isDone = actual >= target && actual > 0
              val dotColor = ColorProvider(
                day = Color(SubjectColorScale.adaptArgb(habit.colorArgb, false)),
                night = Color(SubjectColorScale.adaptArgb(habit.colorArgb, true)),
              )
              val shadeLight = SubjectColorScale.shadeArgbForRatio(habit.colorArgb, ratio, 0xFFE9E9EE.toInt(), false)
              val shadeDark = SubjectColorScale.shadeArgbForRatio(habit.colorArgb, ratio, 0xFF202024.toInt(), true)
              val checkBg = ColorProvider(day = Color(shadeLight), night = Color(shadeDark))
              val checkInk = ColorProvider(
                day = Color(SubjectColorScale.contrastInkArgb(shadeLight)),
                night = Color(SubjectColorScale.contrastInkArgb(shadeDark)),
              )

              Column(modifier = GlanceModifier.fillMaxWidth()) {
                Row(
                  modifier = GlanceModifier.fillMaxWidth().cornerRadius(14.dp).background(colors.surfacePill)
                    .padding(horizontal = 10.dp, vertical = ts.rowPadVDp.dp),
                  verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                  Box(modifier = GlanceModifier.size(ts.dotSizeDp.dp).cornerRadius(100.dp).background(dotColor)) {}
                  Spacer(GlanceModifier.width(9.dp))
                  Column(modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openIntent))) {
                    Text(habit.name, style = TextStyle(color = colors.textPrimary, fontSize = ts.body, fontWeight = FontWeight.Medium), maxLines = 1)
                    val sub = "${JalaliCalendar.formatMinutesShort(actual, isPersian)} / ${JalaliCalendar.formatMinutesShort(target, isPersian)}"
                    Text(sub, style = TextStyle(color = if (actual > 0) dotColor else colors.textMuted, fontSize = ts.meta), maxLines = 1)
                  }
                  Spacer(GlanceModifier.width(8.dp))
                  Box(
                    modifier = GlanceModifier.size(ts.checkSizeDp.dp).cornerRadius(100.dp).background(checkBg)
                      .clickable(
                        actionRunCallback<ToggleMasterHabitAction>(
                          actionParametersOf(
                            ToggleMasterHabitAction.KEY_HABIT_ID to habit.id,
                            ToggleMasterHabitAction.KEY_TARGET to target,
                          ),
                        ),
                      ),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isDone) {
                      Image(
                        provider = ImageProvider(R.drawable.ic_ui_check),
                        contentDescription = "Done",
                        colorFilter = ColorFilter.tint(checkInk),
                        modifier = GlanceModifier.size((ts.checkSizeDp * 0.58f).dp),
                      )
                    } else if (actual > 0) {
                      val pct = if (isPersian) "${JalaliCalendar.toPersianDigits((ratio * 100).toInt())}٪" else "${(ratio * 100).toInt()}%"
                      Text(pct, style = TextStyle(color = checkInk, fontSize = ts.meta, fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                  }
                }
                Spacer(GlanceModifier.height(ts.rowGapDp.dp))
              }
            }
          }
        }
      }
    }
  }

  override fun onCompositionError(context: Context, glanceId: GlanceId, appWidgetId: Int, throwable: Throwable) {
    val rv = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
      setTextViewText(android.R.id.text1, "ShipMaster Habits")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
  }
}

class ToggleMasterHabitAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val habitId = parameters[KEY_HABIT_ID] ?: return
    val target = (parameters[KEY_TARGET] ?: 30).coerceAtLeast(1)
    val app = context.applicationContext as ShipMasterApp
    val today = JalaliCalendar.todayEpochDay()
    withContext(Dispatchers.IO) {
      val dao = app.database.habitLogDao()
      val existing = dao.getLog(habitId, today)
      if (existing != null && existing.actualMinutes >= target) dao.deleteLog(habitId, today)
      else dao.upsertLog(HabitLogEntity(id = existing?.id ?: 0L, habitId = habitId, epochDay = today, actualMinutes = target, note = existing?.note.orEmpty()))
    }
    WidgetUpdater.refreshAll(context)
  }
  companion object {
    val KEY_HABIT_ID = ActionParameters.Key<Long>("habit_id")
    val KEY_TARGET = ActionParameters.Key<Int>("target_mins")
  }
}
