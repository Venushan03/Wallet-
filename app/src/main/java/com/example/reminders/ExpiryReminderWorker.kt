package com.example.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.VaultDatabase
import com.example.data.local.VaultPreferences
import com.example.data.repository.CardRepository
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

class ExpiryReminderWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val prefs = VaultPreferences(applicationContext)
    val settings = prefs.settingsFlow.first()
    if (!settings.expiryRemindersEnabled) return Result.success()

    val db = VaultDatabase.getInstance(applicationContext)
    val repository = CardRepository(db.vaultDao())
    val cards = repository.getAllCardsOnce()
    ExpiryNotificationHelper.showExpiryAlert(
      context = applicationContext,
      cards = cards,
      leadDays = settings.expiryLeadDays,
      forceSummaryIfNone = false,
    )
    return Result.success()
  }

  companion object {
    private const val UNIQUE_WORK_NAME = "vcw_daily_expiry_check"

    fun scheduleDaily(context: Context) {
      val request =
        PeriodicWorkRequestBuilder<ExpiryReminderWorker>(24, TimeUnit.HOURS)
          .build()
      WorkManager.getInstance(context.applicationContext)
        .enqueueUniquePeriodicWork(
          UNIQUE_WORK_NAME,
          ExistingPeriodicWorkPolicy.UPDATE,
          request,
        )
    }

    fun cancel(context: Context) {
      WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
  }
}
