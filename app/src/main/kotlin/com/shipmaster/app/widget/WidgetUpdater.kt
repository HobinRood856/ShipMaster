package com.shipmaster.app.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.updateAll

object WidgetUpdater {
  suspend fun refreshAll(context: Context) {
    val appCtx = context.applicationContext
    val widgets: List<GlanceAppWidget> = listOf(
      PlannerTodayWidget(),
      JobTimerWidget(),
      WorkChartWidget(),
      TodoListWidget(),
      CategoryBoxWidget(),
      DailyCheckInWidget(),
      HabitFocusWidget(),
      WeeklyReportWidget(),
      MonthlyReportWidget(),
      YearlyHeatmapWidget(),
    )
    for (widget in widgets) {
      try {
        widget.updateAll(appCtx)
      } catch (_: Throwable) {
        // Ignore widgets not yet placed or transiently unavailable
      }
    }
  }
}
