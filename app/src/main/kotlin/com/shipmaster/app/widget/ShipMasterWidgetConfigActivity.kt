package com.shipmaster.app.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.db.CategoryEntity
import com.shipmaster.app.data.db.HabitEntity
import com.shipmaster.app.data.prefs.TodoViewType
import com.shipmaster.app.data.prefs.UserSettings
import com.shipmaster.app.ui.theme.LocalShipMasterPalette
import com.shipmaster.app.ui.theme.ShipMasterTheme
import com.shipmaster.app.ui.theme.subjectColor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ShipMasterWidgetConfigActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
      ?: AppWidgetManager.INVALID_APPWIDGET_ID
    setResult(Activity.RESULT_CANCELED)
    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
      finish()
      return
    }

    val providerClass = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)?.provider?.className.orEmpty()
    val app = application as ShipMasterApp

    setContent {
      var settings by remember { mutableStateOf(UserSettings()) }
      var cats by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
      var habits by remember { mutableStateOf<List<HabitEntity>>(emptyList()) }
      val scope = rememberCoroutineScope()

      LaunchedEffect(Unit) {
        settings = app.preferences.settingsFlow.first()
        cats = app.database.categoryDao().observeActiveCategories().first()
        habits = app.database.habitDao().observeActiveHabits().first()
      }

      val isPersian = settings.language == com.shipmaster.app.data.prefs.AppLanguage.PERSIAN

      ShipMasterTheme(themeMode = settings.themeMode, language = settings.language) {
        val palette = LocalShipMasterPalette.current

        fun complete(saveAction: suspend () -> Unit) {
          scope.launch {
            saveAction()
            val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(Activity.RESULT_OK, result)
            finish()
          }
        }

        Column(
          modifier = Modifier.fillMaxSize().background(palette.background).safeDrawingPadding().padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = if (isPersian) "تنظیم ویجت" else "Configure Widget",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary,
          )

          LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
              providerClass.contains("JobTimerWidget") -> {
                items(cats, key = { it.id }) { cat ->
                  val c = subjectColor(cat.colorArgb, palette.isDark)
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                      complete {
                        val gId = GlanceAppWidgetManager(this@ShipMasterWidgetConfigActivity).getGlanceIdBy(appWidgetId)
                        updateAppWidgetState(this@ShipMasterWidgetConfigActivity, gId) { p -> p[JobTimerWidget.KEY_CATEGORY_ID] = cat.id }
                        JobTimerWidget().update(this@ShipMasterWidgetConfigActivity, gId)
                      }
                    },
                  ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                      Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(c))
                      Text(cat.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                  }
                }
              }

              providerClass.contains("HabitFocusWidget") -> {
                items(habits, key = { it.id }) { h ->
                  val c = subjectColor(h.colorArgb, palette.isDark)
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                      complete {
                        val gId = GlanceAppWidgetManager(this@ShipMasterWidgetConfigActivity).getGlanceIdBy(appWidgetId)
                        updateAppWidgetState(this@ShipMasterWidgetConfigActivity, gId) { p -> p[HabitFocusWidget.KEY_HABIT_ID] = h.id }
                        HabitFocusWidget().update(this@ShipMasterWidgetConfigActivity, gId)
                      }
                    },
                  ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                      Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(c))
                      Text(h.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                  }
                }
              }

              providerClass.contains("TodoListWidget") -> {
                val views = listOf(TodoViewType.TODAY, TodoViewType.ALL, TodoViewType.UPCOMING, TodoViewType.IMPORTANT, TodoViewType.NO_TIME)
                items(views) { vt ->
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                      complete {
                        val gId = GlanceAppWidgetManager(this@ShipMasterWidgetConfigActivity).getGlanceIdBy(appWidgetId)
                        updateAppWidgetState(this@ShipMasterWidgetConfigActivity, gId) { p ->
                          p[TodoListWidget.KEY_VIEW_TYPE] = vt.name
                          p[TodoListWidget.KEY_CATEGORY_ID] = -1L
                        }
                        TodoListWidget().update(this@ShipMasterWidgetConfigActivity, gId)
                      }
                    },
                  ) {
                    Text(
                      com.shipmaster.app.ui.i18n.stringsFor(settings.language).viewLabel(vt),
                      style = MaterialTheme.typography.titleMedium,
                      color = palette.textPrimary,
                      modifier = Modifier.padding(16.dp),
                    )
                  }
                }
                items(cats, key = { "c_${it.id}" }) { cat ->
                  val c = subjectColor(cat.colorArgb, palette.isDark)
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                      complete {
                        val gId = GlanceAppWidgetManager(this@ShipMasterWidgetConfigActivity).getGlanceIdBy(appWidgetId)
                        updateAppWidgetState(this@ShipMasterWidgetConfigActivity, gId) { p ->
                          p[TodoListWidget.KEY_VIEW_TYPE] = TodoViewType.CATEGORY.name
                          p[TodoListWidget.KEY_CATEGORY_ID] = cat.id
                        }
                        TodoListWidget().update(this@ShipMasterWidgetConfigActivity, gId)
                      }
                    },
                  ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                      Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(c))
                      Text(cat.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                  }
                }
              }

              else -> {
                val sources = listOf("HABITS" to (if (isPersian) "عادت‌ها" else "Habits"), "TODOS" to (if (isPersian) "کارها" else "Tasks"))
                items(sources) { (key, label) ->
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                      complete {
                        val gId = GlanceAppWidgetManager(this@ShipMasterWidgetConfigActivity).getGlanceIdBy(appWidgetId)
                        when {
                          providerClass.contains("WeeklyReportWidget") -> {
                            updateAppWidgetState(this@ShipMasterWidgetConfigActivity, gId) { p -> p[WeeklyReportWidget.KEY_SOURCE] = key }
                            WeeklyReportWidget().update(this@ShipMasterWidgetConfigActivity, gId)
                          }
                          providerClass.contains("MonthlyReportWidget") -> {
                            updateAppWidgetState(this@ShipMasterWidgetConfigActivity, gId) { p -> p[MonthlyReportWidget.KEY_SOURCE] = key }
                            MonthlyReportWidget().update(this@ShipMasterWidgetConfigActivity, gId)
                          }
                          providerClass.contains("YearlyHeatmapWidget") -> {
                            updateAppWidgetState(this@ShipMasterWidgetConfigActivity, gId) { p -> p[YearlyHeatmapWidget.KEY_SOURCE] = key }
                            YearlyHeatmapWidget().update(this@ShipMasterWidgetConfigActivity, gId)
                          }
                        }
                      }
                    },
                  ) {
                    Text(label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary, modifier = Modifier.padding(16.dp))
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
