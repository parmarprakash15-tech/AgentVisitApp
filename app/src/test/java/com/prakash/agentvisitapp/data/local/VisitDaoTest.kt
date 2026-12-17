package com.prakash.agentvisitapp.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.testing.HOUR
import com.prakash.agentvisitapp.testing.TEST_NOW
import com.prakash.agentvisitapp.testing.visitEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VisitDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: VisitDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = db.visitDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun observeVisitsSinceOrUnsynced_returnsTodayAndOlderUnsynced_newestFirst() = runTest {
        val midnight = TEST_NOW - 10 * HOUR
        dao.insert(visitEntity("old-synced", createdAt = midnight - 2, syncStatus = SyncStatus.SYNCED))
        dao.insert(visitEntity("old-failed", createdAt = midnight - 1, syncStatus = SyncStatus.FAILED))
        dao.insert(visitEntity("morning", createdAt = midnight + HOUR, syncStatus = SyncStatus.SYNCED))
        dao.insert(visitEntity("noon", createdAt = midnight + 12 * HOUR))

        val ids = dao.observeVisitsSinceOrUnsynced(midnight).first().map { it.id }

        assertEquals(listOf("noon", "morning", "old-failed"), ids)
    }

    @Test
    fun getUnsynced_returnsPendingAndFailed_oldestFirst() = runTest {
        dao.insert(visitEntity("synced", createdAt = 1, syncStatus = SyncStatus.SYNCED))
        dao.insert(visitEntity("failed", createdAt = 3, syncStatus = SyncStatus.FAILED))
        dao.insert(visitEntity("pending", createdAt = 2, syncStatus = SyncStatus.PENDING))
        dao.insert(visitEntity("syncing", createdAt = 4, syncStatus = SyncStatus.SYNCING))

        val ids = dao.getUnsynced().map { it.id }

        assertEquals(listOf("pending", "failed"), ids)
    }

    @Test
    fun markFailed_incrementsAttempts_andMarkSyncedClearsError() = runTest {
        dao.insert(visitEntity("a"))

        dao.markFailed("a", "timeout")
        dao.markFailed("a", "503")
        dao.getById("a")!!.let {
            assertEquals(SyncStatus.FAILED, it.syncStatus)
            assertEquals(2, it.attemptCount)
            assertEquals("503", it.lastError)
        }

        dao.markSynced("a")
        dao.getById("a")!!.let {
            assertEquals(SyncStatus.SYNCED, it.syncStatus)
            assertNull(it.lastError)
        }
    }

    @Test
    fun resetInterruptedSyncs_movesSyncingBackToPending() = runTest {
        dao.insert(visitEntity("a", syncStatus = SyncStatus.SYNCING))
        dao.insert(visitEntity("b", syncStatus = SyncStatus.SYNCED))

        val recovered = dao.resetInterruptedSyncs()

        assertEquals(1, recovered)
        assertEquals(SyncStatus.PENDING, dao.getById("a")!!.syncStatus)
        assertEquals(SyncStatus.SYNCED, dao.getById("b")!!.syncStatus)
    }
}

/** Uses an on-disk database to prove visits survive closing and reopening it (an app restart). */
@RunWith(AndroidJUnit4::class)
class VisitPersistenceTest {

    @Test
    fun visitsSurviveDatabaseReopen() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "persistence-test.db"
        context.deleteDatabase(name)

        fun open() = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .allowMainThreadQueries()
            .build()

        open().apply {
            visitDao().insert(visitEntity("kept"))
            close()
        }

        val reopened = open()
        try {
            assertEquals("kept", reopened.visitDao().getById("kept")?.id)
        } finally {
            reopened.close()
            context.deleteDatabase(name)
        }
    }
}
