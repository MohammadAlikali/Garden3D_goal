package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    LifeCompassEntity::class,
    CustomCategoryEntity::class,
    GoalEntity::class,
    MilestoneEntity::class,
    TaskEntity::class,
    HabitEntity::class,
    HabitLogEntity::class,
    JournalEntryEntity::class,
    FocusSessionEntity::class,
    CompletionRecordEntity::class,
    AchievementEntity::class,
    GardenSnapshotEntity::class,
    QuoteStateEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
@TypeConverters(DatabaseConverters::class)
abstract class LifeGardenDatabase : RoomDatabase() {
  abstract fun lifeCompassDao(): LifeCompassDao
  abstract fun customCategoryDao(): CustomCategoryDao
  abstract fun goalDao(): GoalDao
  abstract fun milestoneDao(): MilestoneDao
  abstract fun taskDao(): TaskDao
  abstract fun habitDao(): HabitDao
  abstract fun habitLogDao(): HabitLogDao
  abstract fun journalDao(): JournalDao
  abstract fun focusSessionDao(): FocusSessionDao
  abstract fun historyDao(): HistoryDao
  abstract fun quoteStateDao(): QuoteStateDao

  companion object {
    @Volatile private var INSTANCE: LifeGardenDatabase? = null

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE habit_logs ADD COLUMN status TEXT NOT NULL DEFAULT 'COMPLETED'")
        db.execSQL("ALTER TABLE journal_entries ADD COLUMN tagsCsv TEXT NOT NULL DEFAULT ''")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS quote_states (
            quoteId TEXT NOT NULL PRIMARY KEY,
            isFavorite INTEGER NOT NULL DEFAULT 0,
            isHidden INTEGER NOT NULL DEFAULT 0,
            shownInCycle INTEGER NOT NULL DEFAULT 0,
            shownCount INTEGER NOT NULL DEFAULT 0,
            lastShownEpochDay INTEGER,
            lastShownAtMillis INTEGER
          )
          """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_quote_states_isFavorite ON quote_states(isFavorite)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_quote_states_isHidden ON quote_states(isHidden)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_quote_states_shownInCycle ON quote_states(shownInCycle)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_quote_states_lastShownEpochDay ON quote_states(lastShownEpochDay)")
      }
    }

    fun getInstance(context: Context): LifeGardenDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          LifeGardenDatabase::class.java,
          "life_garden.db",
        )
          .addMigrations(MIGRATION_1_2)
          .build()
          .also { INSTANCE = it }
      }
  }
}
