package com.example.models

import kotlinx.serialization.Serializable

@Serializable
data class SubtaskItem(
  val id: String,
  val title: String,
  val isDone: Boolean = false,
)

@Serializable
data class UserSettings(
  val onboardingCompleted: Boolean = false,
  val language: AppLanguage = AppLanguage.ENGLISH,
  val calendarSystem: CalendarSystem = CalendarSystem.GREGORIAN,
  val autoSeason: Boolean = true,
  val manualSeason: Season = Season.SPRING,
  val hemisphere: Hemisphere = Hemisphere.NORTHERN,
  val timeOfDayPreset: TimeOfDayPreset = TimeOfDayPreset.AUTO,
  val weatherMode: WeatherMode = WeatherMode.CLEAR,
  val graphicsProfile: GraphicsProfile = GraphicsProfile.AUTO,
  val reducedMotion: Boolean = false,
  val use2DFallback: Boolean = false,
  val themeMode: ThemePreferenceMode = ThemePreferenceMode.SYSTEM_DEFAULT,
  val themeId: AppThemeId = AppThemeId.FOREST_SANCTUARY,
  val systemLightThemeId: AppThemeId = AppThemeId.FOREST_SANCTUARY,
  val systemDarkThemeId: AppThemeId = AppThemeId.MIDNIGHT_GARDEN,
  val soundEnabled: Boolean = false,
  val hapticsEnabled: Boolean = true,
  val masterVolume: Float = 0.6f,
  val windVolume: Float = 0.5f,
  val birdsVolume: Float = 0.6f,
  val waterVolume: Float = 0.5f,
  val rainVolume: Float = 0.4f,
  val insectsVolume: Float = 0.3f,
  val notificationsEnabled: Boolean = false,
  // Daily Quotes & Notifications
  val quoteLanguageMode: QuoteLanguageMode = QuoteLanguageMode.MATCH_APP,
  val quoteNotificationFrequency: QuoteNotificationFrequency = QuoteNotificationFrequency.OFF,
  val quoteNotificationHour: Int = 8,
  val quoteNotificationMinute: Int = 30,
  val quoteTopicsCsv: String = "", // empty means all topics
  // Customizable Home / Today dashboard cards
  val homeCardsOrderCsv: String = HomeDashboardCard.entries.joinToString(",") { it.name },
  val hiddenHomeCardsCsv: String = "",
)

data class GoalProgressResult(
  val goalId: Long,
  val progressPercent: Float,
  val growthStage: GrowthStage,
  val isManualEstimate: Boolean,
  val completedTasksCount: Int,
  val eligibleTasksCount: Int,
  val plannedTasksCount: Int,
  val cancelledTasksCount: Int,
  val overdueTasksCount: Int,
  val completedMilestonesCount: Int,
  val totalMilestonesCount: Int,
  val nextMilestoneTitle: String?,
  val derivedFromChildren: Boolean,
)

data class PeriodStats(
  val plannedTasks: Int,
  val eligibleTasks: Int,
  val completedTasks: Int,
  val overdueTasks: Int,
  val cancelledTasks: Int,
  val completionRatePercent: Float,
  val focusMinutes: Int,
)

data class HabitStats(
  val habitId: Long,
  val completedLast7Days: Int,
  val completedLast30Days: Int,
  val consistencyPercent30d: Float,
  val currentStreak: Int,
  val longestStreak: Int,
  val completedToday: Boolean,
  val restDayToday: Boolean = false,
  val restDaysLast30Days: Int = 0,
)

data class GentleInsight(
  val id: String,
  val titleEn: String,
  val titleFa: String,
  val bodyEn: String,
  val bodyFa: String,
  val categoryTag: String,
)

data class MemoryMarker(
  val id: Long,
  val title: String,
  val dateEpochDay: Long,
  val goalId: Long?,
  val goalTitle: String?,
  val milestoneTitle: String?,
  val note: String,
  val species: GoalSpecies,
)

data class TimeMachineSnapshot(
  val dateEpochDay: Long,
  val completedTasksCount: Int,
  val completedTaskTitles: List<String>,
  val activeGoalsCount: Int,
  val activeGoalTitles: List<String>,
  val journalEntriesCount: Int,
  val journalHighlights: List<String>,
  val milestonesCompletedCount: Int,
  val achievementsUnlockedCount: Int,
  val overallProgressPercent: Float,
)

data class GardenPlantNode(
  val goalId: Long,
  val title: String,
  val categoryKey: String,
  val customCategoryName: String?,
  val species: GoalSpecies,
  val growthStage: GrowthStage,
  val progressPercent: Float,
  val isCompleted: Boolean,
  val isArchived: Boolean,
  val targetDateEpochDay: Long?,
  val completedTasks: Int,
  val remainingTasks: Int,
  val nextMilestoneTitle: String?,
  val worldX: Float,
  val worldZ: Float,
)

data class GardenSceneState(
  val plants: List<GardenPlantNode> = emptyList(),
  val memoryMarkerCount: Int = 0,
  val season: Season = Season.SPRING,
  val normalizedHour: Float = 9.0f,
  val weatherMode: WeatherMode = WeatherMode.CLEAR,
  val graphicsProfile: GraphicsProfile = GraphicsProfile.MEDIUM,
  val reducedMotion: Boolean = false,
  val effectiveThemeId: AppThemeId = AppThemeId.FOREST_SANCTUARY,
)

@Serializable
data class MotivationalQuote(
  val id: String,
  val textEn: String,
  val textFa: String,
  val authorEn: String,
  val authorFa: String,
  val isAttributed: Boolean,
  val sourceNote: String,
  val topic: QuoteTopic,
)

enum class QuoteDisplayOrder {
  NEXT_FRESH,
  CYCLED_RESET,
}
