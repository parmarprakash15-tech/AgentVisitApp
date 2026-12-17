package com.prakash.agentvisitapp.ui.components

import androidx.annotation.StringRes
import com.prakash.agentvisitapp.R
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.VisitOutcome

@get:StringRes
val VisitOutcome.labelRes: Int
    get() = when (this) {
        VisitOutcome.ORDER_PLACED -> R.string.outcome_order_placed
        VisitOutcome.NO_ORDER -> R.string.outcome_no_order
        VisitOutcome.FOLLOW_UP -> R.string.outcome_follow_up
        VisitOutcome.SHOP_CLOSED -> R.string.outcome_shop_closed
    }

@get:StringRes
val SyncStatus.labelRes: Int
    get() = when (this) {
        SyncStatus.PENDING -> R.string.sync_pending
        SyncStatus.SYNCING -> R.string.sync_syncing
        SyncStatus.SYNCED -> R.string.sync_synced
        SyncStatus.FAILED -> R.string.sync_failed
    }
