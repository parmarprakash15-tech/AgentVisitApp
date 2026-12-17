package com.prakash.agentvisitapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitDao {

    /**
     * Visits created at or after [startMillis], plus any older visit that hasn't synced yet,
     * newest first. Emits again on every change. Keeps unsynced visits visible after midnight.
     */
    @Query(
        "SELECT * FROM visits WHERE createdAt >= :startMillis OR syncStatus != 'SYNCED' " +
            "ORDER BY createdAt DESC"
    )
    fun observeVisitsSinceOrUnsynced(startMillis: Long): Flow<List<VisitEntity>>

    @Query("SELECT * FROM visits WHERE id = :id")
    suspend fun getById(id: String): VisitEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(visit: VisitEntity)

    /** Visits that still need to reach the server, oldest first so they sync in logging order. */
    @Query("SELECT * FROM visits WHERE syncStatus IN ('PENDING', 'FAILED') ORDER BY createdAt ASC")
    suspend fun getUnsynced(): List<VisitEntity>

    @Query("UPDATE visits SET syncStatus = 'SYNCING' WHERE id = :id")
    suspend fun markSyncing(id: String)

    /** Puts a visit back in the queue without counting a failed attempt (e.g. sync was cancelled). */
    @Query("UPDATE visits SET syncStatus = 'PENDING' WHERE id = :id AND syncStatus = 'SYNCING'")
    suspend fun markPending(id: String)

    @Query("UPDATE visits SET syncStatus = 'SYNCED', lastError = NULL WHERE id = :id")
    suspend fun markSynced(id: String)

    @Query(
        "UPDATE visits SET syncStatus = 'FAILED', attemptCount = attemptCount + 1, " +
            "lastError = :error WHERE id = :id"
    )
    suspend fun markFailed(id: String, error: String?)

    /**
     * A visit left in SYNCING means the process died mid-upload. Put it back in the queue.
     * Returns the number of rows recovered.
     */
    @Query("UPDATE visits SET syncStatus = 'PENDING' WHERE syncStatus = 'SYNCING'")
    suspend fun resetInterruptedSyncs(): Int
}
