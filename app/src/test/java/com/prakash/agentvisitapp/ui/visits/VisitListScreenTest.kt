package com.prakash.agentvisitapp.ui.visits

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.prakash.agentvisitapp.R
import com.prakash.agentvisitapp.data.remote.ServerMode
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.model.VisitsOverview
import com.prakash.agentvisitapp.testing.HOUR
import com.prakash.agentvisitapp.testing.TEST_NOW
import com.prakash.agentvisitapp.testing.visit
import com.prakash.agentvisitapp.ui.theme.AgentVisitAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp") // a typical phone, so the whole list fits on screen
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measurement, as on a device
class VisitListScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun str(@StringRes id: Int, vararg args: Any) = context.getString(id, *args)
    private fun plural(@PluralsRes id: Int, count: Int, vararg args: Any) =
        context.resources.getQuantityString(id, count, *args)

    private var logVisitClicks = 0
    private var syncNowClicks = 0
    private var selectedMode: ServerMode? = null

    private fun setScreen(
        overview: VisitsOverview?,
        isOnline: Boolean = true,
        serverMode: ServerMode = ServerMode.FLAKY,
    ) {
        compose.setContent {
            AgentVisitAppTheme(dynamicColor = false) {
                VisitListScreen(
                    state = overview?.let { VisitListUiState.Loaded(it) } ?: VisitListUiState.Loading,
                    isOnline = isOnline,
                    serverMode = serverMode,
                    onLogVisit = { logVisitClicks++ },
                    onSyncNow = { syncNowClicks++ },
                    onServerModeChange = { selectedMode = it },
                )
            }
        }
    }

    @Test
    fun noVisits_showsEmptyState() {
        setScreen(VisitsOverview(emptyList(), emptyList()))

        compose.onNodeWithText(str(R.string.visits_empty_title)).assertIsDisplayed()
        compose.onNodeWithText(str(R.string.visits_empty_body)).assertIsDisplayed()
    }

    @Test
    fun loading_showsNeitherEmptyStateNorVisits() {
        setScreen(overview = null)

        compose.onAllNodesWithText(str(R.string.visits_empty_title)).assertCountEquals(0)
    }

    @Test
    fun visits_showDetailsSyncStatusAndSummary() {
        setScreen(
            VisitsOverview(
                today = listOf(
                    visit("Sharma Stores", SyncStatus.PENDING, VisitOutcome.FOLLOW_UP, note = "Call back at 4"),
                    visit("Gupta Kirana", SyncStatus.SYNCED, VisitOutcome.ORDER_PLACED),
                ),
                earlierUnsynced = emptyList(),
            )
        )

        compose.onNodeWithText("Sharma Stores").assertIsDisplayed()
        compose.onNodeWithText(str(R.string.outcome_follow_up)).assertIsDisplayed()
        compose.onNodeWithText("Call back at 4").assertIsDisplayed()
        compose.onNodeWithText(str(R.string.sync_pending)).assertIsDisplayed()
        compose.onNodeWithText("Gupta Kirana").assertIsDisplayed()
        compose.onNodeWithText(str(R.string.sync_synced)).assertIsDisplayed()
        compose.onNodeWithText(str(R.string.visits_sync_summary, 1, 2)).assertIsDisplayed()
        // With only today's visits there is a single section, so no headers.
        compose.onAllNodesWithText(str(R.string.section_today)).assertCountEquals(0)
    }

    @Test
    fun failedVisit_showsAttemptsAndError() {
        setScreen(
            VisitsOverview(
                today = listOf(
                    visit("Sharma Stores", SyncStatus.FAILED, attemptCount = 3, lastError = "HTTP 503"),
                ),
                earlierUnsynced = emptyList(),
            )
        )

        compose.onNodeWithText(str(R.string.sync_failed)).assertIsDisplayed()
        compose.onNodeWithText(plural(R.plurals.sync_failed_detail, 3, 3, "HTTP 503")).assertIsDisplayed()
    }

    @Test
    fun earlierUnsyncedVisits_appearInTheirOwnSection() {
        setScreen(
            VisitsOverview(
                today = listOf(visit("Today Shop", SyncStatus.SYNCED)),
                earlierUnsynced = listOf(
                    visit("Yesterday Shop", SyncStatus.FAILED, createdAt = TEST_NOW - 24 * HOUR),
                ),
            )
        )

        compose.onNodeWithText(str(R.string.section_today)).assertIsDisplayed()
        compose.onNodeWithText(plural(R.plurals.section_earlier_unsynced, 1, 1)).assertIsDisplayed()
        compose.onNodeWithText(str(R.string.section_earlier_unsynced_body)).assertIsDisplayed()
        compose.onNodeWithText("Yesterday Shop").assertIsDisplayed()
        // The summary counts today only.
        compose.onNodeWithText(str(R.string.visits_sync_summary, 1, 1)).assertIsDisplayed()
    }

    @Test
    fun onlyEarlierVisits_saysNothingLoggedToday() {
        setScreen(
            VisitsOverview(
                today = emptyList(),
                earlierUnsynced = listOf(visit("Yesterday Shop", createdAt = TEST_NOW - 24 * HOUR)),
            )
        )

        compose.onNodeWithText(str(R.string.visits_empty_title)).assertIsDisplayed()
        compose.onNodeWithText("Yesterday Shop").assertIsDisplayed()
    }

    @Test
    fun offlineBanner_showsOnlyWhenOffline() {
        setScreen(VisitsOverview(emptyList(), emptyList()), isOnline = false)
        compose.onNodeWithText(str(R.string.offline_banner)).assertIsDisplayed()
    }

    @Test
    fun online_hidesOfflineBanner() {
        setScreen(VisitsOverview(emptyList(), emptyList()), isOnline = true)
        compose.onAllNodesWithText(str(R.string.offline_banner)).assertCountEquals(0)
    }

    @Test
    fun logVisitAndSyncNow_areLabelledForScreenReaders_andCallTheirCallbacks() {
        setScreen(VisitsOverview(emptyList(), emptyList()))

        compose.onNodeWithContentDescription(str(R.string.action_log_visit)).performClick()
        compose.onNodeWithContentDescription(str(R.string.action_sync_now)).performClick()

        assertEquals(1, logVisitClicks)
        assertEquals(1, syncNowClicks)
    }

    @Test
    fun serverMenu_selectsAMode() {
        setScreen(VisitsOverview(emptyList(), emptyList()))

        compose.onNodeWithContentDescription(str(R.string.server_menu)).performClick()
        compose.onNodeWithText(str(R.string.server_down)).performClick()

        assertEquals(ServerMode.DOWN, selectedMode)
        // The menu closes after a choice.
        compose.onAllNodesWithText(str(R.string.server_down)).assertCountEquals(0)
    }

    @Test
    fun newVisitAddedAtTop_scrollsIntoView() {
        val older = (1..8).map { visit("Shop $it", SyncStatus.SYNCED, createdAt = TEST_NOW - it * HOUR) }
        var overview by mutableStateOf(VisitsOverview(older, emptyList()))
        compose.setContent {
            AgentVisitAppTheme(dynamicColor = false) {
                VisitListScreen(
                    state = VisitListUiState.Loaded(overview),
                    isOnline = true,
                    serverMode = ServerMode.FLAKY,
                    onLogVisit = {},
                    onSyncNow = {},
                    onServerModeChange = {},
                )
            }
        }
        compose.onNodeWithText("Shop 1").assertIsDisplayed()

        // What the list sees when the agent comes back from the form after saving.
        overview = VisitsOverview(listOf(visit("Joshi Mart", createdAt = TEST_NOW)) + older, emptyList())

        compose.onNodeWithText("Joshi Mart").assertIsDisplayed()
    }
}
