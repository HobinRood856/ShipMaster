package com.shipmaster.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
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
import androidx.glance.appwidget.AndroidRemoteViews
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
import com.shipmaster.app.data.db.SubjectLogoType
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.domain.color.SubjectColorScale
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.ui.i18n.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class JobTimerWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = JobTimerWidget()
}

class JobTimerWidget : GlanceAppWidget() {
  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val app = context.applicationContext as ShipMasterApp
    val (initSettings, initTimers, initCats) = withContext(Dispatchers.IO) {
      Triple(
        app.preferences.settingsFlow.first(),
        app.preferences.timersFlow.first(),
        app.database.categoryDao().observeActiveCategories().first(),
      )
    }

    var cachedKey: Pair<Long, String?>? = null
    var cachedLogo: Bitmap? = null

    provideContent {
      val prefs = currentState<Preferences>()
      val configuredCatId = prefs[KEY_CATEGORY_ID]?.takeIf { it > 0L }

      val settings by app.preferences.settingsFlow.collectAsState(initial = initSettings)
      val timers by app.preferences.timersFlow.collectAsState(initial = initTimers)
      val categories by app.database.categoryDao().observeActiveCategories().collectAsState(initial = initCats)

      val cat = if (configuredCatId != null) categories.firstOrNull { it.id == configuredCatId }
      else categories.firstOrNull { it.id == settings.selectedCategoryId } ?: categories.firstOrNull()

      if (cat != null && cat.logoType == SubjectLogoType.IMAGE) {
        val k = cat.id to cat.imagePath
        if (cachedKey != k) {
          cachedLogo = WidgetBitmapUtils.decodeRoundedLogo(context, cat.imagePath, sizeDp = 44, cornerRadiusDp = 14)
          cachedKey = k
        }
      } else {
        cachedLogo = null
        cachedKey = null
      }

      val isSystemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
      val colors = WidgetThemeResolver.resolveGlanceColors(settings)
      val concrete = WidgetThemeResolver.resolveConcretePalette(settings, isSystemDark)
      val isPersian = settings.language == AppLanguage.PERSIAN
      val strings = stringsFor(settings.language)
      val size = LocalSize.current
      val ts = WidgetTypography.fromSize(size)
      val isMicro = size.width < 110.dp
      val isLarge = size.width >= 260.dp && size.height >= 160.dp

      GlanceTheme {
        if (cat == null) {
          val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, "TIMER")
          }
          Box(
            modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(24.dp).background(colors.background).clickable(actionStartActivity(openIntent)).padding(14.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(if (isPersian) "موضوعی بسازید" else "Add a Subject", style = TextStyle(color = colors.textMuted, fontSize = ts.body, fontWeight = FontWeight.Medium))
          }
          return@GlanceTheme
        }

        val catLight = Color(SubjectColorScale.adaptArgb(cat.colorArgb, false))
        val catDark = Color(SubjectColorScale.adaptArgb(cat.colorArgb, true))
        val accent = ColorProvider(day = catLight, night = catDark)
        val onAccent = ColorProvider(
          day = Color(SubjectColorScale.contrastInkArgb(SubjectColorScale.adaptArgb(cat.colorArgb, false))),
          night = Color(SubjectColorScale.contrastInkArgb(SubjectColorScale.adaptArgb(cat.colorArgb, true))),
        )
        val timer = timers[cat.id]
        val isRunning = timer?.isRunning == true
        val isPaused = timer != null && !timer.isRunning && timer.hasActiveSession
        val elapsedMs = when {
          isRunning -> timer.accumulatedMs + (System.currentTimeMillis() - timer.lastResumeEpochMs).coerceAtLeast(0L)
          isPaused -> timer.accumulatedMs
          else -> 0L
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
          putExtra(MainActivity.EXTRA_SELECT_CATEGORY_ID, cat.id)
        }
        val finishIntent = Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
          putExtra(MainActivity.EXTRA_OPEN_FINISH, true)
          putExtra(MainActivity.EXTRA_FINISH_CATEGORY_ID, cat.id)
        }

