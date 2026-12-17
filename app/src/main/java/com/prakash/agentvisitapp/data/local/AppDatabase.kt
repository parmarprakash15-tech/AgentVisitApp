package com.prakash.agentvisitapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [VisitEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun visitDao(): VisitDao

    companion object {
        const val NAME = "agent_visits.db"
    }
}
