package com.example.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeCompassDao {
  @Query("SELECT * FROM life_compass WHERE id = 1")
  fun observeCompass(): Flow<LifeCompassEntity?>

  @Query("SELECT * FROM life_compass WHERE id = 1")
  suspend fun getCompass(): LifeCompassEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCompass(compass: LifeCompassEntity)
}

@Dao
interface CustomCategoryDao {
  @Query("SELECT * FROM custom_categories ORDER BY id ASC")
  fun observeCategories(): Flow<List<CustomCategoryEntity>>

  @Query("SELECT * FROM custom_categories ORDER BY id ASC")
  suspend fun getAllCategories(): List<CustomCategoryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCategory(category: CustomCategoryEntity): Long

  @Query("DELETE FROM custom_categories WHERE id = :id")
  suspend fun deleteCategory(id: Long)
}

@Dao
interface GoalDao {
  @Query("SELECT * FROM goals ORDER BY isCompleted ASC, createdAtMillis DESC")
  fun observeAllGoals(): Flow<List<GoalEntity>>

  @Query("SELECT * FROM goals ORDER BY id ASC")
  suspend fun getAllGoalsOnce(): List<GoalEntity>

  @Query("SELECT * FROM goals WHERE id = :id")
  suspend fun getGoalById(id: Long): GoalEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertGoal(goal: GoalEntity): Long

  @Update
  suspend fun updateGoal(goal: GoalEntity)

  @Query("DELETE FROM goals WHERE id = :id")
  suspend fun deleteGoalById(id: Long)

  @Query("DELETE FROM goals")
  suspend fun deleteAllGoals()
}

@Dao
interface MilestoneDao {
  @Query("SELECT * FROM milestones ORDER BY sortOrder ASC, id ASC")
  fun observeAllMilestones(): Flow<List<MilestoneEntity>>

  @Query("SELECT * FROM milestones ORDER BY sortOrder ASC, id ASC")
  suspend fun getAllMilestonesOnce(): List<MilestoneEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMilestone(milestone: MilestoneEntity): Long

  @Update
  suspend fun updateMilestone(milestone: MilestoneEntity)

  @Query("DELETE FROM milestones WHERE id = :id")
  suspend fun deleteMilestoneById(id: Long)

  @Query("DELETE FROM milestones WHERE goalId = :goalId")
  suspend fun deleteByGoalId(goalId: Long)

  @Query("DELETE FROM milestones")
  suspend fun deleteAllMilestones()
}

@Dao
interface TaskDao {
  @Query("SELECT * FROM tasks ORDER BY dateEpochDay ASC, isMostImportant DESC, priority DESC, sortOrder ASC, id ASC")
  fun observeAllTasks(): Flow<List<TaskEntity>>

  @Query("SELECT * FROM tasks ORDER BY id ASC")
  suspend fun getAllTasksOnce(): List<TaskEntity>

  @Query("SELECT * FROM tasks WHERE id = :id")
  suspend fun getTaskById(id: Long): TaskEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTask(task: TaskEntity): Long

  @Update
  suspend fun updateTask(task: TaskEntity)

  @Query("DELETE FROM tasks WHERE id = :id")
  suspend fun deleteTaskById(id: Long)

  @Query("DELETE FROM tasks")
  suspend fun deleteAllTasks()
}

@Dao
interface HabitDao {
  @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY id ASC")
  fun observeActiveHabits(): Flow<List<HabitEntity>>

  @Query("SELECT * FROM habits ORDER BY id ASC")
  suspend fun getAllHabitsOnce(): List<HabitEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHabit(habit: HabitEntity): Long

  @Update
  suspend fun updateHabit(habit: HabitEntity)

  @Query("DELETE FROM habits WHERE id = :id")
  suspend fun deleteHabitById(id: Long)

  @Query("DELETE FROM habits")
  suspend fun deleteAllHabits()
}

@Dao
interface HabitLogDao {
  @Query("SELECT * FROM habit_logs ORDER BY dateEpochDay DESC")
  fun observeAllLogs(): Flow<List<HabitLogEntity>>

