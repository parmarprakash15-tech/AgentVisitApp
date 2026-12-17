package com.prakash.agentvisitapp.testing

import com.prakash.agentvisitapp.data.VisitRepository
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.Visit
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.model.VisitsOverview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory repository for ViewModel tests. Visits logged here count as "today". */
class FakeVisitRepository : VisitRepository {
    val overview = MutableStateFlow(VisitsOverview(emptyList(), emptyList()))

    override fun observeVisits(): Flow<VisitsOverview> = overview

    override suspend fun logVisit(
        shopName: String,
        outcome: VisitOutcome,
        note: String,
        photoPath: String?,
    ): String {
        val id = "visit-${overview.value.today.size + 1}"
        val visit = Visit(id, shopName, outcome, note, photoPath, TEST_NOW, SyncStatus.PENDING, 0, null)
        overview.update { it.copy(today = listOf(visit) + it.today) }
        return id
    }
}
