package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.models.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "life_garden_prefs")

/**
 * Lightweight synchronous startup snapshot to avoid any theme or language flash
 * during Activity creation before DataStore emits its first value.
 */
data class StartupThemeCache(
  val themeMode: ThemePreferenceMode,
  val themeId: AppThemeId,
  val systemLightThemeId: AppThemeId,
  val systemDarkThemeId: AppThemeId,
  val language: AppLanguage,
)

class UserPreferencesRepository(private val context: Context) {

  private val syncPrefs by lazy {
    context.getSharedPreferences("life_garden_startup_cache", Context.MODE_PRIVATE)
  }

  private object Keys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val LANGUAGE = stringPreferencesKey("language")
    val CALENDAR_SYSTEM = stringPreferencesKey("calendar_system")
    val AUTO_SEASON = booleanPreferencesKey("auto_season")
    val MANUAL_SEASON = stringPreferencesKey("manual_season")
    val HEMISPHERE = stringPreferencesKey("hemisphere")
    val TIME_OF_DAY_PRESET = stringPreferencesKey("time_of_day_preset")
    val WEATHER_MODE = stringPreferencesKey("weather_mode")
    val GRAPHICS_PROFILE = stringPreferencesKey("graphics_profile")
    val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
    val USE_2D_FALLBACK = booleanPreferencesKey("use_2d_fallback")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val THEME_ID = stringPreferencesKey("theme_id")
    val SYSTEM_LIGHT_THEME_ID = stringPreferencesKey("system_light_theme_id")
    val SYSTEM_DARK_THEME_ID = stringPreferencesKey("system_dark_theme_id")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val MASTER_VOLUME = floatPreferencesKey("master_volume")
    val WIND_VOLUME = floatPreferencesKey("wind_volume")
    val BIRDS_VOLUME = floatPreferencesKey("birds_volume")
    val WATER_VOLUME = floatPreferencesKey("water_volume")
    val RAIN_VOLUME = floatPreferencesKey("rain_volume")
    val INSECTS_VOLUME = floatPreferencesKey("insects_volume")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val QUOTE_LANG_MODE = stringPreferencesKey("quote_lang_mode")
    val QUOTE_NOTIF_FREQ = stringPreferencesKey("quote_notif_freq")
    val QUOTE_NOTIF_HOUR = intPreferencesKey("quote_notif_hour")
    val QUOTE_NOTIF_MINUTE = intPreferencesKey("quote_notif_minute")
    val QUOTE_TOPICS_CSV = stringPreferencesKey("quote_topics_csv")
    val HOME_CARDS_ORDER_CSV = stringPreferencesKey("home_cards_order_csv")
    val HIDDEN_HOME_CARDS_CSV = stringPreferencesKey("hidden_home_cards_csv")
  }

  fun readStartupCache(): StartupThemeCache = StartupThemeCache(
    themeMode = enumOrDefault(syncPrefs.getString("theme_mode", null), ThemePreferenceMode.SYSTEM_DEFAULT),
    themeId = AppThemeId.fromPersisted(syncPrefs.getString("theme_id", null)),
    systemLightThemeId = AppThemeId.fromPersisted(syncPrefs.getString("system_light_theme_id", AppThemeId.FOREST_SANCTUARY.name))
      .let { if (it.isDark) AppThemeId.FOREST_SANCTUARY else it },
    systemDarkThemeId = AppThemeId.fromPersisted(syncPrefs.getString("system_dark_theme_id", AppThemeId.MIDNIGHT_GARDEN.name))
      .let { if (!it.isDark) AppThemeId.MIDNIGHT_GARDEN else it },
    language = enumOrDefault(syncPrefs.getString("language", null), AppLanguage.ENGLISH),
  )

  private fun writeStartupCache(settings: UserSettings) {
    syncPrefs.edit()
      .putString("theme_mode", settings.themeMode.name)
      .putString("theme_id", settings.themeId.name)
      .putString("system_light_theme_id", settings.systemLightThemeId.name)
      .putString("system_dark_theme_id", settings.systemDarkThemeId.name)
      .putString("language", settings.language.name)
      .apply()
  }

  val settingsFlow: Flow<UserSettings> = context.dataStore.data
    .catch { exception ->
      if (exception is IOException) emit(emptyPreferences()) else throw exception
    }
    .map { prefs ->
      prefsToSettings(prefs).also { writeStartupCache(it) }
    }

  suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
    context.dataStore.edit { prefs ->
      val current = prefsToSettings(prefs)
      val updated = transform(current)
      prefs[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
      prefs[Keys.LANGUAGE] = updated.language.name
      prefs[Keys.CALENDAR_SYSTEM] = updated.calendarSystem.name
      prefs[Keys.AUTO_SEASON] = updated.autoSeason
      prefs[Keys.MANUAL_SEASON] = updated.manualSeason.name
      prefs[Keys.HEMISPHERE] = updated.hemisphere.name
      prefs[Keys.TIME_OF_DAY_PRESET] = updated.timeOfDayPreset.name
      prefs[Keys.WEATHER_MODE] = updated.weatherMode.name
      prefs[Keys.GRAPHICS_PROFILE] = updated.graphicsProfile.name
      prefs[Keys.REDUCED_MOTION] = updated.reducedMotion
      prefs[Keys.USE_2D_FALLBACK] = updated.use2DFallback
      prefs[Keys.THEME_MODE] = updated.themeMode.name
      prefs[Keys.THEME_ID] = updated.themeId.name
      prefs[Keys.SYSTEM_LIGHT_THEME_ID] = updated.systemLightThemeId.name
      prefs[Keys.SYSTEM_DARK_THEME_ID] = updated.systemDarkThemeId.name
      prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
      prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
      prefs[Keys.MASTER_VOLUME] = updated.masterVolume
      prefs[Keys.WIND_VOLUME] = updated.windVolume
      prefs[Keys.BIRDS_VOLUME] = updated.birdsVolume
      prefs[Keys.WATER_VOLUME] = updated.waterVolume
      prefs[Keys.RAIN_VOLUME] = updated.rainVolume
      prefs[Keys.INSECTS_VOLUME] = updated.insectsVolume
      prefs[Keys.NOTIFICATIONS_ENABLED] = updated.notificationsEnabled
      prefs[Keys.QUOTE_LANG_MODE] = updated.quoteLanguageMode.name
      prefs[Keys.QUOTE_NOTIF_FREQ] = updated.quoteNotificationFrequency.name
      prefs[Keys.QUOTE_NOTIF_HOUR] = updated.quoteNotificationHour
      prefs[Keys.QUOTE_NOTIF_MINUTE] = updated.quoteNotificationMinute
      prefs[Keys.QUOTE_TOPICS_CSV] = updated.quoteTopicsCsv
      prefs[Keys.HOME_CARDS_ORDER_CSV] = updated.homeCardsOrderCsv
      prefs[Keys.HIDDEN_HOME_CARDS_CSV] = updated.hiddenHomeCardsCsv
      writeStartupCache(updated)
    }
  }

  private fun prefsToSettings(prefs: Preferences): UserSettings {
    val rawTheme = prefs[Keys.THEME_ID]
    val migratedTheme = AppThemeId.fromPersisted(rawTheme)
    val explicitModeOrDefault = if (prefs.contains(Keys.THEME_MODE)) {
      enumOrDefault(prefs[Keys.THEME_MODE], ThemePreferenceMode.SYSTEM_DEFAULT)
    } else if (rawTheme != null) {
      ThemePreferenceMode.EXPLICIT
    } else {
      ThemePreferenceMode.SYSTEM_DEFAULT
    }

    val lightTheme = AppThemeId.fromPersisted(prefs[Keys.SYSTEM_LIGHT_THEME_ID] ?: AppThemeId.FOREST_SANCTUARY.name)
      .let { if (it.isDark) AppThemeId.FOREST_SANCTUARY else it }
    val darkTheme = AppThemeId.fromPersisted(prefs[Keys.SYSTEM_DARK_THEME_ID] ?: AppThemeId.MIDNIGHT_GARDEN.name)
      .let { if (!it.isDark) AppThemeId.MIDNIGHT_GARDEN else it }

    return UserSettings(
      onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
      language = enumOrDefault(prefs[Keys.LANGUAGE], AppLanguage.ENGLISH),
      calendarSystem = enumOrDefault(prefs[Keys.CALENDAR_SYSTEM], CalendarSystem.GREGORIAN),
      autoSeason = prefs[Keys.AUTO_SEASON] ?: true,
      manualSeason = enumOrDefault(prefs[Keys.MANUAL_SEASON], Season.SPRING),
      hemisphere = enumOrDefault(prefs[Keys.HEMISPHERE], Hemisphere.NORTHERN),
      timeOfDayPreset = enumOrDefault(prefs[Keys.TIME_OF_DAY_PRESET], TimeOfDayPreset.AUTO),
      weatherMode = enumOrDefault(prefs[Keys.WEATHER_MODE], WeatherMode.CLEAR),
      graphicsProfile = enumOrDefault(prefs[Keys.GRAPHICS_PROFILE], GraphicsProfile.AUTO),
      reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
      use2DFallback = prefs[Keys.USE_2D_FALLBACK] ?: false,
      themeMode = explicitModeOrDefault,
      themeId = migratedTheme,
      systemLightThemeId = lightTheme,
      systemDarkThemeId = darkTheme,
      soundEnabled = prefs[Keys.SOUND_ENABLED] ?: false,
      hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
      masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.6f,
      windVolume = prefs[Keys.WIND_VOLUME] ?: 0.5f,
      birdsVolume = prefs[Keys.BIRDS_VOLUME] ?: 0.6f,
      waterVolume = prefs[Keys.WATER_VOLUME] ?: 0.5f,
      rainVolume = prefs[Keys.RAIN_VOLUME] ?: 0.4f,
      insectsVolume = prefs[Keys.INSECTS_VOLUME] ?: 0.3f,
      notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
      quoteLanguageMode = enumOrDefault(prefs[Keys.QUOTE_LANG_MODE], QuoteLanguageMode.MATCH_APP),
      quoteNotificationFrequency = enumOrDefault(prefs[Keys.QUOTE_NOTIF_FREQ], QuoteNotificationFrequency.OFF),
      quoteNotificationHour = prefs[Keys.QUOTE_NOTIF_HOUR] ?: 8,
      quoteNotificationMinute = prefs[Keys.QUOTE_NOTIF_MINUTE] ?: 30,
      quoteTopicsCsv = prefs[Keys.QUOTE_TOPICS_CSV] ?: "",
      homeCardsOrderCsv = prefs[Keys.HOME_CARDS_ORDER_CSV]
        ?: HomeDashboardCard.entries.joinToString(",") { it.name },
      hiddenHomeCardsCsv = prefs[Keys.HIDDEN_HOME_CARDS_CSV] ?: "",
    )
  }

  companion object {
    fun resolveHardwareGraphicsProfile(): GraphicsProfile {
      val cores = Runtime.getRuntime().availableProcessors()
      val maxMemMb = Runtime.getRuntime().maxMemory() / (1024 * 1024)
      return when {
        cores <= 4 || maxMemMb < 192 -> GraphicsProfile.LOW
        cores >= 8 && maxMemMb >= 384 -> GraphicsProfile.HIGH
        else -> GraphicsProfile.MEDIUM
      }
    }
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T =
    if (raw == null) default else runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
}
