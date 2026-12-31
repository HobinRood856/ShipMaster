package com.shipmaster.app.service

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.shipmaster.app.MainActivity
import com.shipmaster.app.R
import com.shipmaster.app.data.db.TodoTaskEntity
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.domain.jalali.JalaliCalendar
import com.shipmaster.app.domain.reminder.ReminderTimeCalculator

object TaskReminderScheduler {
  const val CHANNEL_SOUND = "task_reminders_sound"
  const val CHANNEL_SILENT = "task_reminders_silent"

  const val ACTION_FIRE_REMINDER = "com.shipmaster.app.action.FIRE_TASK_REMINDER"
  const val ACTION_COMPLETE_TASK = "com.shipmaster.app.action.COMPLETE_REMINDER_TASK"
  const val ACTION_SNOOZE_TASK = "com.shipmaster.app.action.SNOOZE_REMINDER_TASK"

  const val EXTRA_TODO_ID = "extra_reminder_todo_id"
  const val EXTRA_SOUND = "extra_reminder_sound"
  const val EXTRA_TITLE = "extra_reminder_title"
  const val EXTRA_DUE_TIME_LABEL = "extra_reminder_due_label"

  const val SNOOZE_MINUTES = 10

  fun ensureChannels(context: Context) {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return
    if (nm.getNotificationChannel(CHANNEL_SOUND) == null) {
      val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val audioAttrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
      val soundChannel = NotificationChannel(
        CHANNEL_SOUND,
        context.getString(R.string.reminder_channel_sound_name),
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = context.getString(R.string.reminder_channel_sound_desc)
        setSound(soundUri, audioAttrs)
        enableVibration(true)
        enableLights(true)
        lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
      }
      nm.createNotificationChannel(soundChannel)
    }

    if (nm.getNotificationChannel(CHANNEL_SILENT) == null) {
      val silentChannel = NotificationChannel(
        CHANNEL_SILENT,
        context.getString(R.string.reminder_channel_silent_name),
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = context.getString(R.string.reminder_channel_silent_desc)
        setSound(null, null)
        enableVibration(false)
        lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
      }
      nm.createNotificationChannel(silentChannel)
    }
  }

  fun canScheduleExact(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val am = context.getSystemService(AlarmManager::class.java) ?: return false
    return am.canScheduleExactAlarms()
  }

  fun sync(context: Context, todo: TodoTaskEntity) {
    val triggerMs = ReminderTimeCalculator.computeTriggerEpochMs(
      dueEpochDay = todo.dueEpochDay,
      dueMinuteOfDay = todo.dueMinuteOfDay,
      offsetMinutes = todo.reminderOffsetMinutes,
    )
    if (todo.isCompleted || !todo.reminderEnabled || triggerMs == null || triggerMs <= System.currentTimeMillis()) {
      cancel(context, todo.id)
      return
    }
    scheduleAt(
      context = context,
      todoId = todo.id,
      triggerEpochMs = triggerMs,
      sound = todo.reminderSound,
      title = todo.title,
      dueMinuteOfDay = todo.dueMinuteOfDay,
    )
  }

  fun scheduleSnooze(context: Context, todoId: Long, title: String, sound: Boolean, dueLabel: String) {
    val triggerMs = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L
    scheduleAt(context, todoId, triggerMs, sound, title, dueMinuteOfDay = null, dueLabelOverride = dueLabel)
  }

