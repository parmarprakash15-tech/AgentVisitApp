package com.prakash.agentvisitapp.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.prakash.agentvisitapp.data.local.AppDatabase
import com.prakash.agentvisitapp.data.local.VisitDao
import com.prakash.agentvisitapp.data.local.VisitEntity
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.testing.ScriptedVisitApi
import com.prakash.agentvisitapp.testing.visitEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Checks the worker turns sync outcomes into the right WorkManager results. */
@RunWith(AndroidJUnit4::class)
class SyncWorkerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: AppDatabase
    private lateinit var api: ScriptedVisitApi

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        api = ScriptedVisitApi()
    }

    @After
    fun tearDown() = db.close()

    private fun buildWorker(dao: VisitDao = db.visitDao()): SyncWorker {
        val engine = SyncEngine(dao, api)
        // Stands in for HiltWorkerFactory so the test controls the engine's dependencies.
        val factory = object : WorkerFactory() {
            override fun createWorker(
                appContext: Context,
                workerClassName: String,
                workerParameters: WorkerParameters,
            ): ListenableWorker = SyncWorker(appContext, workerParameters, engine)
        }
        return TestListenableWorkerBuilder<SyncWorker>(context)
            .setWorkerFactory(factory)
            .build()
    }

    @Test
    fun allUploadsSucceed_returnsSuccess() = runTest {
        db.visitDao().insert(visitEntity("a"))

        val result = buildWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(SyncStatus.SYNCED, db.visitDao().getById("a")!!.syncStatus)
    }

    @Test
    fun anyUploadFails_returnsRetry() = runTest {
        db.visitDao().insert(visitEntity("a"))
        db.visitDao().insert(visitEntity("b"))
        api.failingIds += "b"

        val result = buildWorker().doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
    }

    @Test
    fun nothingToSync_returnsSuccess() = runTest {
        assertEquals(ListenableWorker.Result.success(), buildWorker().doWork())
    }

    @Test
    fun unexpectedError_returnsRetry_insteadOfFailing() = runTest {
        // e.g. a disk error while reading the queue must not permanently fail the sync chain
        val brokenDao = object : VisitDao by db.visitDao() {
            override suspend fun getUnsynced(): List<VisitEntity> =
                throw IllegalStateException("disk I/O error")
        }

        assertEquals(ListenableWorker.Result.retry(), buildWorker(brokenDao).doWork())
    }
}
