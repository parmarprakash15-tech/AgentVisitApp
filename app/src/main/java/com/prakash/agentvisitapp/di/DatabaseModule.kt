package com.prakash.agentvisitapp.di

import android.content.Context
import androidx.room.Room
import com.prakash.agentvisitapp.data.local.AppDatabase
import com.prakash.agentvisitapp.data.local.VisitDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()

    @Provides
    fun provideVisitDao(database: AppDatabase): VisitDao = database.visitDao()
}
