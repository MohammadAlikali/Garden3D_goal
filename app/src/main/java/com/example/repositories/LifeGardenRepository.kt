package com.example.repositories

import androidx.room.withTransaction
import com.example.calendar.SolarHijriCalendar
import com.example.core.BackupManager
import com.example.core.LifeGardenBackupPayload
import com.example.core.ProgressEngine
import com.example.database.*
import com.example.models.*
import kotlinx.coroutines.flow.Flow
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

class LifeGardenRepository(private val db: LifeGardenDatabase) {

  val compassFlow: Flow<LifeCompassEntity?> = db.lifeCompassDao().observeCompass()
  val customCategoriesFlow: Flow<List<CustomCategoryEntity>> = db.customCategoryDao().observeCategories()
  val goalsFlow: Flow<List<GoalEntity>> = db.goalDao().observeAllGoals()
  val milestonesFlow: Flow<List<MilestoneEntity>> = db.milestoneDao().observeAllMilestones()
  val tasksFlow: Flow<List<TaskEntity>> = db.taskDao().observeAllTasks()
  val habitsFlow: Flow<List<HabitEntity>> = db.habitDao().observeActiveHabits()
  val habitLogsFlow: Flow<List<HabitLogEntity>> = db.habitLogDao().observeAllLogs()
  val journalFlow: Flow<List<JournalEntryEntity>> = db.journalDao().observeAllEntries()
  val focusSessionsFlow: Flow<List<FocusSessionEntity>> = db.focusSessionDao().observeAllSessions()
  val completionRecordsFlow: Flow<List<CompletionRecordEntity>> = db.historyDao().observeCompletionRecords()
  val achievementsFlow: Flow<List<AchievementEntity>> = db.historyDao().observeAchievements()
  val snapshotsFlow: Flow<List<GardenSnapshotEntity>> = db.historyDao().observeSnapshots()
  val quoteStatesFlow: Flow<List<QuoteStateEntity>> = db.quoteStateDao().observeAllStates()

  suspend fun saveCompass(compass: LifeCompassEntity) {
    db.lifeCompassDao().upsertCompass(compass.copy(updatedAtMillis = System.currentTimeMillis()))
  }

  suspend fun addCustomCategory(name: String, colorHex: Long = 0xFF4C956C): Long {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return -1L
    return db.customCategoryDao().insertCategory(CustomCategoryEntity(name = trimmed, colorHex = colorHex))
  }

  suspend fun deleteCustomCategory(id: Long) {
    db.customCategoryDao().deleteCategory(id)
  }

  suspend fun createGoal(goal: GoalEntity, initialMilestones: List<Pair<String, Float>> = emptyList()): Long {
    val existingGoals = db.goalDao().getAllGoalsOnce()
    val (gx, gz) = if (goal.gardenX == 0f && goal.gardenZ == 0f) {
      computeNextGardenPosition(existingGoals)
    } else {
      goal.gardenX to goal.gardenZ
    }
    var newId = 0L
    db.withTransaction {
      newId = db.goalDao().insertGoal(goal.copy(gardenX = gx, gardenZ = gz))
      initialMilestones.forEachIndexed { index, (mTitle, weight) ->
        if (mTitle.isNotBlank()) {
          db.milestoneDao().insertMilestone(
            MilestoneEntity(
              goalId = newId,
              title = mTitle.trim(),
              weight = weight.coerceAtLeast(1f),
              sortOrder = index,
            ),
          )
        }
      }
      val existingAchievements = db.historyDao().getAchievementsOnce()
      if (existingAchievements.none { it.key == "first_seed" }) {
        db.historyDao().insertAchievement(
          AchievementEntity(
            key = "first_seed",
            title = "First Seed Planted",
            description = "Planted \"${goal.title}\" in your Life Garden.",
            goalId = newId,
            dateEpochDay = SolarHijriCalendar.todayEpochDay(),
          ),
        )
      }
      recordTodaySnapshotInternal()
    }
    return newId
  }

  suspend fun updateGoal(goal: GoalEntity) {
    db.withTransaction {
      val now = System.currentTimeMillis()
      val updated = goal.copy(updatedAtMillis = now)
      db.goalDao().updateGoal(updated)
      if (updated.isCompleted && goal.completedAtMillis == null) {
        val today = SolarHijriCalendar.todayEpochDay()
        db.historyDao().insertCompletionRecord(
          CompletionRecordEntity(
            entityType = "GOAL",
            entityId = updated.id,
            title = updated.title,
            goalId = updated.id,
            dateEpochDay = today,
            progressSnapshot = 100f,
          ),
        )
        db.historyDao().insertAchievement(
          AchievementEntity(
            key = "goal_completed_${updated.id}",
            title = "Flowering Crown: ${updated.title}",
            description = "Completed goal \"${updated.title}\" — now an enduring landmark in your garden.",
            goalId = updated.id,
            dateEpochDay = today,
          ),
        )
      }
      recordTodaySnapshotInternal()
    }
  }

