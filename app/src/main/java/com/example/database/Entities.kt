package com.example.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.models.*
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "life_compass")
data class LifeCompassEntity(
  @PrimaryKey val id: Int = 1,
  val longTermVision: String = "",
  val prioritiesCsv: String = "",
  val coreValuesCsv: String = "",
  val improvementAreasCsv: String = "",
  val yearlyAmbitionsCsv: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val colorHex: Long = 0xFF4C956C,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "goals",
  indices = [Index("parentGoalId"), Index("categoryKey"), Index("isArchived")],
)
data class GoalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val description: String = "",
  val categoryKey: String = GoalCategory.PERSONAL_DEVELOPMENT.key,
  val customCategoryName: String? = null,
  val period: GoalPeriod = GoalPeriod.YEARLY,
  val parentGoalId: Long? = null,
  val species: GoalSpecies = GoalSpecies.OAK,
  val startDateEpochDay: Long,
  val targetDateEpochDay: Long? = null,
  val priority: TaskPriority = TaskPriority.MEDIUM,
  val successCriteria: String = "",
  val motivation: String = "",
  val nextAction: String = "",
  val obstacle: String = "",
  val alternativePlan: String = "",
  val implementationIntention: String = "",
  val notes: String = "",
  val isManualProgress: Boolean = false,
  val manualProgressPercent: Float = 0f,
  val isArchived: Boolean = false,
  val isCompleted: Boolean = false,
  val completedAtMillis: Long? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
  val gardenX: Float = 0f,
  val gardenZ: Float = 0f,
)

@Serializable
@Entity(
  tableName = "milestones",
  indices = [Index("goalId")],
)
data class MilestoneEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val goalId: Long,
  val title: String,
  val weight: Float = 1f,
  val isCompleted: Boolean = false,
  val completedAtMillis: Long? = null,
  val targetDateEpochDay: Long? = null,
  val sortOrder: Int = 0,
)

@Serializable
@Entity(
  tableName = "tasks",
  indices = [Index("dateEpochDay"), Index("goalId"), Index("status")],
)
data class TaskEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val description: String = "",
  val dateEpochDay: Long,
  val optionalTimeMinutes: Int? = null, // 0..1439
  val priority: TaskPriority = TaskPriority.MEDIUM,
  val status: TaskStatus = TaskStatus.NOT_STARTED,
  val estimatedMinutes: Int = 30,
  val actualMinutes: Int = 0,
  val categoryKey: String = GoalCategory.PERSONAL_DEVELOPMENT.key,
  val tagsCsv: String = "",
  val repeatSchedule: RepeatSchedule = RepeatSchedule.NONE,
  val goalId: Long? = null,
  val milestoneId: Long? = null,
  val weight: Float = 1f,
  val subtasksJson: String = "[]",
  val notes: String = "",
  val reminderMinutesBefore: Int? = null,
  val sortOrder: Int = 0,
  val isMostImportant: Boolean = false,
  val completedAtMillis: Long? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "habits",
  indices = [Index("goalId"), Index("isArchived")],
)
data class HabitEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val description: String = "",
  val frequency: HabitFrequency = HabitFrequency.DAILY,
  val targetPerWeek: Int = 7,
  val customDaysMask: Int = 0b1111111, // Mon..Sun bits
  val goalId: Long? = null,
  val reminderMinutes: Int? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val isArchived: Boolean = false,
)

@Serializable
@Entity(
  tableName = "habit_logs",
  indices = [Index("habitId"), Index("dateEpochDay")],
)
data class HabitLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val habitId: Long,
  val dateEpochDay: Long,
  val completed: Boolean = true,
  val status: HabitLogStatus = HabitLogStatus.COMPLETED,
  val note: String = "",
  val timestampMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "journal_entries",
  indices = [Index("dateEpochDay"), Index("goalId")],
)
data class JournalEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dateEpochDay: Long,
  val title: String = "",
  val content: String,
  val moodTag: String = "Calm",
  val tagsCsv: String = "",
  val gratitudeText: String = "",
  val goalId: Long? = null,
  val entryType: JournalEntryType = JournalEntryType.DAILY_REFLECTION,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
  tableName = "focus_sessions",
  indices = [Index("dateEpochDay"), Index("goalId"), Index("taskId")],
)
data class FocusSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val taskId: Long? = null,
  val goalId: Long? = null,
  val plannedMinutes: Int = 25,
  val actualSeconds: Int = 0,
  val isPomodoro: Boolean = true,
  val completed: Boolean = false,
  val startedAtMillis: Long,
  val endedAtMillis: Long? = null,
  val dateEpochDay: Long,
)

@Serializable
@Entity(
  tableName = "completion_records",
  indices = [Index("dateEpochDay"), Index("goalId")],
)
data class CompletionRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val entityType: String, // "TASK", "MILESTONE", "GOAL"
  val entityId: Long,
  val title: String,
  val goalId: Long? = null,
  val dateEpochDay: Long,
  val timestampMillis: Long = System.currentTimeMillis(),
  val progressSnapshot: Float = 0f,
)

@Serializable
@Entity(
  tableName = "achievements",
  indices = [Index("dateEpochDay"), Index("goalId")],
)
data class AchievementEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val key: String,
  val title: String,
  val description: String = "",
  val goalId: Long? = null,
  val milestoneId: Long? = null,
  val dateEpochDay: Long,
  val unlockedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "garden_snapshots")
data class GardenSnapshotEntity(
  @PrimaryKey val dateEpochDay: Long,
  val overallProgress: Float,
  val completedGoalsCount: Int,
  val totalTreesCount: Int,
  val seasonName: String,
)

@Serializable
@Entity(
  tableName = "quote_states",
  indices = [Index("isFavorite"), Index("isHidden"), Index("shownInCycle"), Index("lastShownEpochDay")],
)
data class QuoteStateEntity(
  @PrimaryKey val quoteId: String,
  val isFavorite: Boolean = false,
  val isHidden: Boolean = false,
  val shownInCycle: Int = 0,
  val shownCount: Int = 0,
  val lastShownEpochDay: Long? = null,
  val lastShownAtMillis: Long? = null,
)
