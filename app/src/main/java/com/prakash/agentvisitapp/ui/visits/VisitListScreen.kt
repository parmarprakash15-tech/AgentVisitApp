package com.prakash.agentvisitapp.ui.visits

import android.text.format.DateFormat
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prakash.agentvisitapp.R
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.model.Visit
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.ui.components.SyncStatusChip
import com.prakash.agentvisitapp.ui.components.labelRes
import com.prakash.agentvisitapp.ui.theme.AgentVisitAppTheme

@Composable
fun VisitListRoute(
    onLogVisit: () -> Unit,
    viewModel: VisitListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    VisitListScreen(state = state, onLogVisit = onLogVisit)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitListScreen(
    state: VisitListUiState,
    onLogVisit: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.visits_title))
                        if (state is VisitListUiState.Loaded && state.visits.isNotEmpty()) {
                            Text(
                                stringResource(
                                    R.string.visits_sync_summary,
                                    state.syncedCount,
                                    state.visits.size,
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
            ExtendedFloatingActionButton(
                onClick = onLogVisit,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.action_log_visit)) },
            )
        },
    ) { padding ->
        when (state) {
            VisitListUiState.Loading -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            is VisitListUiState.Loaded ->
                if (state.visits.isEmpty()) {
                    EmptyState(Modifier.padding(padding))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = padding.calculateTopPadding() + 8.dp,
                            // Leave room so the FAB never covers the last card.
                            bottom = padding.calculateBottomPadding() + 88.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.visits, key = Visit::id) { visit -> VisitCard(visit) }
                    }
                }
        }
    }
}

@Composable
private fun VisitCard(visit: Visit) {
    val context = LocalContext.current
    val timeFormat = remember(context) { DateFormat.getTimeFormat(context) }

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
                    timeFormat.format(visit.createdAt),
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
                listOf(
                    previewVisit("A", SyncStatus.PENDING, VisitOutcome.FOLLOW_UP, "Owner away, call back at 4"),
                    previewVisit("B", SyncStatus.FAILED, VisitOutcome.NO_ORDER),
                    previewVisit("C", SyncStatus.SYNCED, VisitOutcome.ORDER_PLACED, "12 cartons"),
                )
            ),
            onLogVisit = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun VisitListEmptyPreview() {
    AgentVisitAppTheme(dynamicColor = false) {
        VisitListScreen(state = VisitListUiState.Loaded(emptyList()), onLogVisit = {})
    }
}