  @Query("SELECT * FROM habit_logs ORDER BY id ASC")
  suspend fun getAllLogsOnce(): List<HabitLogEntity>

  @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateEpochDay = :epochDay LIMIT 1")
  suspend fun getLogForDay(habitId: Long, epochDay: Long): HabitLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: HabitLogEntity): Long

  @Update
  suspend fun updateLog(log: HabitLogEntity)

  @Query("DELETE FROM habit_logs WHERE id = :id")
  suspend fun deleteLogById(id: Long)

  @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
  suspend fun deleteByHabitId(habitId: Long)

  @Query("DELETE FROM habit_logs")
  suspend fun deleteAllLogs()
}

@Dao
interface JournalDao {
  @Query("SELECT * FROM journal_entries ORDER BY dateEpochDay DESC, createdAtMillis DESC")
  fun observeAllEntries(): Flow<List<JournalEntryEntity>>

  @Query("SELECT * FROM journal_entries ORDER BY id ASC")
  suspend fun getAllEntriesOnce(): List<JournalEntryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEntry(entry: JournalEntryEntity): Long

  @Update
  suspend fun updateEntry(entry: JournalEntryEntity)

  @Query("DELETE FROM journal_entries WHERE id = :id")
  suspend fun deleteEntryById(id: Long)

  @Query("DELETE FROM journal_entries")
  suspend fun deleteAllEntries()
}

@Dao
interface FocusSessionDao {
  @Query("SELECT * FROM focus_sessions ORDER BY startedAtMillis DESC")
  fun observeAllSessions(): Flow<List<FocusSessionEntity>>

  @Query("SELECT * FROM focus_sessions ORDER BY id ASC")
  suspend fun getAllSessionsOnce(): List<FocusSessionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSession(session: FocusSessionEntity): Long

  @Query("DELETE FROM focus_sessions")
  suspend fun deleteAllSessions()
}

@Dao
interface HistoryDao {
  @Query("SELECT * FROM completion_records ORDER BY timestampMillis DESC")
  fun observeCompletionRecords(): Flow<List<CompletionRecordEntity>>

  @Query("SELECT * FROM completion_records ORDER BY id ASC")
  suspend fun getCompletionRecordsOnce(): List<CompletionRecordEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCompletionRecord(record: CompletionRecordEntity): Long

  @Query("DELETE FROM completion_records")
  suspend fun deleteAllCompletionRecords()

  @Query("SELECT * FROM achievements ORDER BY unlockedAtMillis DESC")
  fun observeAchievements(): Flow<List<AchievementEntity>>

  @Query("SELECT * FROM achievements ORDER BY id ASC")
  suspend fun getAchievementsOnce(): List<AchievementEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAchievement(achievement: AchievementEntity): Long

  @Query("DELETE FROM achievements")
  suspend fun deleteAllAchievements()

  @Query("SELECT * FROM garden_snapshots ORDER BY dateEpochDay DESC")
  fun observeSnapshots(): Flow<List<GardenSnapshotEntity>>

  @Query("SELECT * FROM garden_snapshots ORDER BY dateEpochDay ASC")
  suspend fun getSnapshotsOnce(): List<GardenSnapshotEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSnapshot(snapshot: GardenSnapshotEntity)

  @Query("DELETE FROM garden_snapshots")
  suspend fun deleteAllSnapshots()
}

@Dao
interface QuoteStateDao {
  @Query("SELECT * FROM quote_states ORDER BY lastShownAtMillis DESC, quoteId ASC")
  fun observeAllStates(): Flow<List<QuoteStateEntity>>

  @Query("SELECT * FROM quote_states")
  suspend fun getAllStatesOnce(): List<QuoteStateEntity>

  @Query("SELECT * FROM quote_states WHERE quoteId = :quoteId LIMIT 1")
  suspend fun getState(quoteId: String): QuoteStateEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertState(state: QuoteStateEntity)

  @Query("DELETE FROM quote_states")
  suspend fun deleteAllStates()
}
