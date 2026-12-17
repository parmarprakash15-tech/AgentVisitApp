package com.prakash.agentvisitapp

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.prakash.agentvisitapp.sync.SyncScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point.
 *
 * Implements [Configuration.Provider] so WorkManager builds workers through Hilt
 * (needed for `@HiltWorker` constructor injection). The default WorkManager
 * initializer is removed in the manifest so this configuration is used instead.
 */
@HiltAndroidApp
class AgentVisitApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var syncScheduler: SyncScheduler

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Safety net: push anything left unsynced by a previous session.
        syncScheduler.requestSync()
    }
}
