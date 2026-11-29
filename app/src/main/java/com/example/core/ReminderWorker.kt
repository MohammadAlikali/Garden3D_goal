package com.example.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.R
import java.util.concurrent.TimeUnit

class ReminderWorker(
  appContext: Context,
  params: WorkerParameters,
) : Worker(appContext, params) {

  override fun doWork(): Result {
    val title = inputData.getString(KEY_TITLE) ?: return Result.success()
    val body = inputData.getString(KEY_BODY) ?: ""

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        applicationContext,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return Result.success()
    }

    ensureChannel(applicationContext)

    val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher_round)
      .setContentTitle(title)
      .setContentText(body)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setAutoCancel(true)
      .build()

    NotificationManagerCompat.from(applicationContext)
      .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    return Result.success()
  }

  companion object {
    const val CHANNEL_ID = "life_garden_reminders"
    const val KEY_TITLE = "title"
    const val KEY_BODY = "body"

    fun ensureChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Garden Reminders",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "Optional gentle reminders for scheduled tasks, habits, and goals."
        }
        manager.createNotificationChannel(channel)
      }
    }

    fun scheduleReminder(
      context: Context,
      uniqueTag: String,
      delayMinutes: Long,
      title: String,
      body: String,
    ) {
      if (delayMinutes <= 0) return
      val request = OneTimeWorkRequestBuilder<ReminderWorker>()
        .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
        .setInputData(workDataOf(KEY_TITLE to title, KEY_BODY to body))
        .addTag(uniqueTag)
        .build()
      WorkManager.getInstance(context)
        .enqueueUniqueWork(uniqueTag, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelReminder(context: Context, uniqueTag: String) {
      WorkManager.getInstance(context).cancelUniqueWork(uniqueTag)
    }
  }
}
