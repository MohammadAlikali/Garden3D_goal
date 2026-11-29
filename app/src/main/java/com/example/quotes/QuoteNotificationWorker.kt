package com.example.quotes

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.LifeGardenApp
import com.example.MainActivity
import com.example.R
import com.example.calendar.SolarHijriCalendar
import com.example.models.*
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class QuoteNotificationWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val app = applicationContext as? LifeGardenApp ?: return Result.success()
    val settings = app.preferencesRepository.settingsFlow.first()

    if (settings.quoteNotificationFrequency == QuoteNotificationFrequency.OFF) {
      return Result.success()
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        applicationContext,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return Result.success()
    }

    val todayDate = LocalDate.now()
    val todayEpoch = SolarHijriCalendar.todayEpochDay()
    val shouldFireToday = when (settings.quoteNotificationFrequency) {
      QuoteNotificationFrequency.OFF -> false
      QuoteNotificationFrequency.DAILY -> true
      QuoteNotificationFrequency.WEEKDAYS -> {
        val dow = todayDate.dayOfWeek
        dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY
      }
      QuoteNotificationFrequency.EVERY_OTHER_DAY -> (todayEpoch % 2L) == 0L
    }

    if (shouldFireToday) {
      val topics = parseTopicsCsv(settings.quoteTopicsCsv)
      val quote = app.quoteRepository.getOrPickDailyQuote(topics, todayEpoch)
      if (quote != null) {
        ensureChannel(applicationContext)
        val (title, body) = formatNotificationText(quote, settings)
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
          putExtra(EXTRA_OPEN_QUOTE_ID, quote.id)
        }
        val pendingIntent = PendingIntent.getActivity(
          applicationContext,
          quote.id.hashCode(),
          openIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
          .setSmallIcon(R.mipmap.ic_launcher_round)
          .setContentTitle(title)
          .setContentText(body)
          .setStyle(NotificationCompat.BigTextStyle().bigText(body))
          .setContentIntent(pendingIntent)
          .setPriority(NotificationCompat.PRIORITY_DEFAULT)
          .setAutoCancel(true)
          .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
      }
    }

    // Reschedule the next day's target window cleanly
    scheduleNext(applicationContext, settings)
    return Result.success()
  }

  private fun formatNotificationText(quote: MotivationalQuote, settings: UserSettings): Pair<String, String> {
    val effectiveLangMode = when (settings.quoteLanguageMode) {
      QuoteLanguageMode.MATCH_APP -> if (settings.language == AppLanguage.DARI) QuoteLanguageMode.DARI_ONLY else QuoteLanguageMode.ENGLISH_ONLY
      QuoteLanguageMode.ENGLISH_ONLY,
      QuoteLanguageMode.DARI_ONLY,
      QuoteLanguageMode.BILINGUAL -> settings.quoteLanguageMode
    }
    val title = when (effectiveLangMode) {
      QuoteLanguageMode.DARI_ONLY -> "حکمت روزانهٔ باغ زندگی"
      QuoteLanguageMode.BILINGUAL -> "Life Garden • حکمت روزانه"
      else -> "Life Garden • Daily Quote"
    }
    val body = when (effectiveLangMode) {
      QuoteLanguageMode.ENGLISH_ONLY -> "\"${quote.textEn}\" — ${quote.authorEn}"
      QuoteLanguageMode.DARI_ONLY -> "«${quote.textFa}» — ${quote.authorFa}"
      QuoteLanguageMode.BILINGUAL -> "${quote.textEn}\n${quote.textFa}"
      QuoteLanguageMode.MATCH_APP -> "\"${quote.textEn}\" — ${quote.authorEn}"
    }
    return title to body
  }

  companion object {
    const val CHANNEL_ID = "life_garden_daily_quotes"
    const val WORK_NAME = "life_garden_daily_quote_work"
    const val EXTRA_OPEN_QUOTE_ID = "extra_open_quote_id"
    private const val NOTIFICATION_ID = 4201

    fun ensureChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Daily Reflection Quotes",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "Optional daily offline motivational quotes in English and Dari."
        }
        manager.createNotificationChannel(channel)
      }
    }

    fun parseTopicsCsv(csv: String): Set<QuoteTopic> =
      csv.split(",")
        .mapNotNull { token ->
          val trimmed = token.trim()
          if (trimmed.isEmpty()) null else QuoteTopic.entries.find { it.name == trimmed }
        }
        .toSet()

    fun computeInitialDelayMinutes(hour: Int, minute: Int, now: LocalDateTime = LocalDateTime.now()): Long {
      var target = now.toLocalDate().atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
      if (!target.isAfter(now)) {
        target = target.plusDays(1)
      }
      return Duration.between(now, target).toMinutes().coerceAtLeast(1L)
    }

    fun scheduleNext(context: Context, settings: UserSettings) {
      val wm = WorkManager.getInstance(context)
      if (settings.quoteNotificationFrequency == QuoteNotificationFrequency.OFF) {
        wm.cancelUniqueWork(WORK_NAME)
        return
      }
      ensureChannel(context)
      val delayMin = computeInitialDelayMinutes(settings.quoteNotificationHour, settings.quoteNotificationMinute)
      val req = OneTimeWorkRequestBuilder<QuoteNotificationWorker>()
        .setInitialDelay(delayMin, TimeUnit.MINUTES)
        .addTag(WORK_NAME)
        .build()
      wm.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, req)
    }
  }
}
