package com.prakash.agentvisitapp.ui.visits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prakash.agentvisitapp.data.VisitRepository
import com.prakash.agentvisitapp.data.remote.ServerMode
import com.prakash.agentvisitapp.data.remote.ServerSimulator
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.Visit
import com.prakash.agentvisitapp.sync.SyncScheduler
import com.prakash.agentvisitapp.util.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface VisitListUiState {
    data object Loading : VisitListUiState

    data class Loaded(val visits: List<Visit>) : VisitListUiState {
        val syncedCount: Int = visits.count { it.syncStatus == SyncStatus.SYNCED }
    }
}

@HiltViewModel
class VisitListViewModel @Inject constructor(
    repository: VisitRepository,
    networkMonitor: NetworkMonitor,
    private val syncScheduler: SyncScheduler,
    private val serverSimulator: ServerSimulator,
) : ViewModel() {

    val uiState: StateFlow<VisitListUiState> = repository.observeTodayVisits()
        .map<List<Visit>, VisitListUiState> { VisitListUiState.Loaded(it) }
        .stateIn(
            scope = viewModelScope,
            // Keep the query alive briefly across configuration changes.
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = VisitListUiState.Loading,
        )

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = true)

    val serverMode: StateFlow<ServerMode> = serverSimulator.mode

    fun syncNow() = syncScheduler.requestSync()

    fun setServerMode(mode: ServerMode) {
        serverSimulator.setMode(mode)
        // Start a fresh run so the change shows straight away instead of after the backoff.
        syncScheduler.requestSync()
    }
}
