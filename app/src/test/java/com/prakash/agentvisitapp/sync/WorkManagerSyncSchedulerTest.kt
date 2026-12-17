package com.prakash.agentvisitapp.sync

import android.content.Context
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkManagerSyncSchedulerTest {

    private lateinit var workManager: WorkManager
    private lateinit var scheduler: WorkManagerSyncScheduler

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder()
                .setMinimumLoggingLevel(Log.DEBUG)
                .setExecutor(SynchronousExecutor())
                .build(),
        )
        workManager = WorkManager.getInstance(context)
        scheduler = WorkManagerSyncScheduler(workManager)
    }

    private fun syncWork(): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWork(WorkManagerSyncScheduler.UNIQUE_WORK_NAME).get()

    @Test
    fun requestSync_enqueuesWorkThatWaitsForNetwork() {
        scheduler.requestSync()

        val work = syncWork().single()
        // Without a network the work waits instead of running and failing.
        assertEquals(WorkInfo.State.ENQUEUED, work.state)
        assertEquals(NetworkType.CONNECTED, work.constraints.requiredNetworkType)
    }

    @Test
    fun repeatedRequests_keepASingleSyncChain() {
        repeat(3) { scheduler.requestSync() }

        val active = syncWork().filter { !it.state.isFinished }
        assertEquals(1, active.size)
    }
}
