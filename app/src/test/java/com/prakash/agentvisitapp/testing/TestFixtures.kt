package com.prakash.agentvisitapp.testing

import com.prakash.agentvisitapp.data.local.VisitEntity
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.util.TimeProvider
import com.prakash.agentvisitapp.util.startOfDay
import java.util.TimeZone

/** A clock the test controls. Uses UTC so "today" doesn't depend on the machine's zone. */
class FakeTimeProvider(var now: Long) : TimeProvider {
    override fun nowMillis(): Long = now
    override fun startOfToday(): Long = startOfDay(now, TimeZone.getTimeZone("UTC"))
}

const val HOUR = 60 * 60 * 1000L

/** 2026-12-17T10:00:00Z */
const val TEST_NOW = 1_797_501_600_000L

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
