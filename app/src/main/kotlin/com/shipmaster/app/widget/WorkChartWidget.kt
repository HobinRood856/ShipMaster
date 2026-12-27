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
import com.shipmaster.app.ui.i18n.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class WorkChartWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = WorkChartWidget()
}

class WorkChartWidget : GlanceAppWidget() {
  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val app = context.applicationContext as ShipMasterApp
    val today = JalaliCalendar.today()
    val weekRange = JalaliCalendar.weekEpochDayRange(today)
    val (startMs, endMs) = JalaliCalendar.epochRangeToMillis(weekRange)

    val (initSettings, initEntries) = withContext(Dispatchers.IO) {
      app.preferences.settingsFlow.first() to app.database.timeEntryDao().observeEntriesBetween(startMs, endMs).first()
    }

    var cachedKey: Key? = null
    var cachedBmp: Bitmap? = null

    provideContent {
      val settings by app.preferences.settingsFlow.collectAsState(initial = initSettings)
      val entries by app.database.timeEntryDao().observeEntriesBetween(startMs, endMs).collectAsState(initial = initEntries)
      val isSystemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
      val isPersian = settings.language == AppLanguage.PERSIAN
      val strings = stringsFor(settings.language)
      val colors = WidgetThemeResolver.resolveGlanceColors(settings)
      val concrete = WidgetThemeResolver.resolveConcretePalette(settings, isSystemDark)
      val size = LocalSize.current
      val ts = WidgetTypography.fromSize(size)

      val wDp = (size.width.value.toInt() - ts.padHDp * 2).coerceIn(120, 480)
      val hDp = (size.height.value.toInt() - 68).coerceIn(72, 320)

      val totalMs = entries.sumOf { it.entry.durationMs }
      val labels = JalaliCalendar.weekdayShortLabels(isPersian)
      val days = weekRange.toList()
      val bars = days.mapIndexed { idx, epoch ->
        val dayEntries = entries.filter { JalaliCalendar.toEpochDay(it.entry.startEpochMs) == epoch }
        val sumMin = (dayEntries.sumOf { it.entry.durationMs } / 60_000f)
        val topCatColor = dayEntries.groupBy { it.resolvedColorArgb }.maxByOrNull { (_, l) -> l.sumOf { it.entry.durationMs } }?.key
        WidgetBarPoint(
          label = labels.getOrElse(idx) { "" },
          value = sumMin,
          colorArgb = topCatColor,
          isHighlighted = epoch == JalaliCalendar.todayEpochDay(),
        )
      }

      val key = Key(entries.hashCode(), wDp, hDp, settings.themeMode, settings.language, isSystemDark)
      val bmp = if (cachedBmp == null || cachedKey != key) {
        WidgetHeatmapRenderer.renderCapsuleBars(
          context = context,
          bars = bars,
          palette = concrete,
          isPersian = isPersian,
          widthDp = wDp,
          heightDp = hDp,
          emptyText = if (isPersian) "هنوز زمانی ثبت نشده" else "No time logged yet",
        ).also { cachedBmp = it; cachedKey = key }
      } else cachedBmp!!

      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_REPORT_TAB, "TIME")
        putExtra(MainActivity.EXTRA_REPORT_PERIOD, "WEEKLY")
      }

      GlanceTheme {
        Column(
          modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(26.dp)
            .background(colors.background).clickable(actionStartActivity(openIntent))
            .padding(horizontal = ts.padHDp.dp, vertical = ts.padVDp.dp),
        ) {
          Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
            Column(modifier = GlanceModifier.defaultWeight()) {
              Text(
                text = strings.formatDurationVerbose(totalMs),
                style = TextStyle(color = colors.textPrimary, fontSize = ts.title, fontWeight = FontWeight.Bold),
                maxLines = 1,
              )
              Text(
                text = if (isPersian) "هفته جاری" else "This Week",
                style = TextStyle(color = colors.textMuted, fontSize = ts.meta, fontWeight = FontWeight.Medium),
                maxLines = 1,
              )
            }
          }
          Spacer(GlanceModifier.height(8.dp))
          Image(
            provider = ImageProvider(bmp),
            contentDescription = "Work time chart",
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
          )
        }
      }
    }
  }

  override fun onCompositionError(context: Context, glanceId: GlanceId, appWidgetId: Int, throwable: Throwable) {
    val rv = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
      setTextViewText(android.R.id.text1, "ShipMaster Chart")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
  }

  private data class Key(val sig: Int, val w: Int, val h: Int, val theme: ThemeMode, val lang: AppLanguage, val dark: Boolean)
}
