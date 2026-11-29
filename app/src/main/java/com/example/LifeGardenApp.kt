package com.example

import android.app.Application
import com.example.core.NatureSoundEngine
import com.example.core.ReminderWorker
import com.example.core.UserPreferencesRepository
import com.example.database.LifeGardenDatabase
import com.example.quotes.QuoteNotificationWorker
import com.example.quotes.QuoteRepository
import com.example.repositories.LifeGardenRepository

class LifeGardenApp : Application() {

  val database: LifeGardenDatabase by lazy { LifeGardenDatabase.getInstance(this) }
  val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
  val repository: LifeGardenRepository by lazy { LifeGardenRepository(database) }
  val quoteRepository: QuoteRepository by lazy { QuoteRepository(this, repository) }
  val soundEngine: NatureSoundEngine by lazy { NatureSoundEngine() }

  override fun onCreate() {
    super.onCreate()
    ReminderWorker.ensureChannel(this)
    QuoteNotificationWorker.ensureChannel(this)
  }
}
