package com.prakash.agentvisitapp.ui.log

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prakash.agentvisitapp.data.VisitRepository
import com.prakash.agentvisitapp.model.VisitOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LogVisitUiState(
    val shopName: String = "",
    val outcome: VisitOutcome? = null,
    val note: String = "",
    /** Errors only appear after the agent first tries to save, not while they are still typing. */
    val showErrors: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val shopNameError: Boolean get() = showErrors && shopName.isBlank()
    val outcomeError: Boolean get() = showErrors && outcome == null
    val isValid: Boolean get() = shopName.isNotBlank() && outcome != null
}

@HiltViewModel
class LogVisitViewModel @Inject constructor(
    private val repository: VisitRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // Restore what the agent typed if Android kills the app in the background mid-form.
    private val _uiState = MutableStateFlow(
        LogVisitUiState(
            shopName = savedStateHandle[KEY_SHOP] ?: "",
            outcome = savedStateHandle.get<String>(KEY_OUTCOME)?.let(VisitOutcome::valueOf),
            note = savedStateHandle[KEY_NOTE] ?: "",
        )
    )
    val uiState: StateFlow<LogVisitUiState> = _uiState.asStateFlow()

    fun onShopNameChange(value: String) {
        val trimmed = value.take(SHOP_NAME_MAX)
        savedStateHandle[KEY_SHOP] = trimmed
        _uiState.update { it.copy(shopName = trimmed) }
    }

    fun onOutcomeSelect(outcome: VisitOutcome) {
        savedStateHandle[KEY_OUTCOME] = outcome.name
        _uiState.update { it.copy(outcome = outcome) }
    }

    fun onNoteChange(value: String) {
        val trimmed = value.take(NOTE_MAX)
        savedStateHandle[KEY_NOTE] = trimmed
        _uiState.update { it.copy(note = trimmed) }
    }

    fun save() {
        val current = _uiState.value
        if (current.isSaving || current.saved) return
        if (!current.isValid) {
            _uiState.update { it.copy(showErrors = true) }
            return
        }
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            // Local write only: this succeeds with or without network.
            repository.logVisit(
                shopName = current.shopName,
                outcome = requireNotNull(current.outcome),
                note = current.note,
            )
            _uiState.update { it.copy(isSaving = false, saved = true) }
        }
    }

    companion object {
        const val SHOP_NAME_MAX = 80
        const val NOTE_MAX = 500
        private const val KEY_SHOP = "shop"
        private const val KEY_OUTCOME = "outcome"
        private const val KEY_NOTE = "note"
    }
}
