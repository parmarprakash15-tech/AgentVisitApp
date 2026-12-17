package com.prakash.agentvisitapp.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.prakash.agentvisitapp.data.local.AppDatabase
import com.prakash.agentvisitapp.data.local.VisitDao
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.testing.ScriptedVisitApi
import com.prakash.agentvisitapp.testing.visitEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SyncEngineTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: VisitDao
    private lateinit var api: ScriptedVisitApi
    private lateinit var engine: SyncEngine

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = db.visitDao()
        api = ScriptedVisitApi()
        engine = SyncEngine(dao, api)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun status(id: String) = dao.getById(id)!!.syncStatus

    @Test
    fun successfulUpload_marksVisitSynced() = runTest {
        dao.insert(visitEntity("a"))

        val result = engine.syncPending()

        assertEquals(SyncResult(attempted = 1, succeeded = 1, failed = 0), result)
        assertEquals(SyncStatus.SYNCED, status("a"))
        assertEquals(listOf("a"), api.uploaded)
    }

    @Test
    fun failedUpload_marksVisitFailed_andAsksForRetry() = runTest {
        dao.insert(visitEntity("a"))
        api.failingIds += "a"

        val result = engine.syncPending()

        assertTrue(result.hasFailures)
        val visit = dao.getById("a")!!
        assertEquals(SyncStatus.FAILED, visit.syncStatus)
        assertEquals(1, visit.attemptCount)
        assertEquals("HTTP 503 for a", visit.lastError)
    }

    @Test
    fun oneFailure_doesNotBlockTheRestOfTheBatch() = runTest {
        dao.insert(visitEntity("a", createdAt = 1))
        dao.insert(visitEntity("b", createdAt = 2))
        dao.insert(visitEntity("c", createdAt = 3))
        api.failingIds += "b"

        val result = engine.syncPending()

        assertEquals(SyncResult(attempted = 3, succeeded = 2, failed = 1), result)
        assertEquals(SyncStatus.SYNCED, status("a"))
        assertEquals(SyncStatus.FAILED, status("b"))
        assertEquals(SyncStatus.SYNCED, status("c"))
        // Oldest first, so the server sees visits in the order they were logged.
        assertEquals(listOf("a", "c"), api.uploaded)
    }

    @Test
    fun failedVisit_isRetriedOnNextRun_untilItSucceeds() = runTest {
        dao.insert(visitEntity("a"))
        api.failingIds += "a"
        engine.syncPending()
        engine.syncPending()
        assertEquals(2, dao.getById("a")!!.attemptCount)

        api.failingIds.clear()
        val result = engine.syncPending()

        assertFalse(result.hasFailures)
        val visit = dao.getById("a")!!
        assertEquals(SyncStatus.SYNCED, visit.syncStatus)
        assertEquals(null, visit.lastError)
    }

    @Test
    fun syncedVisits_areNotUploadedAgain() = runTest {
        dao.insert(visitEntity("a", syncStatus = SyncStatus.SYNCED))

        val result = engine.syncPending()

        assertEquals(0, result.attempted)
        assertTrue(api.uploaded.isEmpty())
    }

    @Test
    fun visitStuckInSyncing_afterProcessDeath_isRecovered() = runTest {
        // The app was killed after marking the visit SYNCING but before the server answered.
        dao.insert(visitEntity("a", syncStatus = SyncStatus.SYNCING))

        engine.syncPending()

        assertEquals(SyncStatus.SYNCED, status("a"))
    }

    @Test
    fun cancelledMidUpload_putsVisitBackToPending_withoutCountingAFailure() = runTest {
        dao.insert(visitEntity("a"))
        val uploadStarted = CompletableDeferred<Unit>()
        api.onUpload = {
            uploadStarted.complete(Unit)
            awaitCancellation() // network hangs until WorkManager stops the worker
        }

        val job = launch { engine.syncPending() }
        uploadStarted.await()
        assertEquals(SyncStatus.SYNCING, status("a"))
        job.cancelAndJoin()

        val visit = dao.getById("a")!!
        assertEquals(SyncStatus.PENDING, visit.syncStatus)
        assertEquals(0, visit.attemptCount)
    }
}
