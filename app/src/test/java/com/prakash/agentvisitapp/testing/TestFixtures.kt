package com.prakash.agentvisitapp.testing

import com.prakash.agentvisitapp.data.local.VisitEntity
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.Visit
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.util.TimeProvider
import com.prakash.agentvisitapp.util.startOfDay
import java.util.TimeZone

/**
 * A clock the test controls. Uses UTC so "today" doesn't depend on the machine's zone.
 * Pass [clock] to tie it to a coroutine test scheduler's virtual time.
 */
class FakeTimeProvider(private val clock: () -> Long) : TimeProvider {
    constructor(now: Long) : this({ 0L }) {
        fixedNow = now
    }

    /** Set to pin the time; when null, [clock] is used. */
    var now: Long
        get() = fixedNow ?: clock()
        set(value) {
            fixedNow = value
        }
    private var fixedNow: Long? = null

    override fun nowMillis(): Long = now
    override fun startOfToday(): Long = startOfDay(now, UTC)
    override fun startOfTomorrow(): Long = startOfDay(now, UTC, plusDays = 1)

    private companion object {
        val UTC: TimeZone = TimeZone.getTimeZone("UTC")
    }
}

const val HOUR = 60 * 60 * 1000L

/** 2026-12-17T10:00:00Z */
const val TEST_NOW = 1_797_501_600_000L

fun visit(
    shopName: String,
    syncStatus: SyncStatus = SyncStatus.PENDING,
    outcome: VisitOutcome = VisitOutcome.ORDER_PLACED,
    note: String = "",
    createdAt: Long = TEST_NOW,
    attemptCount: Int = 0,
    lastError: String? = null,
) = Visit(
    id = "id-$shopName",
    shopName = shopName,
    outcome = outcome,
    note = note,
    photoPath = null,
    createdAt = createdAt,
    syncStatus = syncStatus,
    attemptCount = attemptCount,
    lastError = lastError,
)

fun visitEntity(
    id: String,
    createdAt: Long = TEST_NOW,
    syncStatus: SyncStatus = SyncStatus.PENDING,
    shopName: String = "Shop $id",
) = VisitEntity(
    id = id,
    shopName = shopName,
    outcome = VisitOutcome.ORDER_PLACED,
    note = "",
    photoPath = null,
    createdAt = createdAt,
    syncStatus = syncStatus,
)
