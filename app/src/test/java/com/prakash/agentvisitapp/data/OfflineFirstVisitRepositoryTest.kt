package com.prakash.agentvisitapp.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.prakash.agentvisitapp.data.local.AppDatabase
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.testing.FakeSyncScheduler
import com.prakash.agentvisitapp.testing.FakeTimeProvider
import com.prakash.agentvisitapp.testing.HOUR
import com.prakash.agentvisitapp.testing.TEST_NOW
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineFirstVisitRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var time: FakeTimeProvider
    private lateinit var syncScheduler: FakeSyncScheduler
    private lateinit var repository: OfflineFirstVisitRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        time = FakeTimeProvider(TEST_NOW)
        syncScheduler = FakeSyncScheduler()
        repository = OfflineFirstVisitRepository(db.visitDao(), time, syncScheduler)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun logVisit_savesTrimmedPendingVisit() = runTest {
        val id = repository.logVisit("  Sharma Stores ", VisitOutcome.FOLLOW_UP, " call back ")

        val visit = repository.observeTodayVisits().first().single()
        assertEquals(id, visit.id)
        assertEquals("Sharma Stores", visit.shopName)
        assertEquals("call back", visit.note)
        assertEquals(VisitOutcome.FOLLOW_UP, visit.outcome)
        assertEquals(SyncStatus.PENDING, visit.syncStatus)
        assertEquals(TEST_NOW, visit.createdAt)
    }

    @Test
    fun logVisit_requestsBackgroundSync() = runTest {
        repository.logVisit("A", VisitOutcome.NO_ORDER, "")
        assertEquals(1, syncScheduler.requestCount)
    }

    @Test
    fun logVisit_generatesUniqueIds() = runTest {
        val first = repository.logVisit("A", VisitOutcome.NO_ORDER, "")
        val second = repository.logVisit("A", VisitOutcome.NO_ORDER, "")
        assertNotEquals(first, second)
    }

    @Test
    fun observeTodayVisits_excludesEarlierDays() = runTest {
        time.now = TEST_NOW - 24 * HOUR
        repository.logVisit("Yesterday", VisitOutcome.NO_ORDER, "")
        time.now = TEST_NOW
        repository.logVisit("Today", VisitOutcome.ORDER_PLACED, "")

        val names = repository.observeTodayVisits().first().map { it.shopName }

        assertEquals(listOf("Today"), names)
    }
}
