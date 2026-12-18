package com.prakash.agentvisitapp.ui.visits

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prakash.agentvisitapp.R
import com.prakash.agentvisitapp.data.remote.ServerMode
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.Visit
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.model.VisitsOverview
import com.prakash.agentvisitapp.ui.components.SyncStatusChip
import com.prakash.agentvisitapp.ui.components.labelRes
import com.prakash.agentvisitapp.ui.theme.AgentVisitAppTheme

@Composable
fun VisitListRoute(
    onLogVisit: () -> Unit,
    viewModel: VisitListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val serverMode by viewModel.serverMode.collectAsStateWithLifecycle()
    VisitListScreen(
        state = state,
        isOnline = isOnline,
        serverMode = serverMode,
        onLogVisit = onLogVisit,
        onSyncNow = viewModel::syncNow,
        onServerModeChange = viewModel::setServerMode,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitListScreen(
    state: VisitListUiState,
    isOnline: Boolean,
    serverMode: ServerMode,
    onLogVisit: () -> Unit,
    onSyncNow: () -> Unit,
    onServerModeChange: (ServerMode) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                actions = {
                    IconButton(onClick = onSyncNow) {
                        Icon(Icons.Filled.Refresh, stringResource(R.string.action_sync_now))
                    }
                    ServerModeMenu(serverMode, onServerModeChange)
                },
                title = {
                    Column {
                        Text(stringResource(R.string.visits_title))
                        if (state is VisitListUiState.Loaded && state.overview.today.isNotEmpty()) {
                            Text(
                                stringResource(
                                    R.string.visits_sync_summary,
                                    state.overview.syncedTodayCount,
                                    state.overview.today.size,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            val logVisitLabel = stringResource(R.string.action_log_visit)
            ExtendedFloatingActionButton(
                onClick = onLogVisit,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(logVisitLabel) },
                // Material 3 clears the label's semantics inside the FAB, so screen readers would
                // only hear "Button". Label the button itself.
                modifier = Modifier.semantics { contentDescription = logVisitLabel },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            AnimatedVisibility(visible = !isOnline) { OfflineBanner() }

            when (state) {
                VisitListUiState.Loading -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }

                is VisitListUiState.Loaded ->
                    if (state.overview.isEmpty) {
                        EmptyState()
                    } else {
                        VisitList(state.overview)
                    }
            }
        }
    }
}

@Composable
private fun VisitList(overview: VisitsOverview) {
    val earlier = overview.earlierUnsynced
    val listState = rememberLazyListState()
    // LazyColumn keeps its place by item key, so a visit added at the top would land
    // just above the screen and look like it was never saved. Jump back to the top
    // whenever a newer visit shows up.
    val newestId = overview.today.firstOrNull()?.id
    LaunchedEffect(newestId) {
        if (newestId != null) listState.animateScrollToItem(0)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        // Bottom padding leaves room so the FAB never covers the last card.
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (earlier.isNotEmpty()) {
            // Headers only matter when there is more than one section.
            item(key = "header-today") { SectionHeader(stringResource(R.string.section_today)) }
        }
        if (overview.today.isEmpty()) {
            item(key = "today-empty") {
                Text(
                    stringResource(R.string.visits_empty_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(overview.today, key = Visit::id) { visit -> VisitCard(visit, showDate = false) }

        if (earlier.isNotEmpty()) {
            item(key = "header-earlier") {
                SectionHeader(
                    title = pluralStringResource(R.plurals.section_earlier_unsynced, earlier.size, earlier.size),
                    subtitle = stringResource(R.string.section_earlier_unsynced_body),
                )
            }
            items(earlier, key = Visit::id) { visit -> VisitCard(visit, showDate = true) }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Column(Modifier.padding(top = 8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OfflineBanner() {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                stringResource(R.string.offline_banner),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

/** Demo control for the fake server, so reviewers can watch failures and retries happen. */
@Composable
private fun ServerModeMenu(current: ServerMode, onSelect: (ServerMode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, stringResource(R.string.server_menu))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Text(
                stringResource(R.string.server_menu),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            ServerMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(stringResource(mode.labelRes)) },
                    leadingIcon = {
                        RadioButton(selected = mode == current, onClick = null)
                    },
                    onClick = {
                        onSelect(mode)
                        expanded = false
                    },
                )
            }
        }
    }
}

@get:StringRes
private val ServerMode.labelRes: Int
    get() = when (this) {
        ServerMode.RELIABLE -> R.string.server_reliable
        ServerMode.FLAKY -> R.string.server_flaky
        ServerMode.DOWN -> R.string.server_down
    }

@Composable
private fun VisitCard(visit: Visit, showDate: Boolean) {
    val context = LocalContext.current
    val timeFormat = remember(context) { DateFormat.getTimeFormat(context) }
    val dateFormat = remember(context) { DateFormat.getMediumDateFormat(context) }
    val time = timeFormat.format(visit.createdAt)
    val timestamp = if (showDate) "${dateFormat.format(visit.createdAt)}, $time" else time

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    visit.shopName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    timestamp,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(visit.outcome.labelRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            if (visit.note.isNotBlank()) {
                Text(
                    visit.note,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(2.dp))
            SyncStatusChip(visit.syncStatus)
            if (visit.syncStatus == SyncStatus.FAILED && visit.lastError != null) {
                Text(
                    pluralStringResource(
                        R.plurals.sync_failed_detail,
                        visit.attemptCount,
                        visit.attemptCount,
                        visit.lastError,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.visits_empty_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.visits_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private fun previewVisit(id: String, status: SyncStatus, outcome: VisitOutcome, note: String = "") =
    Visit(
        id = id,
        shopName = "Shop $id",
        outcome = outcome,
        note = note,
        photoPath = null,
        createdAt = 1_797_501_600_000L,
        syncStatus = status,
        attemptCount = 0,
        lastError = null,
    )

@Preview(showBackground = true)
@Composable
private fun VisitListPreview() {
    AgentVisitAppTheme(dynamicColor = false) {
        VisitListScreen(
            state = VisitListUiState.Loaded(
                VisitsOverview(
                    today = listOf(
                        previewVisit("A", SyncStatus.PENDING, VisitOutcome.FOLLOW_UP, "Owner away, call back at 4"),
                        previewVisit("B", SyncStatus.FAILED, VisitOutcome.NO_ORDER)
                            .copy(attemptCount = 2, lastError = "Server unavailable (simulated)"),
                        previewVisit("C", SyncStatus.SYNCED, VisitOutcome.ORDER_PLACED, "12 cartons"),
                    ),
                    earlierUnsynced = listOf(
                        previewVisit("D", SyncStatus.FAILED, VisitOutcome.ORDER_PLACED)
                            .copy(createdAt = 1_797_415_200_000L, attemptCount = 5, lastError = "Server unavailable (simulated)"),
                    ),
                )
            ),
            isOnline = false,
            serverMode = ServerMode.FLAKY,
            onLogVisit = {}, onSyncNow = {}, onServerModeChange = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun VisitListEmptyPreview() {
    AgentVisitAppTheme(dynamicColor = false) {
        VisitListScreen(
            state = VisitListUiState.Loaded(VisitsOverview(emptyList(), emptyList())),
            isOnline = true,
            serverMode = ServerMode.FLAKY,
            onLogVisit = {}, onSyncNow = {}, onServerModeChange = {},
        )
    }
}