        if (isMicro) {
          val tapAction = if (isRunning || isPaused) actionStartActivity(finishIntent)
          else actionRunCallback<StartSubjectTimerAction>(actionParametersOf(StartSubjectTimerAction.KEY_CAT_ID to cat.id))
          Column(
            modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(22.dp)
              .background(if (isRunning) accent else colors.background).clickable(tapAction).padding(8.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
          ) {
            if (isRunning) {
              val rv = RemoteViews(context.packageName, R.layout.widget_chronometer_micro).apply {
                setTextColor(R.id.widget_chronometer, if (concrete.isDark) SubjectColorScale.contrastInkArgb(catDark.toArgb()) else SubjectColorScale.contrastInkArgb(catLight.toArgb()))
                setChronometer(R.id.widget_chronometer, SystemClock.elapsedRealtime() - elapsedMs, null, true)
              }
              AndroidRemoteViews(rv)
            } else {
              Image(
                provider = ImageProvider(R.drawable.ic_widget_play),
                contentDescription = cat.name,
                colorFilter = ColorFilter.tint(accent),
                modifier = GlanceModifier.size(24.dp),
              )
              Spacer(GlanceModifier.height(4.dp))
              Text(cat.name, style = TextStyle(color = colors.textPrimary, fontSize = ts.meta, fontWeight = FontWeight.Bold), maxLines = 1)
            }
          }
        } else {
          Column(
            modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(26.dp)
              .background(colors.background).clickable(actionStartActivity(openIntent))
              .padding(horizontal = ts.padHDp.dp, vertical = ts.padVDp.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
          ) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
              Box(modifier = GlanceModifier.size(ts.dotSizeDp.dp).cornerRadius(100.dp).background(accent)) {}
              Spacer(GlanceModifier.width(8.dp))
              Column(modifier = GlanceModifier.defaultWeight()) {
                Text(cat.name, style = TextStyle(color = colors.textPrimary, fontSize = ts.title, fontWeight = FontWeight.Bold), maxLines = 1)
                Text(
                  text = when {
                    isRunning -> strings.activeNow
                    isPaused -> strings.pausedNow
                    else -> strings.readyToTrack
                  },
                  style = TextStyle(color = if (isRunning) accent else colors.textMuted, fontSize = ts.meta, fontWeight = FontWeight.Medium),
                  maxLines = 1,
                )
              }
            }

            Spacer(GlanceModifier.defaultWeight())

            Box(modifier = GlanceModifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              if (isRunning) {
                val layoutRes = if (isLarge) R.layout.widget_chronometer_large else if (size.height < 120.dp) R.layout.widget_chronometer_strip else R.layout.widget_chronometer_card
                val rv = RemoteViews(context.packageName, layoutRes).apply {
                  setTextColor(R.id.widget_chronometer, concrete.textPrimary.toArgb())
                  setChronometer(R.id.widget_chronometer, SystemClock.elapsedRealtime() - elapsedMs, null, true)
                }
                AndroidRemoteViews(rv)
              } else {
                Text(
                  text = strings.formatStopwatch(elapsedMs),
                  style = TextStyle(color = colors.textPrimary, fontSize = ts.hero, fontWeight = FontWeight.Bold),
                  maxLines = 1,
                )
              }
            }

            Spacer(GlanceModifier.height(8.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
              if (!isRunning && !isPaused) {
                Box(
                  modifier = GlanceModifier.fillMaxWidth().height((ts.checkSizeDp + 10).dp).cornerRadius(100.dp).background(accent)
                    .clickable(actionRunCallback<StartSubjectTimerAction>(actionParametersOf(StartSubjectTimerAction.KEY_CAT_ID to cat.id))),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(strings.startWork, style = TextStyle(color = onAccent, fontSize = ts.body, fontWeight = FontWeight.Bold))
                }
              } else {
                Box(
                  modifier = GlanceModifier.defaultWeight().height((ts.checkSizeDp + 8).dp).cornerRadius(100.dp).background(colors.surfacePill)
                    .clickable(actionRunCallback<TogglePauseSubjectTimerAction>(actionParametersOf(TogglePauseSubjectTimerAction.KEY_CAT_ID to cat.id))),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(if (isRunning) strings.pauseWork else strings.resumeWork, style = TextStyle(color = colors.textPrimary, fontSize = ts.badge, fontWeight = FontWeight.Bold))
                }
                Spacer(GlanceModifier.width(8.dp))
                Box(
                  modifier = GlanceModifier.defaultWeight().height((ts.checkSizeDp + 8).dp).cornerRadius(100.dp).background(accent)
                    .clickable(actionStartActivity(finishIntent)),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(strings.finishWork, style = TextStyle(color = onAccent, fontSize = ts.badge, fontWeight = FontWeight.Bold))
                }
              }
            }
          }
        }
      }
    }
  }

  override fun onCompositionError(context: Context, glanceId: GlanceId, appWidgetId: Int, throwable: Throwable) {
    val rv = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
      setTextViewText(android.R.id.text1, "ShipMaster Timer")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
  }

  companion object {
    val KEY_CATEGORY_ID = longPreferencesKey("timer_category_id")
  }
}

class StartSubjectTimerAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val catId = parameters[KEY_CAT_ID] ?: return
    val app = context.applicationContext as ShipMasterApp
    val cat = withContext(Dispatchers.IO) { app.database.categoryDao().getById(catId) } ?: return
    app.timerManager.start(cat, null, null)
  }
  companion object { val KEY_CAT_ID = ActionParameters.Key<Long>("cat_id") }
}

class TogglePauseSubjectTimerAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val catId = parameters[KEY_CAT_ID] ?: return
    val app = context.applicationContext as ShipMasterApp
    val cur = app.timerManager.activeTimers.value[catId]
    if (cur?.isRunning == true) app.timerManager.pause(catId) else app.timerManager.resume(catId)
  }
  companion object { val KEY_CAT_ID = ActionParameters.Key<Long>("cat_id") }
}
