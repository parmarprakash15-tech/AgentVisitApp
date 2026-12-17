package com.prakash.agentvisitapp.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.Visit
import com.prakash.agentvisitapp.model.VisitOutcome

/**
 * Room row for a visit. The [id] is generated on the device (UUID) so it doubles as an
 * idempotency key: re-sending the same visit after a lost response cannot create a duplicate.
 */
@Entity(
    tableName = "visits",
    indices = [Index("createdAt"), Index("syncStatus")],
)
data class VisitEntity(
    @PrimaryKey val id: String,
    val shopName: String,
    val outcome: VisitOutcome,
    val note: String,
    val photoPath: String?,
    val createdAt: Long,
    val syncStatus: SyncStatus,
    val attemptCount: Int = 0,
    val lastError: String? = null,
)

fun VisitEntity.toModel() = Visit(
    id = id,
    shopName = shopName,
    outcome = outcome,
    note = note,
    photoPath = photoPath,
    createdAt = createdAt,
    syncStatus = syncStatus,
    attemptCount = attemptCount,
    lastError = lastError,
)
