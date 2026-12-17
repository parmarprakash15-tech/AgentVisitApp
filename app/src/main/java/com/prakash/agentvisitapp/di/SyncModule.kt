package com.prakash.agentvisitapp.di

import android.content.Context
import androidx.work.WorkManager
import com.prakash.agentvisitapp.data.remote.FakeVisitApi
import com.prakash.agentvisitapp.data.remote.ServerSimulator
import com.prakash.agentvisitapp.data.remote.VisitApi
import com.prakash.agentvisitapp.sync.SyncScheduler
import com.prakash.agentvisitapp.sync.WorkManagerSyncScheduler
import com.prakash.agentvisitapp.util.ConnectivityNetworkMonitor
import com.prakash.agentvisitapp.util.NetworkMonitor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkModule {

    /** Swap this binding for a Retrofit implementation to talk to a real backend. */
    @Binds
    abstract fun bindVisitApi(impl: FakeVisitApi): VisitApi

    @Binds
    abstract fun bindServerSimulator(impl: FakeVisitApi): ServerSimulator

    @Binds
    abstract fun bindNetworkMonitor(impl: ConnectivityNetworkMonitor): NetworkMonitor
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {

    @Binds
    abstract fun bindSyncScheduler(impl: WorkManagerSyncScheduler): SyncScheduler

    companion object {
        @Provides
        fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
            WorkManager.getInstance(context)
    }
}
