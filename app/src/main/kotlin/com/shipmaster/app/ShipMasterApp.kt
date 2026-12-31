package com.shipmaster.app

import android.app.Application
import com.shipmaster.app.data.db.ShipMasterDatabase
import com.shipmaster.app.data.prefs.PreferencesRepository
import com.shipmaster.app.service.TaskReminderScheduler
import com.shipmaster.app.service.TimerManager

class ShipMasterApp : Application() {
  override fun onCreate() {
    super.onCreate()
    TaskReminderScheduler.ensureChannels(this)
  }

  val database: ShipMasterDatabase by lazy { ShipMasterDatabase.getInstance(this) }
  val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }
  val timerManager: TimerManager by lazy {
    TimerManager(
      context = this,
      prefs = preferences,
      categoryDao = database.categoryDao(),
      timeEntryDao = database.timeEntryDao(),
      todoDao = database.todoDao(),
      subTodoDao = database.subTodoDao(),
      planBlockDao = database.planBlockDao(),
      actualBlockDao = database.actualBlockDao(),
    )
  }
}
