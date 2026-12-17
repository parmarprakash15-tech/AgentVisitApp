package com.prakash.agentvisitapp.ui.log

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.prakash.agentvisitapp.R
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.testing.FakeVisitRepository
import com.prakash.agentvisitapp.ui.theme.AgentVisitAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Drives the real form (screen + ViewModel) against a fake repository, the way an agent would.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measurement, as on a device
class LogVisitScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun str(@StringRes id: Int, vararg args: Any) = context.getString(id, *args)

    private val repository = FakeVisitRepository()
    private var doneCalls = 0

    @Before
    fun setUp() {
        val viewModel = LogVisitViewModel(repository, SavedStateHandle())
        compose.setContent {
            AgentVisitAppTheme(dynamicColor = false) {
                LogVisitRoute(onDone = { doneCalls++ }, viewModel = viewModel)
            }
        }
    }

    private fun typeShopName(text: String) =
        compose.onNodeWithText(str(R.string.log_shop_name)).performTextInput(text)

    private fun typeNote(text: String) =
        compose.onNodeWithText(str(R.string.log_note)).performTextInput(text)

    private fun outcomeChip(outcome: VisitOutcome) = compose.onNodeWithText(
        str(
            when (outcome) {
                VisitOutcome.ORDER_PLACED -> R.string.outcome_order_placed
                VisitOutcome.NO_ORDER -> R.string.outcome_no_order
                VisitOutcome.FOLLOW_UP -> R.string.outcome_follow_up
                VisitOutcome.SHOP_CLOSED -> R.string.outcome_shop_closed
            }
        )
    )

    private fun save() = compose.onNodeWithText(str(R.string.log_save)).performClick()

    @Test
    fun noErrorsShown_beforeFirstSave() {
        compose.onAllNodesWithText(str(R.string.log_error_shop_required)).assertCountEquals(0)
        compose.onAllNodesWithText(str(R.string.log_error_outcome_required)).assertCountEquals(0)
    }

    @Test
    fun savingEmptyForm_showsBothErrors_andSavesNothing() {
        save()

        compose.onNodeWithText(str(R.string.log_error_shop_required)).assertIsDisplayed()
        compose.onNodeWithText(str(R.string.log_error_outcome_required)).assertIsDisplayed()
        assertTrue(repository.overview.value.today.isEmpty())
        assertEquals(0, doneCalls)
    }

    @Test
    fun errors_clearOnceFieldsAreFilled() {
        save()
        typeShopName("Sharma Stores")
        outcomeChip(VisitOutcome.NO_ORDER).performClick()

        compose.onAllNodesWithText(str(R.string.log_error_shop_required)).assertCountEquals(0)
        compose.onAllNodesWithText(str(R.string.log_error_outcome_required)).assertCountEquals(0)
    }

    @Test
    fun outcomeChips_selectOneAtATime() {
        outcomeChip(VisitOutcome.ORDER_PLACED).performClick()
        outcomeChip(VisitOutcome.ORDER_PLACED).assertIsSelected()

        outcomeChip(VisitOutcome.FOLLOW_UP).performClick()

        outcomeChip(VisitOutcome.FOLLOW_UP).assertIsSelected()
        outcomeChip(VisitOutcome.ORDER_PLACED).assertIsNotSelected()
    }

    @Test
    fun noteCounter_tracksLength() {
        compose.onNodeWithText(str(R.string.log_char_count, 0, LogVisitViewModel.NOTE_MAX)).assertIsDisplayed()

        typeNote("12 cartons")

        compose.onNodeWithText(str(R.string.log_char_count, 10, LogVisitViewModel.NOTE_MAX)).assertIsDisplayed()
    }

    @Test
    fun validForm_savesVisit_andCloses() {
        typeShopName("Sharma Stores")
        outcomeChip(VisitOutcome.ORDER_PLACED).performClick()
        typeNote("12 cartons")

        save()
        compose.waitForIdle()

        val saved = repository.overview.value.today.single()
        assertEquals("Sharma Stores", saved.shopName)
        assertEquals(VisitOutcome.ORDER_PLACED, saved.outcome)
        assertEquals("12 cartons", saved.note)
        assertEquals(1, doneCalls)
    }

    @Test
    fun backArrow_closesWithoutSaving() {
        typeShopName("Half typed")

        compose.onNodeWithContentDescription(str(R.string.action_back)).performClick()

        assertEquals(1, doneCalls)
        assertTrue(repository.overview.value.today.isEmpty())
    }
}
