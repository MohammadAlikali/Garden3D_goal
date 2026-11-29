package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.ProgressEngine
import com.example.database.HabitEntity
import com.example.database.HabitLogEntity
import com.example.database.LifeGardenDatabase
import com.example.database.QuoteStateEntity
import com.example.models.AppThemeId
import com.example.models.HabitFrequency
import com.example.models.HabitLogStatus
import com.example.models.ThemePreferenceMode
import com.example.quotes.QuoteCatalogParser
import com.example.quotes.QuoteSelectionEngine
import com.example.ui.theme.designTokensForTheme
import com.example.ui.theme.resolveEffectiveThemeId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhaseOneFoundationTest {

  @Test
  fun `room migration v1 to v2 preserves existing user data and initializes quote_states`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbName = "migration_test_v1_v2.db"
    context.deleteDatabase(dbName)

    // Create genuine v1 schema database via SQLite and populate sample records
    val rawFile = context.getDatabasePath(dbName)
    rawFile.parentFile?.mkdirs()
    val rawDb = SQLiteDatabase.openOrCreateDatabase(rawFile, null)
    rawDb.execSQL("PRAGMA user_version = 1")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS life_compass (id INTEGER NOT NULL PRIMARY KEY, longTermVision TEXT NOT NULL, prioritiesCsv TEXT NOT NULL, coreValuesCsv TEXT NOT NULL, improvementAreasCsv TEXT NOT NULL, yearlyAmbitionsCsv TEXT NOT NULL, updatedAtMillis INTEGER NOT NULL)")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS custom_categories (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, colorHex INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL)")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS goals (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, categoryKey TEXT NOT NULL, customCategoryName TEXT, period TEXT NOT NULL, parentGoalId INTEGER, species TEXT NOT NULL, startDateEpochDay INTEGER NOT NULL, targetDateEpochDay INTEGER, priority TEXT NOT NULL, successCriteria TEXT NOT NULL, motivation TEXT NOT NULL, nextAction TEXT NOT NULL, obstacle TEXT NOT NULL, alternativePlan TEXT NOT NULL, implementationIntention TEXT NOT NULL, notes TEXT NOT NULL, isManualProgress INTEGER NOT NULL, manualProgressPercent REAL NOT NULL, isArchived INTEGER NOT NULL, isCompleted INTEGER NOT NULL, completedAtMillis INTEGER, createdAtMillis INTEGER NOT NULL, updatedAtMillis INTEGER NOT NULL, gardenX REAL NOT NULL, gardenZ REAL NOT NULL)")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS milestones (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, goalId INTEGER NOT NULL, title TEXT NOT NULL, weight REAL NOT NULL, isCompleted INTEGER NOT NULL, completedAtMillis INTEGER, targetDateEpochDay INTEGER, sortOrder INTEGER NOT NULL)")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, dateEpochDay INTEGER NOT NULL, optionalTimeMinutes INTEGER, priority TEXT NOT NULL, status TEXT NOT NULL, estimatedMinutes INTEGER NOT NULL, actualMinutes INTEGER NOT NULL, categoryKey TEXT NOT NULL, tagsCsv TEXT NOT NULL, repeatSchedule TEXT NOT NULL, goalId INTEGER, milestoneId INTEGER, weight REAL NOT NULL, subtasksJson TEXT NOT NULL, notes TEXT NOT NULL, reminderMinutesBefore INTEGER, sortOrder INTEGER NOT NULL, isMostImportant INTEGER NOT NULL, completedAtMillis INTEGER, createdAtMillis INTEGER NOT NULL)")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS habits (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, frequency TEXT NOT NULL, targetPerWeek INTEGER NOT NULL, customDaysMask INTEGER NOT NULL, goalId INTEGER, reminderMinutes INTEGER, createdAtMillis INTEGER NOT NULL, isArchived INTEGER NOT NULL)")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS habit_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, habitId INTEGER NOT NULL, dateEpochDay INTEGER NOT NULL, completed INTEGER NOT NULL, note TEXT NOT NULL, timestampMillis INTEGER NOT NULL)")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS journal_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dateEpochDay INTEGER NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, moodTag TEXT NOT NULL, gratitudeText TEXT NOT NULL, goalId INTEGER, entryType TEXT NOT NULL, createdAtMillis INTEGER NOT NULL, updatedAtMillis INTEGER NOT NULL)")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS focus_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, taskId INTEGER, goalId INTEGER, plannedMinutes INTEGER NOT NULL, actualSeconds INTEGER NOT NULL, isPomodoro INTEGER NOT NULL, completed INTEGER NOT NULL, startedAtMillis INTEGER NOT NULL, endedAtMillis INTEGER, dateEpochDay INTEGER NOT NULL)")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS completion_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, entityType TEXT NOT NULL, entityId INTEGER NOT NULL, title TEXT NOT NULL, goalId INTEGER, dateEpochDay INTEGER NOT NULL, timestampMillis INTEGER NOT NULL, progressSnapshot REAL NOT NULL)")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS achievements (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `key` TEXT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, goalId INTEGER, milestoneId INTEGER, dateEpochDay INTEGER NOT NULL, unlockedAtMillis INTEGER NOT NULL)")
    rawDb.execSQL("CREATE TABLE IF NOT EXISTS garden_snapshots (dateEpochDay INTEGER NOT NULL PRIMARY KEY, overallProgress REAL NOT NULL, completedGoalsCount INTEGER NOT NULL, totalTreesCount INTEGER NOT NULL, seasonName TEXT NOT NULL)")

    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_goals_parentGoalId ON goals(parentGoalId)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_goals_categoryKey ON goals(categoryKey)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_goals_isArchived ON goals(isArchived)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_milestones_goalId ON milestones(goalId)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_dateEpochDay ON tasks(dateEpochDay)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_goalId ON tasks(goalId)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_status ON tasks(status)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_habits_goalId ON habits(goalId)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_habits_isArchived ON habits(isArchived)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_habit_logs_habitId ON habit_logs(habitId)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_habit_logs_dateEpochDay ON habit_logs(dateEpochDay)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_journal_entries_dateEpochDay ON journal_entries(dateEpochDay)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_journal_entries_goalId ON journal_entries(goalId)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_focus_sessions_dateEpochDay ON focus_sessions(dateEpochDay)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_focus_sessions_goalId ON focus_sessions(goalId)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_focus_sessions_taskId ON focus_sessions(taskId)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_completion_records_dateEpochDay ON completion_records(dateEpochDay)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_completion_records_goalId ON completion_records(goalId)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_achievements_dateEpochDay ON achievements(dateEpochDay)")
    rawDb.execSQL("CREATE INDEX IF NOT EXISTS index_achievements_goalId ON achievements(goalId)")

    rawDb.execSQL("INSERT INTO goals (id, title, description, categoryKey, customCategoryName, period, parentGoalId, species, startDateEpochDay, targetDateEpochDay, priority, successCriteria, motivation, nextAction, obstacle, alternativePlan, implementationIntention, notes, isManualProgress, manualProgressPercent, isArchived, isCompleted, completedAtMillis, createdAtMillis, updatedAtMillis, gardenX, gardenZ) VALUES (7, 'Legacy Sapling', '', 'health', NULL, 'YEARLY', NULL, 'OAK', 20100, NULL, 'MEDIUM', '', '', '', '', '', '', '', 0, 0.0, 0, 0, NULL, 1000, 1000, 1.0, 2.0)")
    rawDb.execSQL("INSERT INTO habit_logs (id, habitId, dateEpochDay, completed, note, timestampMillis) VALUES (1, 1, 20100, 1, 'walked', 1000)")
    rawDb.execSQL("INSERT INTO journal_entries (id, dateEpochDay, title, content, moodTag, gratitudeText, goalId, entryType, createdAtMillis, updatedAtMillis) VALUES (1, 20100, 'Morning', 'Peaceful start', 'Calm', 'Rain', NULL, 'DAILY_REFLECTION', 1000, 1000)")
    rawDb.close()

    val migratedDb = Room.databaseBuilder(context, LifeGardenDatabase::class.java, dbName)
      .addMigrations(LifeGardenDatabase.MIGRATION_1_2)
      .allowMainThreadQueries()
      .build()

    runBlocking {
      val legacyGoal = migratedDb.goalDao().getGoalById(7L)
      assertNotNull(legacyGoal)
      assertEquals("Legacy Sapling", legacyGoal?.title)

      val log = migratedDb.habitLogDao().getLogForDay(1L, 20100L)
      assertNotNull(log)
      assertEquals(HabitLogStatus.COMPLETED, log?.status)

      val j = migratedDb.journalDao().getAllEntriesOnce().firstOrNull()
      assertNotNull(j)
      assertEquals("", j?.tagsCsv)
    }

    migratedDb.close()
    context.deleteDatabase(dbName)
  }

  @Test
  fun `exact 8 visual themes plus separate System Default resolution and legacy migration`() {
    assertEquals(8, AppThemeId.entries.size)
    assertEquals(4, AppThemeId.lightThemes.size)
    assertEquals(4, AppThemeId.darkThemes.size)
    assertTrue(AppThemeId.lightThemes.none { it.isDark })
    assertTrue(AppThemeId.darkThemes.all { it.isDark })

    // Legacy enum name migrations remain lossless
    assertEquals(AppThemeId.FOREST_SANCTUARY, AppThemeId.fromPersisted("FOREST_DAWN"))
    assertEquals(AppThemeId.MIDNIGHT_GARDEN, AppThemeId.fromPersisted("MIDNIGHT_FOREST"))
    assertEquals(AppThemeId.GOLDEN_HORIZON, AppThemeId.fromPersisted("AUTUMN_WARMTH"))
    assertEquals(AppThemeId.ARCTIC_BLOOM, AppThemeId.fromPersisted("WINTER_SERENITY"))
    assertEquals(AppThemeId.ARCTIC_BLOOM, AppThemeId.fromPersisted("SAKURA_BLOOM"))
    assertEquals(AppThemeId.EMERALD_ECLIPSE, AppThemeId.fromPersisted("EMERALD_GLASS"))

    // System Default tracks OS theme while Explicit ignores OS theme
    assertEquals(
      AppThemeId.ARCTIC_BLOOM,
      resolveEffectiveThemeId(ThemePreferenceMode.SYSTEM_DEFAULT, AppThemeId.MORNING_MIST, AppThemeId.ARCTIC_BLOOM, AppThemeId.OBSIDIAN_AURORA, systemIsDark = false),
    )
    assertEquals(
      AppThemeId.OBSIDIAN_AURORA,
      resolveEffectiveThemeId(ThemePreferenceMode.SYSTEM_DEFAULT, AppThemeId.MORNING_MIST, AppThemeId.ARCTIC_BLOOM, AppThemeId.OBSIDIAN_AURORA, systemIsDark = true),
    )
    assertEquals(
      AppThemeId.MORNING_MIST,
      resolveEffectiveThemeId(ThemePreferenceMode.EXPLICIT, AppThemeId.MORNING_MIST, AppThemeId.ARCTIC_BLOOM, AppThemeId.OBSIDIAN_AURORA, systemIsDark = true),
    )

    // Verify tokens compile & expose valid non-zero palettes for every theme
    AppThemeId.entries.forEach { theme ->
      val tokens = designTokensForTheme(theme)
      assertEquals(theme, tokens.themeId)
      assertEquals(theme.isDark, tokens.isDark)
      assertEquals(5, tokens.charts.heatmapLevels.size)
    }
  }

  @Test
  fun `habit rest days preserve streak cleanly without inflating or breaking rhythm`() {
    val habit = HabitEntity(id = 1L, title = "Read 15 min", frequency = HabitFrequency.DAILY)
    val today = 20100L
    val logs = listOf(
      HabitLogEntity(habitId = 1L, dateEpochDay = today, completed = true, status = HabitLogStatus.COMPLETED),
      HabitLogEntity(habitId = 1L, dateEpochDay = today - 1, completed = false, status = HabitLogStatus.REST_DAY),
      HabitLogEntity(habitId = 1L, dateEpochDay = today - 2, completed = true, status = HabitLogStatus.COMPLETED),
      HabitLogEntity(habitId = 1L, dateEpochDay = today - 3, completed = true, status = HabitLogStatus.COMPLETED),
    )
    val stats = ProgressEngine.computeHabitStats(habit, logs, today)
    assertEquals(3, stats.currentStreak) // Rest day preserves streak of 3 completed days
    assertTrue(stats.completedToday)
    assertEquals(1, stats.restDaysLast30Days)
    assertEquals(3, stats.completedLast30Days)
  }

  @Test
  fun `bundled bilingual quotes exceed 500 unique records and cycle pool never repeats early`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val quotes = context.assets.open("quotes_bilingual.json").use { QuoteCatalogParser.loadFromStream(it) }

    assertTrue("Expected at least 500 quotes, got ${quotes.size}", quotes.size >= 500)
    assertEquals("All quote IDs must be unique", quotes.size, quotes.map { it.id }.toSet().size)
    assertEquals("All English texts must be unique", quotes.size, quotes.map { it.textEn.trim().lowercase() }.toSet().size)
    assertEquals("All Dari/Persian texts must be unique", quotes.size, quotes.map { it.textFa.trim() }.toSet().size)
    quotes.forEach { q ->
      assertTrue(q.textEn.isNotBlank())
      assertTrue(q.textFa.isNotBlank())
      assertTrue(q.authorEn.isNotBlank())
      assertTrue(q.authorFa.isNotBlank())
    }

    // Verify full cycle pool exhaustion before repeating
    val smallSample = quotes.take(15)
    val seenStates = mutableListOf<QuoteStateEntity>()
    val pickedFirstCycle = mutableListOf<String>()

    repeat(smallSample.size) { step ->
      val picked = QuoteSelectionEngine.selectNextQuote(
        allQuotes = smallSample,
        states = seenStates,
        seed = 100L + step,
      )!!
      assertEquals(1, picked.second)
      assertFalse("No repeat allowed before pool exhausted", pickedFirstCycle.contains(picked.first.id))
      pickedFirstCycle += picked.first.id
      seenStates += QuoteStateEntity(
        quoteId = picked.first.id,
        shownInCycle = picked.second,
        shownCount = 1,
        lastShownEpochDay = 20100L + step,
        lastShownAtMillis = 1000L + step,
      )
    }

    // Next pick advances to cycle 2 and avoids immediate back-to-back repeat of last item
    val cycleTwoFirst = QuoteSelectionEngine.selectNextQuote(
      allQuotes = smallSample,
      states = seenStates,
      seed = 999L,
    )!!
    assertEquals(2, cycleTwoFirst.second)
    assertNotEquals(pickedFirstCycle.last(), cycleTwoFirst.first.id)
  }
}
