package com.prakash.agentvisitapp.ui.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prakash.agentvisitapp.R
import com.prakash.agentvisitapp.model.VisitOutcome
import com.prakash.agentvisitapp.ui.components.labelRes
import com.prakash.agentvisitapp.ui.theme.AgentVisitAppTheme

@Composable
fun LogVisitRoute(
    onDone: () -> Unit,
    viewModel: LogVisitViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) onDone()
    }

    LogVisitScreen(
        state = state,
        onShopNameChange = viewModel::onShopNameChange,
        onOutcomeSelect = viewModel::onOutcomeSelect,
        onNoteChange = viewModel::onNoteChange,
        onSave = viewModel::save,
        onBack = onDone,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogVisitScreen(
    state: LogVisitUiState,
    onShopNameChange: (String) -> Unit,
    onOutcomeSelect: (VisitOutcome) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.log_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
        // Save lives in a bottom bar that rides on top of the keyboard, so it is always
        // reachable while typing. The form above scrolls in the space that is left.
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = onSave,
                    enabled = !state.isSaving,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.log_save))
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = state.shopName,
                onValueChange = onShopNameChange,
                label = { Text(stringResource(R.string.log_shop_name)) },
                singleLine = true,
                isError = state.shopNameError,
                supportingText = if (state.shopNameError) {
                    { Text(stringResource(R.string.log_error_shop_required)) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.log_outcome),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (state.outcomeError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VisitOutcome.entries.forEach { outcome ->
                        val selected = state.outcome == outcome
                        FilterChip(
                            selected = selected,
                            onClick = { onOutcomeSelect(outcome) },
                            label = { Text(stringResource(outcome.labelRes)) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) }
                            } else null,
                        )
                    }
                }
                if (state.outcomeError) {
                    Text(
                        stringResource(R.string.log_error_outcome_required),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            OutlinedTextField(
                value = state.note,
                onValueChange = onNoteChange,
                label = { Text(stringResource(R.string.log_note)) },
                supportingText = {
                    Text(
                        stringResource(
                            R.string.log_char_count,
                            state.note.length,
                            LogVisitViewModel.NOTE_MAX,
                        )
                    )
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LogVisitPreview() {
    AgentVisitAppTheme(dynamicColor = false) {
        LogVisitScreen(
            state = LogVisitUiState(shopName = "Sharma Stores", outcome = VisitOutcome.FOLLOW_UP),
            onShopNameChange = {}, onOutcomeSelect = {}, onNoteChange = {}, onSave = {}, onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LogVisitErrorsPreview() {
    AgentVisitAppTheme(dynamicColor = false) {
        LogVisitScreen(
            state = LogVisitUiState(showErrors = true),
            onShopNameChange = {}, onOutcomeSelect = {}, onNoteChange = {}, onSave = {}, onBack = {},
        )
    }
}
