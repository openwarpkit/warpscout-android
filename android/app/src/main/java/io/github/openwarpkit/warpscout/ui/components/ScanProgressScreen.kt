package io.github.openwarpkit.warpscout.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.core.OperationState
import io.github.openwarpkit.warpscout.core.AppIssue
import io.github.openwarpkit.warpscout.core.failureIssue
import io.github.openwarpkit.warpscout.core.parseStoredScanOptions
import io.github.openwarpkit.warpscout.data.HistoryEntity
import io.github.openwarpkit.warpscout.ui.screen.GroupItem
import io.github.openwarpkit.warpscout.ui.screen.localizedPreset
import io.github.openwarpkit.warpscout.ui.screen.protocolSummaryLabel
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
internal fun ScanProgressScreen(
    state: OperationState,
    item: HistoryEntity?,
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
    val end = if (state.running) now else item?.finishedAt ?: now
    val elapsed = ((end - state.startedAt) / 1000).coerceAtLeast(0)
    val title = when {
        state.running -> state.phase.ifBlank { stringResource(R.string.phase_preparing) }
        item?.status == "Interrupted" -> stringResource(R.string.status_interrupted)
        state.errorMessage != null -> stringResource(R.string.status_failed)
        else -> stringResource(R.string.status_completed)
    }
    RedesignScaffold(stringResource(R.string.nav_scan), onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = LocalNavigationOverlayHeight.current).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.progress), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            val issue = state.failureIssue() ?: AppIssue.SCAN_FAILED.takeIf { item?.status == "Failed" }
            if (!state.running && issue != null) {
                OperationErrorCard(
                    issue = issue,
                    count = if (state.total > 0) "${state.completed} / ${state.total}" else null
                )
            } else Surface(shape = connectedShape(true, true), color = MaterialTheme.colorScheme.primaryContainer) {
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
            if (item != null) {
                val options = remember(item.optionsJson) { parseStoredScanOptions(item.optionsJson) }
                Text(stringResource(R.string.scan_settings), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                GroupItem(
                    localizedPreset(item.preset), Icons.Outlined.Layers,
                    listOf(protocolSummaryLabel(item.protocol), if (options.ipv6) "IPv6" else "IPv4")
                        .filter(String::isNotBlank).joinToString(" · "),
                    first = true, last = true
                )
            }
            Text(stringResource(R.string.report_section), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                GroupItem(stringResource(R.string.working_endpoints), Icons.Outlined.CheckCircle, state.working.toString(), first = true)
                GroupItem(stringResource(R.string.elapsed), Icons.Outlined.Schedule,
                    String.format(Locale.ROOT, "%02d:%02d", elapsed / 60, elapsed % 60), last = true)
            }
            if (!state.running && state.historyId != null) {
                GroupItem(stringResource(R.string.view_report), Icons.Outlined.Description,
                    first = true, last = true, destination = true, onClick = onOpenReport)
            }
        }
    }
}
