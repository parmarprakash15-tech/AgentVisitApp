package com.prakash.agentvisitapp.model

/** A shop visit logged by a field agent. UI and domain code use this, never the Room entity. */
data class Visit(
    val id: String,
    val shopName: String,
    val outcome: VisitOutcome,
    val note: String,
    val photoPath: String?,
    val createdAt: Long,
    val syncStatus: SyncStatus,
    val attemptCount: Int,
    val lastError: String?,
)

enum class VisitOutcome {
    ORDER_PLACED,
    NO_ORDER,
    FOLLOW_UP,
    SHOP_CLOSED,
}

/**
 * Lifecycle of a visit relative to the server.
 *
 * PENDING -> SYNCING -> SYNCED
 *                    \-> FAILED -> (retried) SYNCING ...
 *
 * A visit is never deleted because a sync failed; FAILED visits are retried.
 */
enum class SyncStatus {
    PENDING,
    SYNCING,
    SYNCED,
    FAILED,
}