  suspend fun archiveGoal(goalId: Long, archived: Boolean) {
    val g = db.goalDao().getGoalById(goalId) ?: return
    db.goalDao().updateGoal(g.copy(isArchived = archived, updatedAtMillis = System.currentTimeMillis()))
  }

  suspend fun deleteGoal(goalId: Long) {
    db.withTransaction {
      db.milestoneDao().deleteByGoalId(goalId)
      db.taskDao().getAllTasksOnce().filter { it.goalId == goalId }.forEach {
        db.taskDao().updateTask(it.copy(goalId = null, milestoneId = null))
      }
      db.goalDao().deleteGoalById(goalId)
      recordTodaySnapshotInternal()
    }
  }

  suspend fun addMilestone(goalId: Long, title: String, weight: Float, targetEpochDay: Long? = null): Long {
    val count = db.milestoneDao().getAllMilestonesOnce().count { it.goalId == goalId }
    return db.milestoneDao().insertMilestone(
      MilestoneEntity(
        goalId = goalId,
        title = title.trim(),
        weight = weight.coerceAtLeast(1f),
        targetDateEpochDay = targetEpochDay,
        sortOrder = count,
      ),
    )
  }

  suspend fun toggleMilestoneCompleted(milestone: MilestoneEntity) {
    db.withTransaction {
      val nowCompleted = !milestone.isCompleted
      val today = SolarHijriCalendar.todayEpochDay()
      val updated = milestone.copy(
        isCompleted = nowCompleted,
        completedAtMillis = if (nowCompleted) System.currentTimeMillis() else null,
      )
      db.milestoneDao().updateMilestone(updated)
      if (nowCompleted) {
        db.historyDao().insertCompletionRecord(
          CompletionRecordEntity(
            entityType = "MILESTONE",
            entityId = updated.id,
            title = updated.title,
            goalId = updated.goalId,
            dateEpochDay = today,
            progressSnapshot = 0f,
          ),
        )
        db.historyDao().insertAchievement(
          AchievementEntity(
            key = "milestone_${updated.id}",
            title = updated.title,
            description = "Milestone reached on your path.",
            goalId = updated.goalId,
            milestoneId = updated.id,
            dateEpochDay = today,
          ),
        )
      }
      syncGoalCompletionFromEngine(updated.goalId)
      recordTodaySnapshotInternal()
    }
  }

  suspend fun deleteMilestone(id: Long) {
    db.milestoneDao().deleteMilestoneById(id)
  }

  suspend fun upsertTask(task: TaskEntity): Long {
    var savedId = task.id
    db.withTransaction {
      savedId = if (task.id == 0L) db.taskDao().insertTask(task) else {
        db.taskDao().updateTask(task)
        task.id
      }
      task.goalId?.let { syncGoalCompletionFromEngine(it) }
      recordTodaySnapshotInternal()
    }
    return savedId
  }

  suspend fun setTaskStatus(task: TaskEntity, newStatus: TaskStatus) {
    db.withTransaction {
      val now = System.currentTimeMillis()
      val today = SolarHijriCalendar.todayEpochDay()
      val updated = task.copy(
        status = newStatus,
        completedAtMillis = if (newStatus == TaskStatus.COMPLETED) now else null,
      )
      db.taskDao().updateTask(updated)
      if (newStatus == TaskStatus.COMPLETED) {
        val allGoals = db.goalDao().getAllGoalsOnce()
        val allMilestones = db.milestoneDao().getAllMilestonesOnce()
        val allTasks = db.taskDao().getAllTasksOnce()
        val goalProgress = task.goalId?.let { gid ->
          allGoals.find { it.id == gid }?.let { g ->
            ProgressEngine.computeGoalProgress(g, allGoals, allMilestones, allTasks, today).progressPercent
          }
        } ?: 0f

        db.historyDao().insertCompletionRecord(
          CompletionRecordEntity(
            entityType = "TASK",
            entityId = updated.id,
            title = updated.title,
            goalId = updated.goalId,
            dateEpochDay = today,
            progressSnapshot = goalProgress,
          ),
        )

        if (updated.repeatSchedule != RepeatSchedule.NONE) {
          val nextDay = when (updated.repeatSchedule) {
            RepeatSchedule.DAILY -> updated.dateEpochDay + 1
            RepeatSchedule.WEEKLY -> updated.dateEpochDay + 7
            RepeatSchedule.MONTHLY -> updated.dateEpochDay + 30
            RepeatSchedule.NONE -> updated.dateEpochDay
          }
          val alreadyExists = allTasks.any {
            it.title == updated.title && it.dateEpochDay == nextDay && it.goalId == updated.goalId
          }
          if (!alreadyExists) {
            db.taskDao().insertTask(
              updated.copy(
                id = 0,
                dateEpochDay = nextDay,
                status = TaskStatus.NOT_STARTED,
                completedAtMillis = null,
                createdAtMillis = now,
              ),
            )
          }
        }
      }
      updated.goalId?.let { syncGoalCompletionFromEngine(it) }
      recordTodaySnapshotInternal()
    }
  }

