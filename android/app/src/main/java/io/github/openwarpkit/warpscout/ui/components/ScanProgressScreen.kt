package io.github.openwarpkit.warpscout.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.core.OperationState
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
internal fun ScanProgressScreen(
    state: OperationState,
    finishedAt: Long?,
    status: String?,
    onBack: () -> Unit,
    onOpenReport: () -> Unit
) {
    var now by remember(state.startedAt) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.startedAt, state.running) {
        while (state.running) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val elapsed = (((finishedAt ?: now) - state.startedAt) / 1000).coerceAtLeast(0)
    val title = when {
        state.running -> state.phase.ifBlank { stringResource(R.string.phase_preparing) }
        status == "Interrupted" -> stringResource(R.string.status_interrupted)
        state.errorMessage != null -> stringResource(R.string.status_failed)
        else -> stringResource(R.string.status_completed)
    }
    RedesignScaffold(stringResource(R.string.nav_scan), onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.progress), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Surface(shape = connectedShape(true, true), color = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(ScanGlyph, null, Modifier.size(20.dp))
                        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (state.total > 0) Text("${state.completed} / ${state.total}", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.total > 0 || !state.running) {
                        LinearProgressIndicator(progress = { state.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    } else LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
            state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text(stringResource(R.string.report_section), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(
                    R.string.working_endpoints to state.working.toString(),
                    R.string.elapsed to String.format(Locale.ROOT, "%02d:%02d", elapsed / 60, elapsed % 60)
                ).forEachIndexed { index, (id, value) ->
                    Surface(shape = connectedShape(index == 0, index == 1), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(id))
                            Text(value, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            if (!state.running && state.historyId != null) {
                FilledTonalButton(onClick = onOpenReport, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Description, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.view_report))
                }
            }
        }
    }
}
