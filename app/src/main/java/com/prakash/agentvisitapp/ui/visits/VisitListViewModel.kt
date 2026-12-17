package com.prakash.agentvisitapp.ui.visits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prakash.agentvisitapp.data.VisitRepository
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.Visit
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
) : ViewModel() {

    val uiState: StateFlow<VisitListUiState> = repository.observeTodayVisits()
        .map<List<Visit>, VisitListUiState> { VisitListUiState.Loaded(it) }
        .stateIn(
            scope = viewModelScope,
            // Keep the query alive briefly across configuration changes.
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = VisitListUiState.Loading,
        )
}
