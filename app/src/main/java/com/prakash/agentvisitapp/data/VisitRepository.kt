package com.prakash.agentvisitapp.data

import com.prakash.agentvisitapp.data.local.VisitDao
import com.prakash.agentvisitapp.data.local.VisitEntity
import com.prakash.agentvisitapp.data.local.toModel
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.Visit
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.sync.SyncScheduler
import com.prakash.agentvisitapp.util.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single entry point for visit data. The local database is the source of truth:
 * writes always succeed offline, and syncing happens separately in the background.
 */
interface VisitRepository {
    fun observeTodayVisits(): Flow<List<Visit>>

    /**
     * Saves a visit locally as [SyncStatus.PENDING], schedules a background sync and returns its
     * id. Never touches the network itself, so it works offline.
     */
    suspend fun logVisit(
        shopName: String,
        outcome: VisitOutcome,
        note: String,
        photoPath: String? = null,
    ): String
}

@Singleton
class OfflineFirstVisitRepository @Inject constructor(
    private val visitDao: VisitDao,
    private val timeProvider: TimeProvider,
    private val syncScheduler: SyncScheduler,
) : VisitRepository {

    override fun observeTodayVisits(): Flow<List<Visit>> =
        visitDao.observeVisitsSince(timeProvider.startOfToday())
            .map { rows -> rows.map(VisitEntity::toModel) }

    override suspend fun logVisit(
        shopName: String,
        outcome: VisitOutcome,
        note: String,
        photoPath: String?,
    ): String {
        val id = UUID.randomUUID().toString()
        visitDao.insert(
            VisitEntity(
                id = id,
                shopName = shopName.trim(),
                outcome = outcome,
                note = note.trim(),
                photoPath = photoPath,
                createdAt = timeProvider.nowMillis(),
                syncStatus = SyncStatus.PENDING,
            )
        )
        // The visit is safe on disk; upload it whenever the network allows.
        syncScheduler.requestSync()
        return id
    }
}
