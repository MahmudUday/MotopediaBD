package com.example

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.MotopediaRepository
import com.example.worker.DailySyncWorker
import com.example.worker.NotificationHelper

class MotopediaApplication : Application(), Configuration.Provider {

  val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
  val prefsRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
  val repository: MotopediaRepository by lazy {
    MotopediaRepository(context = this, database = database, prefs = prefsRepository)
  }

  override val workManagerConfiguration: Configuration
    get() = Configuration.Builder().build()

  override fun onCreate() {
    super.onCreate()
    NotificationHelper.createChannels(this)
    if (!WorkManager.isInitialized()) {
      WorkManager.initialize(this, workManagerConfiguration)
    }
    DailySyncWorker.schedule(this)
  }
}
