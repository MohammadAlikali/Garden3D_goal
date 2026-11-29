package com.example.models

import kotlinx.serialization.Serializable

@Serializable
enum class GoalCategory(val key: String) {
  EDUCATION("education"),
  CAREER("career"),
  HEALTH("health"),
  FITNESS("fitness"),
  PERSONAL_DEVELOPMENT("personal_development"),
  CREATIVITY("creativity"),
  RELATIONSHIPS("relationships"),
  SPIRITUAL("spiritual"),
  FINANCE("finance"),
  FAMILY("family"),
  HOME("home"),
  COMMUNITY("community"),
  CUSTOM("custom");

  companion object {
    fun fromKey(key: String): GoalCategory = entries.find { it.key == key } ?: CUSTOM
  }
}

@Serializable
enum class GoalPeriod {
  VISION,
  YEARLY,
  MONTHLY,
  WEEKLY,
  CUSTOM,
}

@Serializable
enum class GoalSpecies(val defaultHeightScale: Float) {
  OAK(1.15f),
  MAPLE(1.05f),
  BIRCH(1.10f),
  WILLOW(1.08f),
  PINE(1.25f),
  CEDAR(1.30f),
  CHERRY_BLOSSOM(0.95f),
  APPLE(0.92f),
}

@Serializable
enum class GrowthStage(val level: Int) {
  SEED(1),
  SPROUT(2),
  YOUNG_PLANT(3),
  SAPLING(4),
  DEVELOPING_TREE(5),
  MATURE_TREE(6),
  FLOWERING_TREE(7);

  companion object {
    fun fromProgress(progressPercent: Float, isCompleted: Boolean): GrowthStage {
      if (isCompleted || progressPercent >= 100f) return FLOWERING_TREE
      return when {
        progressPercent <= 0f -> SEED
        progressPercent < 15f -> SPROUT
        progressPercent < 35f -> YOUNG_PLANT
        progressPercent < 55f -> SAPLING
        progressPercent < 80f -> DEVELOPING_TREE
        else -> MATURE_TREE
      }
    }
  }
}

@Serializable
enum class TaskStatus {
  NOT_STARTED,
  IN_PROGRESS,
  COMPLETED,
  POSTPONED,
  SKIPPED,
  CANCELLED,
}

@Serializable
enum class TaskPriority(val weightOrder: Int) {
  LOW(1),
  MEDIUM(2),
  HIGH(3),
  URGENT(4),
}

@Serializable
enum class RepeatSchedule {
  NONE,
  DAILY,
  WEEKLY,
  MONTHLY,
}

@Serializable
enum class HabitLogStatus {
  COMPLETED,
  REST_DAY,
  SKIPPED,
}

@Serializable
enum class Season {
  SPRING,
  SUMMER,
  AUTUMN,
  WINTER,
}

@Serializable
enum class Hemisphere {
  NORTHERN,
  SOUTHERN,
  TROPICAL,
}

@Serializable
enum class TimeOfDayPreset(val normalizedHour: Float?) {
  AUTO(null),
  DAWN(5.5f),
  MORNING(8.5f),
  NOON(12.5f),
  AFTERNOON(15.5f),
  GOLDEN_HOUR(17.75f),
  SUNSET(19.0f),
  NIGHT(22.5f),
}

@Serializable
enum class WeatherMode {
  CLEAR,
  CLOUDY,
  LIGHT_RAIN,
  HEAVY_RAIN,
  SNOW,
  FOG,
  WINDY,
}

@Serializable
enum class GraphicsProfile {
  AUTO,
  LOW,
  MEDIUM,
  HIGH,
}

/**
 * Exact 8 named visual themes (4 Light + 4 Dark).
 * System Default is handled separately via [ThemePreferenceMode.SYSTEM_DEFAULT].
 */
@Serializable
enum class AppThemeId(val isDark: Boolean) {
  // 4 Light Themes
  MORNING_MIST(false),
  FOREST_SANCTUARY(false),
  GOLDEN_HORIZON(false),
  ARCTIC_BLOOM(false),
  // 4 Dark Themes
  MIDNIGHT_GARDEN(true),
  EMERALD_ECLIPSE(true),
  OBSIDIAN_AURORA(true),
  TWILIGHT_EMBER(true);

  companion object {
    val lightThemes: List<AppThemeId> = entries.filter { !it.isDark }
    val darkThemes: List<AppThemeId> = entries.filter { it.isDark }

    fun fromPersisted(raw: String?): AppThemeId = when (raw) {
      null -> MORNING_MIST
      "FOREST_DAWN" -> FOREST_SANCTUARY
      "MIDNIGHT_FOREST" -> MIDNIGHT_GARDEN
      "AUTUMN_WARMTH" -> GOLDEN_HORIZON
      "WINTER_SERENITY" -> ARCTIC_BLOOM
      "SAKURA_BLOOM" -> ARCTIC_BLOOM
      "EMERALD_GLASS" -> EMERALD_ECLIPSE
      else -> runCatching { valueOf(raw) }.getOrDefault(MORNING_MIST)
    }
  }
}

@Serializable
enum class ThemePreferenceMode {
  SYSTEM_DEFAULT,
  EXPLICIT,
}

@Serializable
enum class AppLanguage(val code: String, val isRtl: Boolean) {
  ENGLISH("en", false),
  DARI("fa-AF", true),
}

@Serializable
enum class CalendarSystem {
  GREGORIAN,
  SOLAR_HIJRI,
}

@Serializable
enum class HabitFrequency {
  DAILY,
  WEEKLY,
  FLEXIBLE,
}

@Serializable
enum class JournalEntryType {
  DAILY_REFLECTION,
  FREE_WRITING,
  GOAL_NOTE,
  ACHIEVEMENT_MEMORY,
  GRATITUDE,
}

@Serializable
enum class QuoteTopic(val key: String) {
  GROWTH("growth"),
  CONSISTENCY("consistency"),
  PATIENCE("patience"),
  FOCUS("focus"),
  GRATITUDE("gratitude"),
  COURAGE("courage"),
  MINDFULNESS("mindfulness"),
  PURPOSE("purpose");

  companion object {
    fun fromKey(raw: String): QuoteTopic = entries.find { it.key.equals(raw, ignoreCase = true) } ?: GROWTH
  }
}

@Serializable
enum class QuoteLanguageMode {
  MATCH_APP,
  ENGLISH_ONLY,
  DARI_ONLY,
  BILINGUAL,
}

@Serializable
enum class QuoteNotificationFrequency {
  OFF,
  DAILY,
  WEEKDAYS,
  EVERY_OTHER_DAY,
}

@Serializable
enum class HomeDashboardCard {
  DAILY_PROGRESS,
  NEXT_ACTION,
  DAILY_QUOTE,
  QUICK_ACCESS,
  GARDEN_PREVIEW,
}
