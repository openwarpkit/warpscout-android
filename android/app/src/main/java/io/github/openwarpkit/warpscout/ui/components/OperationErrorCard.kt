package io.github.openwarpkit.warpscout.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.core.AppIssue

@Composable
internal fun OperationErrorCard(issue: AppIssue, count: String? = null, onDismiss: (() -> Unit)? = null) {
    val dark = isSystemInDarkTheme()
    val accent = if (dark) Color(0xFFFFB4AB) else Color(0xFF8D241D)
    Surface(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        shape = connectedShape(true, true),
        color = if (dark) Color(0xFF442A2A) else Color(0xFFFCE9E6),
        contentColor = if (dark) Color(0xFFF1D7D3) else Color(0xFF552923)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(24.dp), tint = accent)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(issue.title), color = accent, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(issue.hint), style = MaterialTheme.typography.bodyMedium)
                }
            }
            count?.let { Text(it, Modifier.align(Alignment.End), style = MaterialTheme.typography.labelLarge) }
            if (onDismiss != null) {
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.dismiss), color = accent)
                }
            }
        }
    }
}

private class IssueVisuals(val issue: AppIssue) : SnackbarVisuals {
    override val message = issue.name
    override val actionLabel: String? = null
    override val withDismissAction = true
    override val duration = SnackbarDuration.Indefinite
}

internal suspend fun SnackbarHostState.showIssue(issue: AppIssue) = showSnackbar(IssueVisuals(issue))

@Composable
internal fun OperationSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        val visuals = data.visuals
        if (visuals is IssueVisuals) {
            Column(Modifier.padding(12.dp)) { OperationErrorCard(visuals.issue, onDismiss = data::dismiss) }
        } else {
            Snackbar(data)
        }
    }
}