  suspend fun rescheduleTask(task: TaskEntity, newDateEpochDay: Long) {
    db.taskDao().updateTask(
      task.copy(
        dateEpochDay = newDateEpochDay,
        status = if (task.status == TaskStatus.POSTPONED) TaskStatus.NOT_STARTED else task.status,
      ),
    )
  }

  suspend fun postponeTaskToTomorrow(task: TaskEntity, todayEpochDay: Long) {
    val tomorrow = maxOf(todayEpochDay + 1, task.dateEpochDay + 1)
    db.taskDao().updateTask(
      task.copy(
        dateEpochDay = tomorrow,
        status = TaskStatus.POSTPONED,
        completedAtMillis = null,
      ),
    )
  }

  suspend fun deleteTask(task: TaskEntity) {
    db.withTransaction {
      db.taskDao().deleteTaskById(task.id)
      task.goalId?.let { syncGoalCompletionFromEngine(it) }
      recordTodaySnapshotInternal()
    }
  }

  suspend fun addHabit(habit: HabitEntity): Long = db.habitDao().insertHabit(habit)

  suspend fun toggleHabitForDay(habitId: Long, epochDay: Long) {
    db.withTransaction {
      val existing = db.habitLogDao().getLogForDay(habitId, epochDay)
      if (existing != null && existing.status == HabitLogStatus.COMPLETED) {
        db.habitLogDao().deleteLogById(existing.id)
      } else if (existing != null) {
        db.habitLogDao().updateLog(
          existing.copy(
            completed = true,
            status = HabitLogStatus.COMPLETED,
            timestampMillis = System.currentTimeMillis(),
          ),
        )
      } else {
        db.habitLogDao().insertLog(
          HabitLogEntity(
            habitId = habitId,
            dateEpochDay = epochDay,
            completed = true,
            status = HabitLogStatus.COMPLETED,
          ),
        )
      }
    }
  }

  suspend fun setHabitDayStatus(habitId: Long, epochDay: Long, status: HabitLogStatus?) {
    db.withTransaction {
      val existing = db.habitLogDao().getLogForDay(habitId, epochDay)
      if (status == null) {
        if (existing != null) db.habitLogDao().deleteLogById(existing.id)
      } else if (existing != null) {
        db.habitLogDao().updateLog(
          existing.copy(
            completed = status == HabitLogStatus.COMPLETED,
            status = status,
            timestampMillis = System.currentTimeMillis(),
          ),
        )
      } else {
        db.habitLogDao().insertLog(
          HabitLogEntity(
            habitId = habitId,
            dateEpochDay = epochDay,
            completed = status == HabitLogStatus.COMPLETED,
            status = status,
          ),
        )
      }
    }
  }

  suspend fun deleteHabit(habitId: Long) {
    db.withTransaction {
      db.habitLogDao().deleteByHabitId(habitId)
      db.habitDao().deleteHabitById(habitId)
    }
  }

  suspend fun upsertJournalEntry(entry: JournalEntryEntity): Long {
    val now = System.currentTimeMillis()
    return if (entry.id == 0L) {
      db.journalDao().insertEntry(entry.copy(createdAtMillis = now, updatedAtMillis = now))
    } else {
      db.journalDao().updateEntry(entry.copy(updatedAtMillis = now))
      entry.id
    }
  }

  suspend fun deleteJournalEntry(id: Long) {
    db.journalDao().deleteEntryById(id)
  }

  suspend fun recordFocusSession(session: FocusSessionEntity): Long =
    db.focusSessionDao().insertSession(session)

  // Quote persistence helpers
  suspend fun getQuoteStatesOnce(): List<QuoteStateEntity> = db.quoteStateDao().getAllStatesOnce()

  suspend fun markQuoteShown(quoteId: String, cycle: Int, epochDay: Long, nowMillis: Long) {
    val prev = db.quoteStateDao().getState(quoteId)
    val next = if (prev == null) {
      QuoteStateEntity(
        quoteId = quoteId,
        shownInCycle = cycle,
        shownCount = 1,
        lastShownEpochDay = epochDay,
        lastShownAtMillis = nowMillis,
      )
    } else {
      prev.copy(
        shownInCycle = cycle,
        shownCount = prev.shownCount + 1,
        lastShownEpochDay = epochDay,
        lastShownAtMillis = nowMillis,
      )
    }
    db.quoteStateDao().upsertState(next)
  }

