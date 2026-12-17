package com.prakash.agentvisitapp.ui.visits

import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.testing.FakeVisitRepository
import com.prakash.agentvisitapp.testing.MainDispatcherRule
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class VisitListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeVisitRepository()

    @Test
    fun emitsVisitsAndSyncedCount() = runTest {
        val vm = VisitListViewModel(repository)
        // stateIn(WhileSubscribed) only runs while someone is collecting.
        backgroundScope.launch(mainDispatcherRule.dispatcher) { vm.uiState.collect {} }

        repository.logVisit("A", VisitOutcome.NO_ORDER, "")
        repository.logVisit("B", VisitOutcome.ORDER_PLACED, "")
        repository.visits.update { list ->
            list.map { if (it.shopName == "A") it.copy(syncStatus = SyncStatus.SYNCED) else it }
        }

        val state = vm.uiState.value as VisitListUiState.Loaded
        assertEquals(listOf("B", "A"), state.visits.map { it.shopName })
        assertEquals(1, state.syncedCount)
    }
}
