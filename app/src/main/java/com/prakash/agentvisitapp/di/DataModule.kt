package com.prakash.agentvisitapp.di

import com.prakash.agentvisitapp.data.OfflineFirstVisitRepository
import com.prakash.agentvisitapp.data.VisitRepository
import com.prakash.agentvisitapp.util.SystemTimeProvider
import com.prakash.agentvisitapp.util.TimeProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindVisitRepository(impl: OfflineFirstVisitRepository): VisitRepository

    @Binds
    abstract fun bindTimeProvider(impl: SystemTimeProvider): TimeProvider
}
