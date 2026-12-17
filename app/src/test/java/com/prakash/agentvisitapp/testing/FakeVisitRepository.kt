package com.prakash.agentvisitapp.testing

import com.prakash.agentvisitapp.data.VisitRepository
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.Visit
import com.prakash.agentvisitapp.model.VisitOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory repository for ViewModel tests. */
class FakeVisitRepository : VisitRepository {
    val visits = MutableStateFlow<List<Visit>>(emptyList())

    override fun observeTodayVisits(): Flow<List<Visit>> = visits

    override suspend fun logVisit(
        shopName: String,
        outcome: VisitOutcome,
        note: String,
        photoPath: String?,
    ): String {
        val id = "visit-${visits.value.size + 1}"
        visits.update {
            listOf(
                Visit(id, shopName, outcome, note, photoPath, TEST_NOW, SyncStatus.PENDING, 0, null)
            ) + it
        }
        return id
    }
}
