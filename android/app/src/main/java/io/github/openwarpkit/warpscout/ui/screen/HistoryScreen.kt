package io.github.openwarpkit.warpscout.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.data.HistoryEntity
import io.github.openwarpkit.warpscout.ui.AppViewModel
import io.github.openwarpkit.warpscout.ui.HistoryFocusRequest
import io.github.openwarpkit.warpscout.ui.HistoryFocusResolution
import io.github.openwarpkit.warpscout.ui.components.LocalNavigationOverlayHeight
import io.github.openwarpkit.warpscout.ui.components.RedesignScaffold
import io.github.openwarpkit.warpscout.ui.components.RowLeadingIcon
import io.github.openwarpkit.warpscout.ui.components.IconTone
import io.github.openwarpkit.warpscout.ui.components.connectedShape
import io.github.openwarpkit.warpscout.ui.resolveHistoryFocus
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay

private const val HistoryHighlightDurationMs = 1_800L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: AppViewModel,
    focusRequest: HistoryFocusRequest? = null,
    onFocusConsumed: (HistoryFocusRequest) -> Unit = {},
    onOpenReport: (Long) -> Unit
) {
    val historySnapshot by viewModel.historySnapshot.collectAsStateWithLifecycle()
    val history = historySnapshot.items
    val listState = rememberLazyListState()
    var highlightedRequest by remember { mutableStateOf<HistoryFocusRequest?>(null) }

    LaunchedEffect(focusRequest, historySnapshot) {
        val request = focusRequest ?: return@LaunchedEffect
        when (
            val resolution = resolveHistoryFocus(
                request,
                historySnapshot.loaded,
                history.map(HistoryEntity::id)
            )
        ) {
            HistoryFocusResolution.Waiting -> Unit
            is HistoryFocusResolution.Found -> {
                highlightedRequest = resolution.request
                onFocusConsumed(resolution.request)
            }
            is HistoryFocusResolution.Missing -> {
                highlightedRequest = null
                onFocusConsumed(resolution.request)
            }
        }
    }

    LaunchedEffect(highlightedRequest, history) {
        val request = highlightedRequest ?: return@LaunchedEffect
        val index = history.indexOfFirst { it.id == request.historyId }
        if (index < 0) {
            highlightedRequest = null
            return@LaunchedEffect
        }
        listState.animateScrollToItem(index + 1)
        delay(HistoryHighlightDurationMs)
        if (highlightedRequest == request) highlightedRequest = null
    }

    RedesignScaffold(stringResource(R.string.nav_history)) { padding ->
        if (history.isEmpty()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(bottom = LocalNavigationOverlayHeight.current).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    stringResource(R.string.history_empty),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp,
                    top = 12.dp,
                    end = 20.dp,
                    bottom = 24.dp + LocalNavigationOverlayHeight.current
                ),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                item("history-heading") {
                    Text(
                        stringResource(R.string.history_title),
                        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                itemsIndexed(history, key = { _, row -> row.id }) { index, item ->
                    val highlighted = item.id == highlightedRequest?.historyId
                    val containerColor by animateColorAsState(
                        targetValue = if (highlighted) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        animationSpec = tween(durationMillis = 220),
                        label = "historyRowHighlight"
                    )
                    Surface(
                        color = containerColor,
                        shape = connectedShape(index == 0, index == history.lastIndex),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { selected = highlighted }
                            .clickable {
                                highlightedRequest = null
                                onOpenReport(item.id)
                            }
                    ) {
                        HistoryRow(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(item: HistoryEntity) {
    Row(
        Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val (icon, tone) = when (item.status) {
            "Completed" -> Icons.Outlined.CheckCircle to IconTone.Green
            "Interrupted" -> Icons.Outlined.PauseCircle to IconTone.Amber
            "Running" -> Icons.Outlined.History to null
            else -> Icons.Outlined.ErrorOutline to IconTone.Red
        }
        RowLeadingIcon(icon, tint = tone?.tint ?: MaterialTheme.colorScheme.primary,
            containerColor = tone?.container ?: MaterialTheme.colorScheme.primaryContainer)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                listOf(localizedPreset(item.preset), protocolSummaryLabel(item.protocol)).filter(String::isNotBlank).joinToString(" · "),
                style = MaterialTheme.typography.titleMedium
            )
            val date = remember(item.startedAt) {
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.startedAt))
            }
            Text(listOf(date, historyStatus(item.status)).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if ((item.status == "Running" || item.status == "Interrupted") && item.progressTotal > 0) {
                Text("${item.progressCompleted}/${item.progressTotal}", style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace)
            }
        }
        Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun historyStatus(status: String): String = when (status) {
    "Running" -> stringResource(R.string.active_operation)
    "Completed" -> stringResource(R.string.status_completed)
    "Interrupted" -> stringResource(R.string.status_interrupted)
    else -> stringResource(R.string.status_failed)
}
