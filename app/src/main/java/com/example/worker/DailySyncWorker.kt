package com.example.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MotopediaApplication
import com.example.data.local.AppLanguage
import com.example.data.repository.SyncResult
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

class DailySyncWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val app = applicationContext as? MotopediaApplication ?: return Result.failure()
    val repo = app.repository
    repo.ensureSeeded()

    val settings = repo.prefs.settingsFlow.first()
    return when (val result = repo.syncFromCloud()) {
      is SyncResult.Success -> {
        val totalChanges = result.newModelsCount + result.priceChangesCount + result.newNewsCount
        if (settings.notificationsEnabled && totalChanges > 0) {
          val isBn = settings.language == AppLanguage.BN
          val title =
            if (isBn) "MOTOPEDIA BD আপডেট" else "MOTOPEDIA BD Updates Available"
          val body =
            if (isBn) {
              "${result.newModelsCount}টি নতুন মডেল, ${result.priceChangesCount}টি মূল্য পরিবর্তন, ${result.newNewsCount}টি সংবাদ।"
            } else {
              "${result.newModelsCount} new models, ${result.priceChangesCount} price changes, ${result.newNewsCount} news."
            }
          NotificationHelper.showUpdateNotification(applicationContext, title, body, 1001)
        }
        Result.success()
      }
      is SyncResult.OfflineSeedMode -> Result.success()
      is SyncResult.Error -> if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
  }

  companion object {
    private const val WORK_NAME = "motopedia_daily_cloud_sync"

    fun schedule(context: Context) {
      val constraints =
        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
      val request =
        PeriodicWorkRequestBuilder<DailySyncWorker>(12, TimeUnit.HOURS)
          .setConstraints(constraints)
          .build()
      WorkManager.getInstance(context)
        .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }
  }
}
