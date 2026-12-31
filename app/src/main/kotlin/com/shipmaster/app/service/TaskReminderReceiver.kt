package com.shipmaster.app.service

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TaskReminderReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val app = context.applicationContext as? ShipMasterApp ?: return
    val pending = goAsync()

    CoroutineScope(Dispatchers.IO).launch {
      try {
        when (action) {
          TaskReminderScheduler.ACTION_FIRE_REMINDER -> {
            val todoId = intent.getLongExtra(TaskReminderScheduler.EXTRA_TODO_ID, -1L)
            if (todoId <= 0L) return@launch
            val todo = app.database.todoDao().getById(todoId) ?: return@launch
            if (todo.isCompleted) return@launch
            val catName = app.database.categoryDao().getById(todo.categoryId)?.name
            val settings = app.preferences.settingsFlow.first()
            val sound = intent.getBooleanExtra(TaskReminderScheduler.EXTRA_SOUND, todo.reminderSound)
            TaskReminderScheduler.postReminderNotification(
              context = app,
              todoId = todo.id,
              title = todo.title,
              categoryName = catName,
              dueMinuteOfDay = todo.dueMinuteOfDay,
              sound = sound,
              language = settings.language,
            )
          }

          TaskReminderScheduler.ACTION_COMPLETE_TASK -> {
            val todoId = intent.getLongExtra(TaskReminderScheduler.EXTRA_TODO_ID, -1L)
            if (todoId <= 0L) return@launch
            val now = System.currentTimeMillis()
            val today = JalaliCalendar.todayEpochDay()
            app.database.todoDao().setCompleted(todoId, true, now, today, now)
            TaskReminderScheduler.cancel(app, todoId)
            WidgetUpdater.refreshAll(app)
          }

          TaskReminderScheduler.ACTION_SNOOZE_TASK -> {
            val todoId = intent.getLongExtra(TaskReminderScheduler.EXTRA_TODO_ID, -1L)
            if (todoId <= 0L) return@launch
            val title = intent.getStringExtra(TaskReminderScheduler.EXTRA_TITLE).orEmpty()
            val sound = intent.getBooleanExtra(TaskReminderScheduler.EXTRA_SOUND, true)
            val dueRaw = intent.getStringExtra(TaskReminderScheduler.EXTRA_DUE_TIME_LABEL).orEmpty()
            val nm = app.getSystemService(NotificationManager::class.java)
            nm?.cancel(TaskReminderScheduler.notificationId(todoId))
            TaskReminderScheduler.scheduleSnooze(app, todoId, title, sound, dueRaw)
          }
        }
      } finally {
        pending.finish()
      }
    }
  }
}
