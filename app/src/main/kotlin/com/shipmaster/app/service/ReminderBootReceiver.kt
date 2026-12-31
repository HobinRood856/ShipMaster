package com.shipmaster.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shipmaster.app.ShipMasterApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Separated exported receiver limited strictly to protected system broadcasts so
 * internal reminder actions cannot be invoked by external apps.
 */
class ReminderBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
    val app = context.applicationContext as? ShipMasterApp ?: return
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val todos = app.database.todoDao().getPendingReminderTodos()
        todos.forEach { TaskReminderScheduler.sync(app, it) }
      } finally {
        pending.finish()
      }
    }
  }
}
