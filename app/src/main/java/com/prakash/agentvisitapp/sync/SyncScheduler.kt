package com.prakash.agentvisitapp.sync

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

interface SyncScheduler {
    /** Ask for unsynced visits to be uploaded as soon as there is a network connection. */
    fun requestSync()
}

@Singleton
class WorkManagerSyncScheduler @Inject constructor(
    private val workManager: WorkManager,
) : SyncScheduler {

    override fun requestSync() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()

        // One sync chain for the whole app. REPLACE means a new request (a new visit, "Sync now")
        // runs at the next connection instead of waiting out an earlier run's backoff. If a run
        // is mid-upload it is cancelled; SyncEngine puts that visit back to PENDING and the
        // idempotent upload makes re-sending it safe.
        workManager.enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "visit-sync"
        /** WorkManager's minimum. Retries then wait 10s, 20s, 40s, ... up to 5 hours. */
        const val BACKOFF_SECONDS = 10L
    }
}
