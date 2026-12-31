package com.shipmaster.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    CategoryEntity::class,
    TodoTaskEntity::class,
    SubTodoEntity::class,
    TimeEntryEntity::class,
    HabitEntity::class,
    HabitLogEntity::class,
    PlanBlockEntity::class,
    ActualBlockEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class ShipMasterDatabase : RoomDatabase() {
  abstract fun categoryDao(): CategoryDao
  abstract fun todoDao(): TodoTaskDao
  abstract fun subTodoDao(): SubTodoDao
  abstract fun timeEntryDao(): TimeEntryDao
  abstract fun habitDao(): HabitDao
  abstract fun habitLogDao(): HabitLogDao
  abstract fun planBlockDao(): PlanBlockDao
  abstract fun actualBlockDao(): ActualBlockDao

  companion object {
    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE todos ADD COLUMN reminderEnabled INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE todos ADD COLUMN reminderOffsetMinutes INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE todos ADD COLUMN reminderSound INTEGER NOT NULL DEFAULT 1")
      }
    }

    @Volatile
    private var INSTANCE: ShipMasterDatabase? = null

    fun getInstance(context: Context): ShipMasterDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          ShipMasterDatabase::class.java,
          "shipmaster.db",
        )
          .addMigrations(MIGRATION_1_2)
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