  suspend fun toggleQuoteFavorite(quoteId: String) {
    val prev = db.quoteStateDao().getState(quoteId) ?: QuoteStateEntity(quoteId = quoteId)
    db.quoteStateDao().upsertState(prev.copy(isFavorite = !prev.isFavorite))
  }

  suspend fun setQuoteHidden(quoteId: String, hidden: Boolean) {
    val prev = db.quoteStateDao().getState(quoteId) ?: QuoteStateEntity(quoteId = quoteId)
    db.quoteStateDao().upsertState(prev.copy(isHidden = hidden))
  }

  suspend fun exportJsonBackup(): String = BackupManager.exportJson(db)

  fun validateJsonBackup(raw: String): Result<LifeGardenBackupPayload> = BackupManager.validateJson(raw)

  suspend fun restoreJsonBackup(payload: LifeGardenBackupPayload) {
    BackupManager.restoreFromPayload(db, payload)
  }

  suspend fun exportCsv(): String = BackupManager.exportCsv(db)

  private suspend fun syncGoalCompletionFromEngine(goalId: Long) {
    val goal = db.goalDao().getGoalById(goalId) ?: return
    if (goal.isManualProgress) return
    val allGoals = db.goalDao().getAllGoalsOnce()
    val allMilestones = db.milestoneDao().getAllMilestonesOnce()
    val allTasks = db.taskDao().getAllTasksOnce()
    val today = SolarHijriCalendar.todayEpochDay()
    val res = ProgressEngine.computeGoalProgress(goal, allGoals, allMilestones, allTasks, today)
    val shouldBeCompleted = res.progressPercent >= 99.9f && (res.eligibleTasksCount > 0 || res.totalMilestonesCount > 0)
    if (shouldBeCompleted != goal.isCompleted) {
      db.goalDao().updateGoal(
        goal.copy(
          isCompleted = shouldBeCompleted,
          completedAtMillis = if (shouldBeCompleted) System.currentTimeMillis() else null,
          updatedAtMillis = System.currentTimeMillis(),
        ),
      )
      if (shouldBeCompleted) {
        val existing = db.historyDao().getAchievementsOnce()
        if (existing.none { it.key == "goal_completed_${goal.id}" }) {
          db.historyDao().insertAchievement(
            AchievementEntity(
              key = "goal_completed_${goal.id}",
              title = "Flowering Crown: ${goal.title}",
              description = "Completed \"${goal.title}\" through steady action.",
              goalId = goal.id,
              dateEpochDay = today,
            ),
          )
        }
      }
    }
    goal.parentGoalId?.let { syncGoalCompletionFromEngine(it) }
  }

  private suspend fun recordTodaySnapshotInternal() {
    val today = SolarHijriCalendar.todayEpochDay()
    val goals = db.goalDao().getAllGoalsOnce()
    val milestones = db.milestoneDao().getAllMilestonesOnce()
    val tasks = db.taskDao().getAllTasksOnce()
    val overall = ProgressEngine.computeOverallProgress(goals, milestones, tasks, today)
    val completedCount = goals.count { it.isCompleted }
    db.historyDao().upsertSnapshot(
      GardenSnapshotEntity(
        dateEpochDay = today,
        overallProgress = overall,
        completedGoalsCount = completedCount,
        totalTreesCount = goals.count { !it.isArchived },
        seasonName = SolarHijriCalendar.currentSeasonForHemisphere(today, Hemisphere.NORTHERN).name,
      ),
    )
  }

  private fun computeNextGardenPosition(existingGoals: List<GoalEntity>): Pair<Float, Float> {
    val goldenAngle = 2.3999632f
    var index = existingGoals.size
    repeat(80) {
      val radius = 3.2f + sqrt(index.toFloat() + 1f) * 2.65f
      val angle = index * goldenAngle
      val x = cos(angle) * radius
      val z = sin(angle) * radius
      val streamX = sin(z * 0.14f) * 3.2f
      val nearStream = kotlin.math.abs(x - streamX) < 2.2f
      val nearPond = hypot(x - 5.2f, z - 3.5f) < 3.4f
      val tooCloseToTree = existingGoals.any { hypot(it.gardenX - x, it.gardenZ - z) < 2.4f }
      if (!nearStream && !nearPond && !tooCloseToTree && hypot(x, z) < 24f) {
        return x to z
      }
      index++
    }
    return -5.5f - (existingGoals.size % 5) * 2.2f to (existingGoals.size % 4) * 2.5f - 3f
  }
}
