package com.shipmaster.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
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
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.domain.color.SubjectColorScale
import com.shipmaster.app.domain.jalali.JalaliCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class CategoryBoxWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = CategoryBoxWidget()
}

class CategoryBoxWidget : GlanceAppWidget() {
  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val app = context.applicationContext as ShipMasterApp
    val (initSettings, initCats, initTodos) = withContext(Dispatchers.IO) {
      Triple(
        app.preferences.settingsFlow.first(),
        app.database.categoryDao().observeActiveCategories().first(),
        app.database.todoDao().observeAllTodos().first(),
      )
    }

    provideContent {
      val settings by app.preferences.settingsFlow.collectAsState(initial = initSettings)
      val categories by app.database.categoryDao().observeActiveCategories().collectAsState(initial = initCats)
      val todos by app.database.todoDao().observeAllTodos().collectAsState(initial = initTodos)
      val isPersian = settings.language == AppLanguage.PERSIAN
      val colors = WidgetThemeResolver.resolveGlanceColors(settings)
      val ts = WidgetTypography.fromSize(LocalSize.current)
      val counts = todos.groupBy { it.categoryId }

      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_TAB, "TASKS")
      }

      GlanceTheme {
        Column(
          modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(26.dp)
            .background(colors.background).padding(horizontal = ts.padHDp.dp, vertical = ts.padVDp.dp),
        ) {
          Row(modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)), verticalAlignment = Alignment.Vertical.CenterVertically) {
            Text(
              text = if (isPersian) "موضوعات" else "Subjects",
              style = TextStyle(color = colors.textPrimary, fontSize = ts.title, fontWeight = FontWeight.Bold),
              modifier = GlanceModifier.defaultWeight(),
              maxLines = 1,
            )
            Text(
              text = if (isPersian) JalaliCalendar.toPersianDigits(categories.size) else categories.size.toString(),
              style = TextStyle(color = colors.textMuted, fontSize = ts.badge, fontWeight = FontWeight.Bold),
            )
          }
          Spacer(GlanceModifier.height(ts.rowGapDp.dp))
          val rows = categories.chunked(2)
          LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
            items(items = rows, itemId = { p -> p.first().id * 1000L + (p.getOrNull(1)?.id ?: 0L) }) { pair ->
              Column(modifier = GlanceModifier.fillMaxWidth()) {
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                  pair.forEachIndexed { idx, cat ->
                    val pending = counts[cat.id].orEmpty().count { !it.isCompleted }
                    val c = ColorProvider(
                      day = Color(SubjectColorScale.adaptArgb(cat.colorArgb, false)),
                      night = Color(SubjectColorScale.adaptArgb(cat.colorArgb, true)),
                    )
                    val soft = ColorProvider(
                      day = Color(SubjectColorScale.softContainerArgb(cat.colorArgb, false)),
                      night = Color(SubjectColorScale.softContainerArgb(cat.colorArgb, true)),
                    )
                    Box(
                      modifier = GlanceModifier.defaultWeight().cornerRadius(16.dp).background(soft)
                        .clickable(actionStartActivity(openIntent)).padding(horizontal = 12.dp, vertical = ts.rowPadVDp.dp),
                    ) {
                      Column {
                        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                          Box(modifier = GlanceModifier.size(ts.dotSizeDp.dp).cornerRadius(100.dp).background(c)) {}
                          Spacer(GlanceModifier.defaultWeight())
                          Text(
                            text = if (isPersian) JalaliCalendar.toPersianDigits(pending) else pending.toString(),
                            style = TextStyle(color = c, fontSize = ts.title, fontWeight = FontWeight.Bold),
                          )
                        }
                        Spacer(GlanceModifier.height(4.dp))
                        Text(cat.name, style = TextStyle(color = colors.textPrimary, fontSize = ts.body, fontWeight = FontWeight.Bold), maxLines = 1)
                      }
                    }
                    if (idx == 0) Spacer(GlanceModifier.width(8.dp))
                  }
                  if (pair.size == 1) Box(modifier = GlanceModifier.defaultWeight()) {}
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
      setTextViewText(android.R.id.text1, "ShipMaster Subjects")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
  }
}
