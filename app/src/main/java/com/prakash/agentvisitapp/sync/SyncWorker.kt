package com.prakash.agentvisitapp.sync

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException

/**
 * Runs [SyncEngine] when WorkManager decides the device is online. Returning [Result.retry]
 * hands the waiting to WorkManager's exponential backoff, which survives app restarts and
 * reboots. Visits are never dropped, so there is no attempt limit: the worker keeps retrying
 * (WorkManager caps the backoff at 5 hours).
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncEngine: SyncEngine,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        val result = syncEngine.syncPending()
        Log.d(TAG, "Sync run #$runAttemptCount: $result")
        if (result.hasFailures) Result.retry() else Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Sync run failed", e)
        Result.retry()
    }

    private companion object {
        const val TAG = "SyncWorker"
    }
}
