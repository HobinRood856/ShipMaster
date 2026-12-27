package com.shipmaster.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.shipmaster.app.MainActivity
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.data.prefs.ThemeMode
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.stats.HabitStatsCalculator
import com.shipmaster.app.domain.stats.TodoStatsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class WeeklyReportWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = WeeklyReportWidget()
}

class WeeklyReportWidget : GlanceAppWidget() {
  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val app = context.applicationContext as ShipMasterApp
    val today = JalaliCalendar.today()
    val todayEpoch = today.toEpochDay()
    val weekRange = JalaliCalendar.weekEpochDayRange(today)

    val (initSettings, initHabits, initLogs, initCats, initTodos) = withContext(Dispatchers.IO) {
      Snapshot(
        app.preferences.settingsFlow.first(),
        app.database.habitDao().observeActiveHabits().first(),
        app.database.habitLogDao().observeLogsBetween(weekRange.first, weekRange.last).first(),
        app.database.categoryDao().observeActiveCategories().first(),
        app.database.todoDao().observeAllTodos().first(),
      )
    }

    var cachedKey: RenderKey? = null
    var cachedBmp: Bitmap? = null

    provideContent {
      val prefs = currentState<Preferences>()
      val source = prefs[KEY_SOURCE] ?: "HABITS"
      val settings by app.preferences.settingsFlow.collectAsState(initial = initSettings)
      val habits by app.database.habitDao().observeActiveHabits().collectAsState(initial = initHabits)
      val logs by app.database.habitLogDao().observeLogsBetween(weekRange.first, weekRange.last).collectAsState(initial = initLogs)
      val categories by app.database.categoryDao().observeActiveCategories().collectAsState(initial = initCats)
      val todos by app.database.todoDao().observeAllTodos().collectAsState(initial = initTodos)

      val isSystemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
      val isPersian = settings.language == AppLanguage.PERSIAN
      val colors = WidgetThemeResolver.resolveGlanceColors(settings)
      val concrete = WidgetThemeResolver.resolveConcretePalette(settings, isSystemDark)
      val size = LocalSize.current
      val ts = WidgetTypography.fromSize(size)
      val wDp = (size.width.value.toInt() - ts.padHDp * 2).coerceIn(110, 480)
      val hDp = (size.height.value.toInt() - 62).coerceIn(80, 360)

      val rows = if (source == "TODOS") {
        val cells = TodoStatsCalculator.buildMatrixCells(categories, todos, weekRange)
        categories.map { c -> WidgetMatrixRowData(c.name, c.colorArgb, cells[c.id].orEmpty().map { it.ratio }, emptyList()) }
      } else {
        val lookup = HabitStatsCalculator.buildLogLookup(logs)
        habits.map { h ->
          val bd = HabitStatsCalculator.buildHabitBreakdown(h, weekRange, lookup[h.id].orEmpty(), todayEpoch)
          WidgetMatrixRowData(h.name, h.colorArgb, bd.cells.map { it.rawRatio }, emptyList())
        }
      }

      val key = RenderKey(source, rows.hashCode(), wDp, hDp, settings.themeMode, settings.language, isSystemDark)
      val bmp = if (cachedBmp == null || cachedKey != key) {
        WidgetHeatmapRenderer.renderWeeklyMatrix(
          context, rows, weekRange, todayEpoch, concrete, isPersian, wDp, hDp,
          emptyText = if (isPersian) "هنوز داده‌ای ثبت نشده" else "No data yet",
        ).also { cachedBmp = it; cachedKey = key }
      } else cachedBmp!!

      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_REPORT_TAB, if (source == "TODOS") "TASKS" else "HABITS")
        putExtra(MainActivity.EXTRA_REPORT_PERIOD, "WEEKLY")
      }

      GlanceTheme {
        Column(
          modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(26.dp)
            .background(colors.background).clickable(actionStartActivity(openIntent))
            .padding(horizontal = ts.padHDp.dp, vertical = ts.padVDp.dp),
        ) {
          Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
            Text(
              text = if (isPersian) (if (source == "TODOS") "کارهای هفته" else "عادت‌های هفته") else (if (source == "TODOS") "Weekly Tasks" else "Weekly Habits"),
              style = TextStyle(color = colors.textPrimary, fontSize = ts.title, fontWeight = FontWeight.Bold),
              modifier = GlanceModifier.defaultWeight(),
              maxLines = 1,
            )
            Text(
              text = JalaliCalendar.formatWeekRange(today, isPersian),
              style = TextStyle(color = colors.textMuted, fontSize = ts.meta),
              maxLines = 1,
            )
          }
          Spacer(GlanceModifier.height(8.dp))
          Image(provider = ImageProvider(bmp), contentDescription = "Weekly report", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxWidth().defaultWeight())
        }
      }
    }
  }

  override fun onCompositionError(context: Context, glanceId: GlanceId, appWidgetId: Int, throwable: Throwable) {
    val rv = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
      setTextViewText(android.R.id.text1, "ShipMaster Weekly")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
  }

  private data class Snapshot(
    val settings: com.shipmaster.app.data.prefs.UserSettings,
    val habits: List<com.shipmaster.app.data.db.HabitEntity>,
    val logs: List<com.shipmaster.app.data.db.HabitLogEntity>,
    val cats: List<com.shipmaster.app.data.db.CategoryEntity>,
    val todos: List<com.shipmaster.app.data.db.TodoTaskEntity>,
  )
  private data class RenderKey(val src: String, val sig: Int, val w: Int, val h: Int, val t: ThemeMode, val l: AppLanguage, val d: Boolean)
  companion object { val KEY_SOURCE = stringPreferencesKey("report_source") }
}
