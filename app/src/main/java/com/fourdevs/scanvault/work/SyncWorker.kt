package com.fourdevs.scanvault.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.fourdevs.scanvault.core.notifications.NotificationHelper
import com.fourdevs.scanvault.core.util.AppResult
import com.fourdevs.scanvault.domain.repository.FirebaseSyncRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncRepository: FirebaseSyncRepository,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return when (val result = syncRepository.syncPendingDocuments()) {
            is AppResult.Success -> {
                notificationHelper.showSyncSuccess()
                Result.success()
            }
            is AppResult.Error -> {
                notificationHelper.showSyncFailed()
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
            else -> Result.failure()
        }
    }

    companion object {
        fun enqueuePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "scanvault_sync",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun enqueueOneTime(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}