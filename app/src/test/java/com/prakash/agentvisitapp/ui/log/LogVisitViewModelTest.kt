package com.prakash.agentvisitapp.ui.log

import androidx.lifecycle.SavedStateHandle
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.testing.FakeVisitRepository
import com.prakash.agentvisitapp.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LogVisitViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeVisitRepository()

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) =
        LogVisitViewModel(repository, handle)

    @Test
    fun errorsHiddenUntilFirstSaveAttempt() {
        val vm = viewModel()
        assertFalse(vm.uiState.value.shopNameError)

        vm.save()

        assertTrue(vm.uiState.value.shopNameError)
        assertTrue(vm.uiState.value.outcomeError)
        assertFalse(vm.uiState.value.saved)
        assertTrue(repository.overview.value.today.isEmpty())
    }

    @Test
    fun blankShopName_isRejected() {
        val vm = viewModel()
        vm.onShopNameChange("   ")
        vm.onOutcomeSelect(VisitOutcome.NO_ORDER)

        vm.save()

        assertTrue(vm.uiState.value.shopNameError)
        assertTrue(repository.overview.value.today.isEmpty())
    }

    @Test
    fun validForm_savesOnceAndMarksSaved() {
        val vm = viewModel()
        vm.onShopNameChange("Sharma Stores")
        vm.onOutcomeSelect(VisitOutcome.ORDER_PLACED)
        vm.onNoteChange("12 cartons")

        vm.save()
        vm.save() // a double tap must not log the visit twice

        assertTrue(vm.uiState.value.saved)
        val saved = repository.overview.value.today.single()
        assertEquals("Sharma Stores", saved.shopName)
        assertEquals(VisitOutcome.ORDER_PLACED, saved.outcome)
        assertEquals("12 cartons", saved.note)
    }

    @Test
    fun inputIsCappedAtMaxLength() {
        val vm = viewModel()
        vm.onNoteChange("x".repeat(LogVisitViewModel.NOTE_MAX + 50))
        vm.onShopNameChange("y".repeat(LogVisitViewModel.SHOP_NAME_MAX + 5))

        assertEquals(LogVisitViewModel.NOTE_MAX, vm.uiState.value.note.length)
        assertEquals(LogVisitViewModel.SHOP_NAME_MAX, vm.uiState.value.shopName.length)
    }

    @Test
    fun formIsRestoredFromSavedState() {
        val handle = SavedStateHandle()
        viewModel(handle).apply {
            onShopNameChange("Gupta Kirana")
            onOutcomeSelect(VisitOutcome.FOLLOW_UP)
            onNoteChange("back at 4")
        }

        // Simulates Android recreating the ViewModel after killing the process.
        val restored = viewModel(handle).uiState.value

        assertEquals("Gupta Kirana", restored.shopName)
        assertEquals(VisitOutcome.FOLLOW_UP, restored.outcome)
        assertEquals("back at 4", restored.note)
    }
}
