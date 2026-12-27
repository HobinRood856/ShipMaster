package com.shipmaster.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.shipmaster.app.MainActivity
import com.shipmaster.app.R
import com.shipmaster.app.ShipMasterApp
import com.shipmaster.app.data.prefs.AppLanguage
import com.shipmaster.app.domain.jalali.JalaliCalendar

class TimerForegroundService : Service() {

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    ensureChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val app = application as ShipMasterApp
    val timerManager = app.timerManager
    val targetCatId = intent?.getLongExtra(TimerManager.EXTRA_CATEGORY_ID, -1L)?.takeIf { it > 0L }

    when (intent?.action) {
      TimerManager.ACTION_PAUSE -> {
        if (targetCatId != null) timerManager.pause(targetCatId) else timerManager.pauseAll()
      }
      TimerManager.ACTION_RESUME -> {
        if (targetCatId != null) timerManager.resume(targetCatId) else timerManager.resumeAll()
      }
      TimerManager.ACTION_PAUSE_ALL -> timerManager.pauseAll()
      TimerManager.ACTION_RESUME_ALL -> timerManager.resumeAll()
      TimerManager.ACTION_FINISH -> {
        timerManager.requestFinish(targetCatId)
        val openIntent = Intent(this, MainActivity::class.java).apply {
          this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
          putExtra(MainActivity.EXTRA_OPEN_TAB, "TIMER")
          putExtra(MainActivity.EXTRA_OPEN_FINISH, true)
          if (targetCatId != null) putExtra(MainActivity.EXTRA_FINISH_CATEGORY_ID, targetCatId)
        }
        startActivity(openIntent)
      }
    }

    val ongoing = timerManager.activeTimers.value.values.filter { it.isActive && !it.showFinishSheet }
    if (ongoing.isEmpty()) {
      stopForeground(STOP_FOREGROUND_REMOVE)
      stopSelf()
      return START_NOT_STICKY
    }

    val isPersian = timerManager.currentLanguage() == AppLanguage.PERSIAN
    val notification = if (ongoing.size == 1) {
      buildSingleNotification(ongoing.first(), isPersian)
    } else {
      buildMultiNotification(ongoing, isPersian)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
    return START_STICKY
  }

  private fun buildSingleNotification(timer: ActiveTimerUiState, isPersian: Boolean): Notification {
    val catId = timer.category?.id ?: -1L
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra(MainActivity.EXTRA_OPEN_TAB, "TIMER")
      if (catId > 0L) putExtra(MainActivity.EXTRA_SELECT_CATEGORY_ID, catId)
    }
    val contentPi = PendingIntent.getActivity(this, 100, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    val toggleIntent = Intent(this, TimerForegroundService::class.java).apply {
      action = if (timer.isRunning) TimerManager.ACTION_PAUSE else TimerManager.ACTION_RESUME
      if (catId > 0L) putExtra(TimerManager.EXTRA_CATEGORY_ID, catId)
    }
    val togglePi = PendingIntent.getService(this, 101, toggleIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    val finishIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(MainActivity.EXTRA_OPEN_TAB, "TIMER")
      putExtra(MainActivity.EXTRA_OPEN_FINISH, true)
      if (catId > 0L) putExtra(MainActivity.EXTRA_FINISH_CATEGORY_ID, catId)
    }
    val finishPi = PendingIntent.getActivity(this, 102, finishIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    val elapsedText = formatShort(timer.elapsedMs, isPersian)
    val status = when {
      timer.isRunning && isPersian -> "در حال ثبت زمان"
      timer.isRunning -> "Tracking time"
      isPersian -> "متوقف • $elapsedText"
      else -> "Paused • $elapsedText"
    }
    val builder = NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_timer)
      .setContentTitle(timer.category?.name ?: "ShipMaster")
      .setContentText(status)
      .setContentIntent(contentPi)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .addAction(0, if (timer.isRunning) (if (isPersian) "توقف" else "Pause") else (if (isPersian) "ادامه" else "Resume"), togglePi)
      .addAction(0, if (isPersian) "پایان" else "Finish", finishPi)

    if (timer.isRunning) {
      builder.setUsesChronometer(true).setWhen(System.currentTimeMillis() - timer.elapsedMs).setShowWhen(true)
    } else {
      builder.setUsesChronometer(false).setShowWhen(false)
    }
    return builder.build()
  }

  private fun buildMultiNotification(timers: List<ActiveTimerUiState>, isPersian: Boolean): Notification {
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra(MainActivity.EXTRA_OPEN_TAB, "TIMER")
    }
    val contentPi = PendingIntent.getActivity(this, 200, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val anyRunning = timers.any { it.isRunning }
    val bulkIntent = Intent(this, TimerForegroundService::class.java).apply {
      action = if (anyRunning) TimerManager.ACTION_PAUSE_ALL else TimerManager.ACTION_RESUME_ALL
    }
    val bulkPi = PendingIntent.getService(this, 201, bulkIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    val countStr = if (isPersian) JalaliCalendar.toPersianDigits(timers.size) else timers.size.toString()
    val builder = NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_timer)
      .setContentTitle(if (isPersian) "$countStr تایمر فعال" else "$countStr active timers")
      .setContentText(timers.mapNotNull { it.category?.name }.joinToString(" • "))
      .setContentIntent(contentPi)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .addAction(0, if (anyRunning) (if (isPersian) "توقف همه" else "Pause all") else (if (isPersian) "ادامه همه" else "Resume all"), bulkPi)

    timers.filter { it.isRunning }.maxByOrNull { it.elapsedMs }?.let { lead ->
      builder.setUsesChronometer(true).setWhen(System.currentTimeMillis() - lead.elapsedMs).setShowWhen(true)
    }
    return builder.build()
  }

  private fun ensureChannel() {
    val mgr = getSystemService(NotificationManager::class.java) ?: return
    if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
      mgr.createNotificationChannel(
        NotificationChannel(CHANNEL_ID, "Active Focus Timers", NotificationManager.IMPORTANCE_LOW).apply {
          description = "Shows elapsed time for active ShipMaster focus sessions"
          setShowBadge(false)
        },
      )
    }
  }

  private fun formatShort(ms: Long, isPersian: Boolean): String {
    val s = (ms / 1000L).coerceAtLeast(0L)
    val raw = if (s >= 3600L) "%02d:%02d:%02d".format(s / 3600L, (s % 3600L) / 60L, s % 60L) else "%02d:%02d".format(s / 60L, s % 60L)
    return if (isPersian) JalaliCalendar.toPersianDigits(raw) else raw
  }

  companion object {
    const val CHANNEL_ID = "shipmaster_active_timer"
    const val NOTIFICATION_ID = 7101
  }
}
