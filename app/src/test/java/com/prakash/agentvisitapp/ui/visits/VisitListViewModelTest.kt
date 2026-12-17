package com.prakash.agentvisitapp.ui.visits

import com.prakash.agentvisitapp.data.remote.ServerMode
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.testing.FakeNetworkMonitor
import com.prakash.agentvisitapp.testing.FakeServerSimulator
import com.prakash.agentvisitapp.testing.FakeSyncScheduler
import com.prakash.agentvisitapp.testing.FakeVisitRepository
import com.prakash.agentvisitapp.testing.MainDispatcherRule
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VisitListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeVisitRepository()
    private val networkMonitor = FakeNetworkMonitor(online = true)
    private val syncScheduler = FakeSyncScheduler()
    private val serverSimulator = FakeServerSimulator()

    private fun viewModel() =
        VisitListViewModel(repository, networkMonitor, syncScheduler, serverSimulator)

    @Test
    fun emitsVisitsAndSyncedCount() = runTest {
        val vm = viewModel()
        // stateIn(WhileSubscribed) only runs while someone is collecting.
        backgroundScope.launch(mainDispatcherRule.dispatcher) { vm.uiState.collect {} }

        repository.logVisit("A", VisitOutcome.NO_ORDER, "")
        repository.logVisit("B", VisitOutcome.ORDER_PLACED, "")
        repository.overview.update { overview ->
            overview.copy(
                today = overview.today.map {
                    if (it.shopName == "A") it.copy(syncStatus = SyncStatus.SYNCED) else it
                }
            )
        }

        val overview = (vm.uiState.value as VisitListUiState.Loaded).overview
        assertEquals(listOf("B", "A"), overview.today.map { it.shopName })
        assertEquals(1, overview.syncedTodayCount)
    }

    @Test
    fun reflectsConnectivityChanges() = runTest {
        val vm = viewModel()
        backgroundScope.launch(mainDispatcherRule.dispatcher) { vm.isOnline.collect {} }
        assertTrue(vm.isOnline.value)

        networkMonitor.isOnline.value = false

        assertFalse(vm.isOnline.value)
    }

    @Test
    fun syncNow_requestsSync() {
        viewModel().syncNow()
        assertEquals(1, syncScheduler.requestCount)
    }

    @Test
    fun changingServerMode_appliesItAndRestartsSync() {
        val vm = viewModel()

        vm.setServerMode(ServerMode.DOWN)

        assertEquals(ServerMode.DOWN, vm.serverMode.value)
        assertEquals(1, syncScheduler.requestCount)
    }
}