  private fun scheduleAt(
    context: Context,
    todoId: Long,
    triggerEpochMs: Long,
    sound: Boolean,
    title: String,
    dueMinuteOfDay: Int?,
    dueLabelOverride: String? = null,
  ) {
    val am = context.getSystemService(AlarmManager::class.java) ?: return
    val intent = Intent(context, TaskReminderReceiver::class.java).apply {
      action = ACTION_FIRE_REMINDER
      putExtra(EXTRA_TODO_ID, todoId)
      putExtra(EXTRA_SOUND, sound)
      putExtra(EXTRA_TITLE, title)
      if (dueLabelOverride != null) {
        putExtra(EXTRA_DUE_TIME_LABEL, dueLabelOverride)
      } else if (dueMinuteOfDay != null) {
        putExtra(EXTRA_DUE_TIME_LABEL, dueMinuteOfDay.toString())
      }
    }
    val pi = PendingIntent.getBroadcast(
      context,
      alarmRequestCode(todoId),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val useExact = canScheduleExact(context)
    try {
      if (useExact) {
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerEpochMs, pi)
      } else {
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerEpochMs, pi)
      }
    } catch (_: SecurityException) {
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerEpochMs, pi)
    }
  }

  fun cancel(context: Context, todoId: Long) {
    val am = context.getSystemService(AlarmManager::class.java)
    val intent = Intent(context, TaskReminderReceiver::class.java).apply {
      action = ACTION_FIRE_REMINDER
    }
    val pi = PendingIntent.getBroadcast(
      context,
      alarmRequestCode(todoId),
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pi != null) {
      am?.cancel(pi)
      pi.cancel()
    }
    val nm = context.getSystemService(NotificationManager::class.java)
    nm?.cancel(notificationId(todoId))
  }

  fun postReminderNotification(
    context: Context,
    todoId: Long,
    title: String,
    categoryName: String?,
    dueMinuteOfDay: Int?,
    sound: Boolean,
    language: AppLanguage,
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
      return
    }
    ensureChannels(context)
    val isPersian = language == AppLanguage.PERSIAN
    val channelId = if (sound) CHANNEL_SOUND else CHANNEL_SILENT

    val timePart = dueMinuteOfDay?.let { JalaliCalendar.formatTime(it, isPersian) }
    val bodyParts = listOfNotNull(
      categoryName?.takeIf { it.isNotBlank() },
      timePart?.let { if (isPersian) "ساعت $it" else "At $it" },
    )
    val bodyText = if (bodyParts.isNotEmpty()) {
      bodyParts.joinToString(" · ")
    } else {
      if (isPersian) "یادآوری انجام کار" else "Task reminder"
    }

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(MainActivity.EXTRA_OPEN_TAB, "TASKS")
    }
    val contentPi = PendingIntent.getActivity(
      context,
      openRequestCode(todoId),
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val completeIntent = Intent(context, TaskReminderReceiver::class.java).apply {
      action = ACTION_COMPLETE_TASK
      putExtra(EXTRA_TODO_ID, todoId)
    }
    val completePi = PendingIntent.getBroadcast(
      context,
      completeRequestCode(todoId),
      completeIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val snoozeIntent = Intent(context, TaskReminderReceiver::class.java).apply {
      action = ACTION_SNOOZE_TASK
      putExtra(EXTRA_TODO_ID, todoId)
      putExtra(EXTRA_SOUND, sound)
      putExtra(EXTRA_TITLE, title)
      putExtra(EXTRA_DUE_TIME_LABEL, dueMinuteOfDay?.toString().orEmpty())
    }
    val snoozePi = PendingIntent.getBroadcast(
      context,
      snoozeRequestCode(todoId),
      snoozeIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val builder = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.drawable.ic_shipmaster_mark)
      .setContentTitle(title)
      .setContentText(bodyText)
      .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setAutoCancel(true)
      .setContentIntent(contentPi)
      .addAction(0, if (isPersian) "انجام شد" else "Mark done", completePi)
      .addAction(0, if (isPersian) "۱۰ دقیقه بعد" else "Snooze 10m", snoozePi)

    if (!sound) {
      builder.setSilent(true)
    } else {
      val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      builder.setSound(soundUri)
      builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
    }

    val nm = context.getSystemService(NotificationManager::class.java)
    nm?.notify(notificationId(todoId), builder.build())
  }

  private fun alarmRequestCode(todoId: Long): Int = 30_000 + (todoId.toInt() and 0x0FFF)
  private fun openRequestCode(todoId: Long): Int = 40_000 + (todoId.toInt() and 0x0FFF)
  private fun completeRequestCode(todoId: Long): Int = 50_000 + (todoId.toInt() and 0x0FFF)
  private fun snoozeRequestCode(todoId: Long): Int = 60_000 + (todoId.toInt() and 0x0FFF)
  fun notificationId(todoId: Long): Int = 70_000 + (todoId.toInt() and 0x0FFF)
}
