package com.prakash.agentvisitapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.prakash.agentvisitapp.model.SyncStatus
import com.prakash.agentvisitapp.ui.theme.AgentVisitAppTheme

/**
 * Small pill showing whether a visit has reached the server. Each state pairs an icon with
 * text, so it never relies on colour alone.
 */
@Composable
fun SyncStatusChip(status: SyncStatus, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        SyncStatus.SYNCED -> colors.primaryContainer to colors.onPrimaryContainer
        SyncStatus.FAILED -> colors.errorContainer to colors.onErrorContainer
        SyncStatus.PENDING, SyncStatus.SYNCING -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    val label = stringResource(status.labelRes)

    Row(
        modifier = modifier
            .background(container, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StatusIcon(status, content)
        Text(label, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

@Composable
private fun StatusIcon(status: SyncStatus, tint: Color) {
    val iconModifier = Modifier.size(14.dp)
    when (status) {
        SyncStatus.SYNCED -> Icon(Icons.Filled.CheckCircle, null, iconModifier, tint)
        SyncStatus.FAILED -> Icon(Icons.Filled.Warning, null, iconModifier, tint)
        SyncStatus.PENDING -> Icon(Icons.Filled.Refresh, null, iconModifier, tint)
        SyncStatus.SYNCING -> CircularProgressIndicator(
            modifier = iconModifier,
            color = tint,
            strokeWidth = 2.dp,
        )
    }
}

@Preview
@Composable
private fun SyncStatusChipPreview() {
    AgentVisitAppTheme(dynamicColor = false) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SyncStatus.entries.forEach { SyncStatusChip(it) }
        }
    }
}
