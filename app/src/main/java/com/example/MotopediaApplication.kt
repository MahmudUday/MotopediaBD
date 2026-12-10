package com.example

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.MotopediaRepository
import com.example.worker.DailySyncWorker
import com.example.worker.NotificationHelper
import coil.ImageLoader
import coil.ImageLoaderFactory
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class MotopediaApplication : Application(), Configuration.Provider, ImageLoaderFactory {

  val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
  val prefsRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
  val repository: MotopediaRepository by lazy {
    MotopediaRepository(context = this, database = database, prefs = prefsRepository)
  }

  override val workManagerConfiguration: Configuration
    get() = Configuration.Builder().build()

  override fun newImageLoader(): ImageLoader =
    ImageLoader.Builder(this)
      .okHttpClient {
        OkHttpClient.Builder()
          .addInterceptor { chain ->
            val request =
              chain.request().newBuilder()
                .header("User-Agent", "MOTOPEDIA-BD/1.0 (Android; https://itsuday.vercel.app)")
                .header("Referer", "https://commons.wikimedia.org/")
                .header("Accept", "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8")
                .build()
            chain.proceed(request)
          }
          .connectTimeout(20, TimeUnit.SECONDS)
          .readTimeout(30, TimeUnit.SECONDS)
          .build()
      }
      .crossfade(true)
      .build()

  override fun onCreate() {
    super.onCreate()
    NotificationHelper.createChannels(this)
    if (!WorkManager.isInitialized()) {
      WorkManager.initialize(this, workManagerConfiguration)
    }
    DailySyncWorker.schedule(this)
  }
}
