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
import com.shipmaster.app.R
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.db.PlanReviewStatus
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.domain.color.SubjectColorScale
import com.shipmaster.app.domain.jalali.JalaliCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class PlannerTodayWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = PlannerTodayWidget()
}

class PlannerTodayWidget : GlanceAppWidget() {
  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val app = context.applicationContext as ShipMasterApp
    val todayEpoch = JalaliCalendar.todayEpochDay()

    val (initSettings, initPlans) = withContext(Dispatchers.IO) {
      app.preferences.settingsFlow.first() to app.database.planBlockDao().observeForDay(todayEpoch).first()
    }

    provideContent {
      val settings by app.preferences.settingsFlow.collectAsState(initial = initSettings)
      val plans by app.database.planBlockDao().observeForDay(todayEpoch).collectAsState(initial = initPlans)

      val isPersian = settings.language == AppLanguage.PERSIAN
      val colors = WidgetThemeResolver.resolveGlanceColors(settings)
      val ts = WidgetTypography.fromSize(LocalSize.current)
      val doneCount = plans.count { it.reviewStatus == PlanReviewStatus.DONE }

      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_TAB, "PLANNER")
      }

      GlanceTheme {
        Column(
          modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(26.dp)
            .background(colors.background)
            .padding(horizontal = ts.padHDp.dp, vertical = ts.padVDp.dp),
        ) {
          Row(
            modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)),
            verticalAlignment = Alignment.Vertical.CenterVertically,
          ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
              Text(
                text = if (isPersian) "برنامه امروز" else "Today's Plan",
                style = TextStyle(color = colors.textPrimary, fontSize = ts.title, fontWeight = FontWeight.Bold),
                maxLines = 1,
              )
              Text(
                text = JalaliCalendar.formatShortDate(JalaliCalendar.fromEpochDay(todayEpoch), isPersian),
                style = TextStyle(color = colors.textMuted, fontSize = ts.meta, fontWeight = FontWeight.Medium),
                maxLines = 1,
              )
            }
            Box(
              modifier = GlanceModifier
                .cornerRadius(100.dp)
                .background(colors.surfacePill)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
              val badge = if (isPersian) "${JalaliCalendar.toPersianDigits(doneCount)}/${JalaliCalendar.toPersianDigits(plans.size)}" else "$doneCount/${plans.size}"
              Text(
                text = badge,
                style = TextStyle(color = colors.textPrimary, fontSize = ts.badge, fontWeight = FontWeight.Bold),
                maxLines = 1,
              )
            }
          }

          Spacer(GlanceModifier.height(ts.rowGapDp.dp))

          if (plans.isEmpty()) {
            Box(
              modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (isPersian) "پلنی برای امروز ثبت نشده" else "No blocks planned today",
                style = TextStyle(color = colors.textMuted, fontSize = ts.body),
              )
            }
          } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
              items(items = plans, itemId = { it.id }) { plan ->
                val lightC = Color(SubjectColorScale.adaptArgb(plan.colorSnapshotArgb, false))
                val darkC = Color(SubjectColorScale.adaptArgb(plan.colorSnapshotArgb, true))
                val barColor = ColorProvider(day = lightC, night = darkC)
                val isDone = plan.reviewStatus == PlanReviewStatus.DONE
                val isMissed = plan.reviewStatus == PlanReviewStatus.MISSED

                Column(modifier = GlanceModifier.fillMaxWidth()) {
                  Row(
                    modifier = GlanceModifier
                      .fillMaxWidth()
                      .cornerRadius(14.dp)
                      .background(colors.surfacePill)
                      .clickable(actionStartActivity(openIntent))
                      .padding(horizontal = 10.dp, vertical = ts.rowPadVDp.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                  ) {
                    Box(
                      modifier = GlanceModifier
                        .width(4.dp)
                        .height((ts.iconSizeDp + 10).dp)
                        .cornerRadius(100.dp)
                        .background(if (isMissed) colors.danger else barColor),
                    ) {}
                    Spacer(GlanceModifier.width(9.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                      Text(
                        text = plan.title,
                        style = TextStyle(
                          color = if (isMissed) colors.textMuted else colors.textPrimary,
                          fontSize = ts.body,
                          fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                      )
                      Text(
                        text = JalaliCalendar.formatTimeRange(plan.startMinuteOfDay, plan.endMinuteOfDay, isPersian),
                        style = TextStyle(
                          color = if (isMissed) colors.danger else barColor,
                          fontSize = ts.meta,
                          fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                      )
                    }
                    if (isDone) {
                      Box(
                        modifier = GlanceModifier
                          .size(ts.iconSizeDp.dp)
                          .cornerRadius(100.dp)
                          .background(barColor),
                        contentAlignment = Alignment.Center,
                      ) {
                        Image(
                          provider = ImageProvider(R.drawable.ic_ui_check),
                          contentDescription = "Done",
                          colorFilter = ColorFilter.tint(colors.onMonoPrimary),
                          modifier = GlanceModifier.size((ts.iconSizeDp * 0.65f).dp),
                        )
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
  }

  override fun onCompositionError(context: Context, glanceId: GlanceId, appWidgetId: Int, throwable: Throwable) {
    val rv = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
      setTextViewText(android.R.id.text1, "ShipMaster Planner")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
  }
}
