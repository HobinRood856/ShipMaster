package com.shipmaster.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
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
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import com.shipmaster.app.MainActivity
import com.shipmaster.app.R
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.data.prefs.TodoViewType
import com.shipmaster.app.domain.color.SubjectColorScale
import com.shipmaster.app.domain.filter.TodoFilterEngine
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.ui.i18n.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class TodoListWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = TodoListWidget()
}

class TodoListWidget : GlanceAppWidget() {
  override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val app = context.applicationContext as ShipMasterApp
    val todayEpoch = JalaliCalendar.todayEpochDay()

    val (initSettings, initCats, initTodos) = withContext(Dispatchers.IO) {
      Triple(
        app.preferences.settingsFlow.first(),
        app.database.categoryDao().observeAllCategories().first(),
        app.database.todoDao().observeAllTodos().first(),
      )
    }

    provideContent {
      val widgetPrefs = currentState<Preferences>()
      val viewType = widgetPrefs[KEY_VIEW_TYPE]?.let { runCatching { TodoViewType.valueOf(it) }.getOrNull() } ?: TodoViewType.TODAY
      val catId = widgetPrefs[KEY_CATEGORY_ID]?.takeIf { it > 0L }

      val settings by app.preferences.settingsFlow.collectAsState(initial = initSettings)
      val categories by app.database.categoryDao().observeAllCategories().collectAsState(initial = initCats)
      val todos by app.database.todoDao().observeAllTodos().collectAsState(initial = initTodos)

      val result = TodoFilterEngine.filter(
        items = todos,
        subtodosByTodo = emptyMap(),
        categories = categories,
        viewType = if (viewType == TodoViewType.CATEGORY && catId == null) TodoViewType.TODAY else viewType,
        categoryId = catId,
        showCompleted = false,
        sortMode = settings.homeSortMode,
        todayEpochDay = todayEpoch,
      )

      val isPersian = settings.language == AppLanguage.PERSIAN
      val strings = stringsFor(settings.language)
      val colors = WidgetThemeResolver.resolveGlanceColors(settings)
      val ts = WidgetTypography.fromSize(LocalSize.current)
      val selectedCat = catId?.let { cid -> categories.firstOrNull { it.id == cid } }
      val title = selectedCat?.name ?: strings.viewLabel(viewType)

      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(MainActivity.EXTRA_OPEN_TAB, "TASKS")
      }

      GlanceTheme {
        Column(
          modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(26.dp)
            .background(colors.background).padding(horizontal = ts.padHDp.dp, vertical = ts.padVDp.dp),
        ) {
          Row(
            modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)),
            verticalAlignment = Alignment.Vertical.CenterVertically,
          ) {
            Text(
              text = title,
              style = TextStyle(color = colors.textPrimary, fontSize = ts.title, fontWeight = FontWeight.Bold),
              modifier = GlanceModifier.defaultWeight(),
              maxLines = 1,
            )
            Box(
              modifier = GlanceModifier.cornerRadius(100.dp).background(colors.surfacePill).padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
              Text(
                text = strings.formatInt(result.pendingCount),
                style = TextStyle(color = colors.textPrimary, fontSize = ts.badge, fontWeight = FontWeight.Bold),
                maxLines = 1,
              )
            }
          }

          Spacer(GlanceModifier.height(ts.rowGapDp.dp))

          if (result.flatItems.isEmpty()) {
            Box(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openIntent)), contentAlignment = Alignment.Center) {
              Text(strings.noTodosHere, style = TextStyle(color = colors.textMuted, fontSize = ts.body))
            }
          } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
              items(items = result.flatItems, itemId = { it.item.id }) { bundle ->
                val item = bundle.item
                val cat = bundle.category
                val isOverdue = TodoFilterEngine.isOverdue(item, todayEpoch)
                val catColor = ColorProvider(
                  day = Color(SubjectColorScale.adaptArgb(cat.colorArgb, false)),
                  night = Color(SubjectColorScale.adaptArgb(cat.colorArgb, true)),
                )
                val checkInk = ColorProvider(
                  day = Color(SubjectColorScale.contrastInkArgb(SubjectColorScale.adaptArgb(cat.colorArgb, false))),
                  night = Color(SubjectColorScale.contrastInkArgb(SubjectColorScale.adaptArgb(cat.colorArgb, true))),
                )

                Column(modifier = GlanceModifier.fillMaxWidth()) {
                  Row(
                    modifier = GlanceModifier.fillMaxWidth().cornerRadius(14.dp).background(colors.surfacePill)
                      .padding(horizontal = 10.dp, vertical = ts.rowPadVDp.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                  ) {
                    Box(
                      modifier = GlanceModifier.size(ts.checkSizeDp.dp).cornerRadius(100.dp)
                        .background(if (item.isCompleted) catColor else colors.background)
                        .clickable(actionRunCallback<ToggleMasterTodoAction>(actionParametersOf(ToggleMasterTodoAction.KEY_ID to item.id))),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (item.isCompleted) {
                        Image(
                          provider = ImageProvider(R.drawable.ic_ui_check),
                          contentDescription = "Done",
                          colorFilter = ColorFilter.tint(checkInk),
                          modifier = GlanceModifier.size((ts.checkSizeDp * 0.58f).dp),
                        )
                      } else {
                        Box(modifier = GlanceModifier.size(ts.dotSizeDp.dp).cornerRadius(100.dp).background(catColor)) {}
                      }
                    }
                    Spacer(GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(openIntent))) {
                      Text(
                        text = item.title,
                        style = TextStyle(
                          color = if (item.isCompleted) colors.textMuted else colors.textPrimary,
                          fontSize = ts.body,
                          fontWeight = FontWeight.Medium,
                          textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        maxLines = 1,
                      )
                      Text(
                        text = listOfNotNull(cat.name, item.dueEpochDay?.let { JalaliCalendar.formatRelativeDate(it, todayEpoch, isPersian) }).joinToString(" · "),
                        style = TextStyle(color = if (isOverdue) colors.danger else colors.textMuted, fontSize = ts.meta),
                        maxLines = 1,
                      )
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
      setTextViewText(android.R.id.text1, "ShipMaster Tasks")
    }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, rv)
  }

  companion object {
    val KEY_VIEW_TYPE = stringPreferencesKey("todo_view_type")
    val KEY_CATEGORY_ID = longPreferencesKey("todo_category_id")
  }
}

class ToggleMasterTodoAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val todoId = parameters[KEY_ID] ?: return
    val app = context.applicationContext as ShipMasterApp
    withContext(Dispatchers.IO) {
      val existing = app.database.todoDao().getById(todoId) ?: return@withContext
      val next = !existing.isCompleted
      val now = System.currentTimeMillis()
      app.database.todoDao().setCompleted(todoId, next, if (next) now else null, if (next) JalaliCalendar.todayEpochDay() else null, now)
    }
    WidgetUpdater.refreshAll(context)
  }
  companion object { val KEY_ID = ActionParameters.Key<Long>("todo_id") }
}
