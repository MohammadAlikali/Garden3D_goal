package com.example.core

import androidx.room.withTransaction
import com.example.database.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class LifeGardenBackupPayload(
  val schemaVersion: Int = 2,
  val exportedAtMillis: Long = System.currentTimeMillis(),
  val compass: LifeCompassEntity? = null,
  val customCategories: List<CustomCategoryEntity> = emptyList(),
  val goals: List<GoalEntity> = emptyList(),
  val milestones: List<MilestoneEntity> = emptyList(),
  val tasks: List<TaskEntity> = emptyList(),
  val habits: List<HabitEntity> = emptyList(),
  val habitLogs: List<HabitLogEntity> = emptyList(),
  val journalEntries: List<JournalEntryEntity> = emptyList(),
  val focusSessions: List<FocusSessionEntity> = emptyList(),
  val completionRecords: List<CompletionRecordEntity> = emptyList(),
  val achievements: List<AchievementEntity> = emptyList(),
  val snapshots: List<GardenSnapshotEntity> = emptyList(),
  val quoteStates: List<QuoteStateEntity> = emptyList(),
)

object BackupManager {

  private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  suspend fun exportJson(db: LifeGardenDatabase): String {
    val payload = LifeGardenBackupPayload(
      compass = db.lifeCompassDao().getCompass(),
      customCategories = db.customCategoryDao().getAllCategories(),
      goals = db.goalDao().getAllGoalsOnce(),
      milestones = db.milestoneDao().getAllMilestonesOnce(),
      tasks = db.taskDao().getAllTasksOnce(),
      habits = db.habitDao().getAllHabitsOnce(),
      habitLogs = db.habitLogDao().getAllLogsOnce(),
      journalEntries = db.journalDao().getAllEntriesOnce(),
      focusSessions = db.focusSessionDao().getAllSessionsOnce(),
      completionRecords = db.historyDao().getCompletionRecordsOnce(),
      achievements = db.historyDao().getAchievementsOnce(),
      snapshots = db.historyDao().getSnapshotsOnce(),
      quoteStates = db.quoteStateDao().getAllStatesOnce(),
    )
    return json.encodeToString(payload)
  }

  fun validateJson(rawJson: String): Result<LifeGardenBackupPayload> = runCatching {
    val parsed = json.decodeFromString<LifeGardenBackupPayload>(rawJson)
    require(parsed.schemaVersion >= 1) { "Unsupported backup schema version" }
    parsed
  }

  suspend fun restoreFromPayload(db: LifeGardenDatabase, payload: LifeGardenBackupPayload) {
    db.withTransaction {
      db.quoteStateDao().deleteAllStates()
      db.historyDao().deleteAllSnapshots()
      db.historyDao().deleteAllAchievements()
      db.historyDao().deleteAllCompletionRecords()
      db.focusSessionDao().deleteAllSessions()
      db.journalDao().deleteAllEntries()
      db.habitLogDao().deleteAllLogs()
      db.habitDao().deleteAllHabits()
      db.taskDao().deleteAllTasks()
      db.milestoneDao().deleteAllMilestones()
      db.goalDao().deleteAllGoals()
      db.customCategoryDao().getAllCategories().forEach {
        db.customCategoryDao().deleteCategory(it.id)
      }

      payload.compass?.let { db.lifeCompassDao().upsertCompass(it) }
      payload.customCategories.forEach { db.customCategoryDao().insertCategory(it) }
      payload.goals.forEach { db.goalDao().insertGoal(it) }
      payload.milestones.forEach { db.milestoneDao().insertMilestone(it) }
      payload.tasks.forEach { db.taskDao().insertTask(it) }
      payload.habits.forEach { db.habitDao().insertHabit(it) }
      payload.habitLogs.forEach { db.habitLogDao().insertLog(it) }
      payload.journalEntries.forEach { db.journalDao().insertEntry(it) }
      payload.focusSessions.forEach { db.focusSessionDao().insertSession(it) }
      payload.completionRecords.forEach { db.historyDao().insertCompletionRecord(it) }
      payload.achievements.forEach { db.historyDao().insertAchievement(it) }
      payload.snapshots.forEach { db.historyDao().upsertSnapshot(it) }
      payload.quoteStates.forEach { db.quoteStateDao().upsertState(it) }
    }
  }

  suspend fun exportCsv(db: LifeGardenDatabase): String {
    val goals = db.goalDao().getAllGoalsOnce()
    val tasks = db.taskDao().getAllTasksOnce()
    val sb = StringBuilder()
    sb.appendLine("Type,ID,Title,Category,Period_Or_Status,Target_Or_Date_EpochDay,GoalID,Weight_Or_ManualProgress,Archived_Or_Priority")
    for (g in goals) {
      sb.appendLine(
        listOf(
          "GOAL",
          g.id.toString(),
          csvEscape(g.title),
          csvEscape(g.customCategoryName ?: g.categoryKey),
          g.period.name,
          g.targetDateEpochDay?.toString() ?: "",
          g.parentGoalId?.toString() ?: "",
          if (g.isManualProgress) g.manualProgressPercent.toString() else "auto",
          g.isArchived.toString(),
        ).joinToString(","),
      )
    }
    for (t in tasks) {
      sb.appendLine(
        listOf(
          "TASK",
          t.id.toString(),
          csvEscape(t.title),
          csvEscape(t.categoryKey),
          t.status.name,
          t.dateEpochDay.toString(),
          t.goalId?.toString() ?: "",
          t.weight.toString(),
          t.priority.name,
        ).joinToString(","),
      )
    }
    return sb.toString()
  }

  private fun csvEscape(raw: String): String {
    val cleaned = raw.replace("\"", "\"\"").replace("\n", " ")
    return "\"$cleaned\""
  }
}
