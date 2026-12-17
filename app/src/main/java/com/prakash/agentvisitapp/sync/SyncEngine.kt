package com.prakash.agentvisitapp.sync

import com.prakash.agentvisitapp.data.local.VisitDao
import com.prakash.agentvisitapp.data.remote.VisitApi
import com.prakash.agentvisitapp.data.remote.toDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class SyncResult(val attempted: Int, val succeeded: Int, val failed: Int) {
    val hasFailures: Boolean get() = failed > 0
}

/**
 * Pushes every unsynced visit to the server. Plain Kotlin with no WorkManager dependency, so the
 * retry rules can be unit tested directly.
 *
 * Guarantees:
 *  - A visit is only marked SYNCED after the server accepted it.
 *  - A failed upload marks the visit FAILED (attempt counted); it is retried on the next run.
 *  - One failure does not stop the rest of the batch.
 *  - If the run is cancelled mid-upload (WorkManager stops the worker, network lost), the visit
 *    goes back to PENDING. If the process is killed instead, the next run recovers it.
 *  - Runs never overlap, even if triggered from two places at once.
 */
@Singleton
class SyncEngine @Inject constructor(
    private val visitDao: VisitDao,
    private val visitApi: VisitApi,
) {
    private val mutex = Mutex()

    suspend fun syncPending(): SyncResult = mutex.withLock {
        visitDao.resetInterruptedSyncs()

        val unsynced = visitDao.getUnsynced()
        var succeeded = 0
        var failed = 0

        for (visit in unsynced) {
            visitDao.markSyncing(visit.id)
            try {
                visitApi.uploadVisit(visit.toDto())
                visitDao.markSynced(visit.id)
                succeeded++
            } catch (e: CancellationException) {
                withContext(NonCancellable) { visitDao.markPending(visit.id) }
                throw e
            } catch (e: Exception) {
                visitDao.markFailed(visit.id, e.message ?: e::class.java.simpleName)
                failed++
            }
        }
        SyncResult(attempted = unsynced.size, succeeded = succeeded, failed = failed)
    }
}
