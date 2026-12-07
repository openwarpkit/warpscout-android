package io.github.openwarpkit.warpscout.ui.screen

import io.github.openwarpkit.warpscout.ui.components.OperationSnackbarHost
import io.github.openwarpkit.warpscout.ui.components.showIssue
import io.github.openwarpkit.warpscout.core.AppIssue
import io.github.openwarpkit.warpscout.ui.components.OperationErrorCard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.Alignment
import androidx.compose.runtime.key
import androidx.compose.runtime.DisposableEffect
import io.github.openwarpkit.warpscout.ui.components.LocalNavigationOverlayHeight
import io.github.openwarpkit.warpscout.ui.components.RedesignScaffold
import io.github.openwarpkit.warpscout.ui.components.IconTone
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.core.OperationRequest
import io.github.openwarpkit.warpscout.core.tunnelProtocols
import io.github.openwarpkit.warpscout.data.TextDocument
import io.github.openwarpkit.warpscout.data.ToolSearchResult
import io.github.openwarpkit.warpscout.ui.AppViewModel
import io.github.openwarpkit.warpscout.ui.components.OperationPanel
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

private data class DiscoveryAttempt(
    val parameters: String,
    val working: Int,
    val total: Int,
    val completed: Boolean,
    val selected: Boolean
)

internal data class SocksOperationParameters(
    val endpoint: String,
    val port: Int,
    val protocol: String,
    val tunnelProtocol: String,
    val timeoutSec: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(viewModel: AppViewModel, onOpenScan: () -> Unit, onDetailVisibilityChange: (Boolean) -> Unit = {}) {
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    val results by viewModel.toolResults.collectAsStateWithLifecycle()
    val exportError by viewModel.exportError.collectAsStateWithLifecycle()
    val socksPort by viewModel.socksPort.collectAsStateWithLifecycle()
    val socksEndpoint by viewModel.socksEndpoint.collectAsStateWithLifecycle()
    val socksProtocol by viewModel.socksProtocol.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var socksProtocolExpanded by remember { mutableStateOf(false) }
    var showSocksInstructions by remember { mutableStateOf(false) }
    var tool by rememberSaveable { mutableStateOf<String?>(null) }
    var showingResult by rememberSaveable { mutableStateOf(false) }
    val back = { if (showingResult) showingResult = false else tool = null }
    BackHandler(tool != null) { back() }
    DisposableEffect(tool != null) {
        onDetailVisibilityChange(tool != null)
        onDispose { onDetailVisibilityChange(false) }
    }
    var junkI1 by rememberSaveable { mutableStateOf("") }
    var pendingDocument by remember { mutableStateOf<TextDocument?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val document = pendingDocument
        if (uri != null && document != null) viewModel.saveText(document, uri)
        pendingDocument = null
    }

    LaunchedEffect(exportError) {
        exportError?.let {
            snackbarHostState.showIssue(it)
            viewModel.clearExportError()
        }
    }

    if (showSocksInstructions) {
        AlertDialog(
            onDismissRequest = { showSocksInstructions = false },
            title = { Text(stringResource(R.string.socks_instructions_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.socks_instructions_intro))
                    Text(
                        text = stringResource(
                            R.string.socks_proxy_address,
                            socksPort.trim().ifEmpty { "1080" }
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(stringResource(R.string.socks_instructions_details))
                }
            },
            confirmButton = {
                OutlinedButton(onClick = { showSocksInstructions = false }) {
                    Text(stringResource(R.string.socks_instructions_done))
                }
            }
        )
    }

    val selected = tool
    val isJunk = selected == "find-junk"
    val result = if (isJunk) results.junk else results.sni
    val running = selected != null && operation.operation == selected && operation.running
    val title = when {
        showingResult -> R.string.last_search
        isJunk -> R.string.find_junk
        selected == "find-sni" -> R.string.find_sni
        selected == "socks" -> R.string.socks
        else -> R.string.tools_title
    }
    if (socksProtocolExpanded) {
        SingleChoiceDialog(stringResource(R.string.protocol), tunnelProtocols.map { it.id to it.label }, socksProtocol,
            { socksProtocolExpanded = false }, leading = { Icon(Icons.Outlined.Layers, null, Modifier.size(22.dp)) }) {
            viewModel.setSocksProtocol(it)
            socksProtocolExpanded = false
        }
    }

    if (showingResult && result != null) {
        LastSearchPanel(
            result = result,
            onBack = back,
            snackbar = snackbarHostState,
            enabled = !operation.running,
            onApply = { if (!operation.running && viewModel.applyToolResult(it)) onOpenScan() },
            onSave = {
                pendingDocument = it
                saveLauncher.launch(it.fileName)
            },
            onShare = viewModel::shareText
        )
    } else key(selected, showingResult) {
        RedesignScaffold(stringResource(title), if (selected == null) null else back, bottomBar = {
            if (selected != null && !showingResult) {
                val valid = selected != "socks" || (socksEndpoint.isNotBlank() && socksPort.toIntOrNull() in 1..65535)
                ToolActions(stringResource(if (running) R.string.stop_operation else R.string.start),
                    enabled = running || (!operation.running && valid), onAction = {
                        if (running) viewModel.stop()
                        else if (selected == "socks") {
                            viewModel.start(socksOperationParameters(socksEndpoint.trim(), socksPort.toInt(), socksProtocol).toOperationRequest())
                        } else {
                            val protocol = if (isJunk) "awg" else "masque"
                            val payload = JSONObject().put("protocol", protocol).put("timeoutSec", 2)
                                .put("jobs", if (isJunk) 10 else 14).put("samplePerSubnet", if (isJunk) 3 else 1)
                                .put("tunnelPingCount", 10)
                            if (isJunk) junkI1.trim().takeIf(String::isNotEmpty)?.let { payload.put("awgI1", it) }
                            else payload.put("masqueAttempts", 3)
                            viewModel.start(OperationRequest(selected, payload.toString(), protocol = protocol))
                        }
                    })
            }
        }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).imePadding()) {
                Column(Modifier.fillMaxSize()) {

                    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = LocalNavigationOverlayHeight.current)
                        .padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (selected == null) {
                            GroupTitle(stringResource(R.string.secondary_general))
                            GroupItem(stringResource(R.string.find_junk), Icons.Outlined.Layers, "AWG · I1", first = true, destination = true, iconTone = IconTone.Pink) { tool = "find-junk" }
                            GroupItem(stringResource(R.string.find_sni), Icons.Outlined.Public, "MASQUE H3 / H2", destination = true, iconTone = IconTone.Teal) { tool = "find-sni" }
                            GroupItem(stringResource(R.string.socks), Icons.Outlined.Hub, "127.0.0.1:$socksPort", last = true, destination = true, iconTone = IconTone.Amber) { tool = "socks" }
                        } else {
                            val description = when(selected) {
                                "find-junk" -> R.string.find_junk_description
                                "find-sni" -> R.string.find_sni_description
                                else -> R.string.socks_description
                            }
                            Text(stringResource(description), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (selected == "socks") {
                                GroupTitle(stringResource(R.string.secondary_general))
                                GroupItem(stringResource(R.string.protocol), Icons.Outlined.Layers,
                                    tunnelProtocols.firstOrNull { it.id == socksProtocol }?.label ?: socksProtocol,
                                    first = true, enabled = !operation.running, choice = true) { socksProtocolExpanded = true }
                                GroupFields(first = false, last = true) {
                                    OutlinedTextField(socksEndpoint, viewModel::setSocksEndpoint,
                                        label = { Text(stringResource(R.string.best_endpoint)) }, modifier = Modifier.fillMaxWidth(),
                                        enabled = !operation.running, singleLine = true)
                                    OutlinedTextField(socksPort, viewModel::setSocksPort,
                                        label = { Text(stringResource(R.string.port)) }, modifier = Modifier.fillMaxWidth(),
                                        enabled = !operation.running, singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                }
                                GroupTitle(stringResource(R.string.socks_instructions_title))
                                GroupItem(stringResource(R.string.socks_instructions), Icons.Outlined.Info, first = true, last = true) {
                                    showSocksInstructions = true
                                }
                            } else {
                                if (isJunk) {
                                    GroupTitle(stringResource(R.string.secondary_general))
                                    GroupFields(first = true, last = true) {
                                        OutlinedTextField(junkI1, { junkI1 = it }, label = { Text("I1") },
                                            supportingText = { Text(stringResource(R.string.find_junk_i1_hint)) },
                                            enabled = !operation.running, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                                GroupTitle(stringResource(R.string.nav_history))
                                GroupItem(stringResource(R.string.last_search), Icons.Outlined.History,
                                    result?.let { DateFormat.getDateTimeInstance().format(Date(it.finishedAt)) },
                                    first = true, last = true, enabled = result != null, destination = true) { showingResult = true }
                            }
                            if (operation.operation == selected && running) {
                                GroupTitle(stringResource(R.string.progress))
                                GroupItem(operation.phase.ifBlank { stringResource(R.string.phase_preparing) }, Icons.Outlined.Timelapse,
                                    if (selected == "socks" && operation.localPort != null) "127.0.0.1:${operation.localPort}"
                                    else "${operation.completed} / ${operation.total}", true, true)
                            } else if (operation.operation == selected) {
                                OperationPanel(operation, viewModel::stop, viewModel::dismissOperation)
                            }
                        }
                    }

                }
                OperationSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).padding(bottom = LocalNavigationOverlayHeight.current))
            }
        }
    }
}

internal fun socksOperationParameters(
    endpoint: String,
    port: Int,
    protocol: String
): SocksOperationParameters {
    require(tunnelProtocols.any { it.id == protocol })
    return SocksOperationParameters(
        endpoint = endpoint,
        port = port,
        protocol = protocol,
        tunnelProtocol = protocol,
        timeoutSec = 2
    )
}

private fun SocksOperationParameters.toOperationRequest(): OperationRequest {
    val payload = JSONObject()
        .put("endpoint", endpoint)
        .put("port", port)
        .put("protocol", protocol)
        .put("scan", JSONObject().put("protocol", tunnelProtocol).put("timeoutSec", timeoutSec))
        .toString()
    return OperationRequest("socks", payload, protocol = protocol, localPort = port)
}

@Composable
private fun LastSearchPanel(
    result: ToolSearchResult, onBack: () -> Unit, snackbar: SnackbarHostState,
    enabled: Boolean,
    onApply: (ToolSearchResult) -> Unit,
    onSave: (TextDocument) -> Unit,
    onShare: (TextDocument) -> Unit
) {
    val context = LocalContext.current
    val request = remember(result.requestJson) { runCatching { JSONObject(result.requestJson) }.getOrNull() }
    val payload = remember(result.resultJson) { runCatching { JSONObject(result.resultJson) }.getOrNull() }
    val requestParameters = remember(request, result.operation) { requestParameters(result.operation, request) }
    val selectedParameters = remember(payload, result.operation) { selectedParameters(result.operation, payload) }
    val attempts = remember(payload, result.operation) { discoveryAttempts(result.operation, payload) }
    val issue = if (result.errorCode != "canceled" && (result.errorCode != null || result.errorMessage != null)) {
        AppIssue.resolve(result.errorCode, result.errorReason, result.operation, result.errorMessage)
    } else null
    val errorText = issue?.let { stringResource(it.title) + "\n" + stringResource(it.hint) }
    val document = remember(result, requestParameters, selectedParameters, attempts, errorText) {
        discoveryDocument(result, requestParameters, selectedParameters, attempts, errorText)
    }

    RedesignScaffold(stringResource(R.string.last_search), onBack, bottomBar = {
        ToolActions(
            stringResource(if (selectedParameters == null) R.string.save_variants else R.string.use_for_scan),
            enabled = selectedParameters == null || enabled,
            onAction = { if (selectedParameters == null) onSave(document) else onApply(result) }
        ) {
            if (selectedParameters != null) {
                androidx.compose.material3.OutlinedIconButton(onClick = { onSave(document) }) {
                    Icon(Icons.Outlined.Download, stringResource(R.string.save_variants))
                }
            }
            androidx.compose.material3.OutlinedIconButton(onClick = { onShare(document) }) {
                Icon(Icons.Outlined.Share, stringResource(R.string.share_variants))
            }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                GroupTitle(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(result.finishedAt)))
                GroupFields(first = true, last = true) {
                    issue?.let { OperationErrorCard(it) }
                    ParameterBlock(stringResource(R.string.search_parameters), requestParameters)
                    if (selectedParameters != null) {
                        ParameterBlock(stringResource(R.string.selected_parameters), selectedParameters)
                        OutlinedButton(onClick = { copyText(context, selectedParameters) }) {
                            Icon(Icons.Outlined.ContentCopy, null)
                            Text(stringResource(R.string.copy_parameters), Modifier.padding(start = 8.dp))
                        }
                    }
                }
                GroupTitle(stringResource(R.string.tested_variants))
                if (attempts.isEmpty()) {
                    GroupFields(true, true) { Text(stringResource(R.string.no_results)) }
                } else {
                    attempts.forEachIndexed { index, attempt ->
                        GroupFields(index == 0, index == attempts.lastIndex) { DiscoveryAttemptRow(index + 1, attempt) }
                    }
                }
            }
            OperationSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = LocalNavigationOverlayHeight.current))
        }
    }
}

@Composable
private fun ParameterBlock(title: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DiscoveryAttemptRow(index: Int, attempt: DiscoveryAttempt) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (attempt.selected) {
            Text(
                stringResource(R.string.selected_variant),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            "$index. ${attempt.parameters}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace
        )
        Text(
            if (attempt.completed) {
                stringResource(R.string.discovery_working_format, attempt.working, attempt.total)
            } else {
                stringResource(R.string.not_completed)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun requestParameters(operation: String, request: JSONObject?): String {
    if (request == null) return "-"
    val keys = when (operation) {
        "find-junk" -> listOf("protocol", "timeoutSec", "jobs", "samplePerSubnet", "tunnelPingCount", "awgI1")
        else -> listOf("protocol", "timeoutSec", "jobs", "samplePerSubnet", "tunnelPingCount", "masqueAttempts")
    }
    return keys.mapNotNull { key ->
        request.opt(key).takeUnless { it == null || it == JSONObject.NULL }?.let { "$key=$it" }
    }.joinToString("  ").ifBlank { "-" }
}

private fun selectedParameters(operation: String, payload: JSONObject?): String? {
    payload ?: return null
    return when (operation) {
        "find-junk" -> {
            val count = payload.optInt("junkCount")
            if (count <= 0) null else buildString {
                append("Jc=$count  Jmin=${payload.optInt("junkMin")}  Jmax=${payload.optInt("junkMax")}")
                payload.optString("i1").takeIf(String::isNotBlank)?.let { append("\nI1=$it") }
            }
        }
        "find-sni" -> payload.optString("sni").takeIf(String::isNotBlank)?.let {
            "protocol=${payload.optString("protocol").ifBlank { "masque" }}  SNI=$it  attempts=${payload.optInt("attempts", 3)}"
        }
        else -> null
    }
}

private fun discoveryAttempts(operation: String, payload: JSONObject?): List<DiscoveryAttempt> {
    val tested = payload?.optJSONArray("tested") ?: return emptyList()
    return (0 until tested.length()).mapNotNull { index ->
        val item = tested.optJSONObject(index) ?: return@mapNotNull null
        val parameters = when (operation) {
            "find-junk" -> buildString {
                append("Jc=${item.optInt("junkCount")} Jmin=${item.optInt("junkMin")} Jmax=${item.optInt("junkMax")}")
                item.optString("i1").takeIf(String::isNotBlank)?.let { append(" I1=$it") }
            }
            else -> "SNI=${item.optString("sni")}"
        }
        DiscoveryAttempt(
            parameters = parameters,
            working = item.optInt("working"),
            total = item.optInt("total"),
            completed = item.optBoolean("completed"),
            selected = item.optBoolean("selected")
        )
    }
}

private fun discoveryDocument(
    result: ToolSearchResult,
    requestParameters: String,
    selectedParameters: String?,
    attempts: List<DiscoveryAttempt>,
    errorText: String?
): TextDocument {
    val toolName = if (result.operation == "find-junk") "AWG Junk" else "MASQUE SNI"
    val timestamp = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(result.finishedAt))
    val content = buildString {
        appendLine("WarpScout for Android")
        appendLine(toolName)
        appendLine(timestamp)
        appendLine()
        appendLine("Status: ${result.status}")
        errorText?.let { appendLine(it) }
        appendLine("Search: $requestParameters")
        appendLine("Selected: ${selectedParameters ?: "-"}")
        appendLine()
        appendLine("Tested variants:")
        attempts.forEachIndexed { index, attempt ->
            val status = if (attempt.completed) "${attempt.working}/${attempt.total} working" else "not completed"
            val selected = if (attempt.selected) " selected" else ""
            appendLine("${index + 1}. ${attempt.parameters} | $status$selected")
        }
    }
    return TextDocument(
        fileName = "warpscout-${result.operation}-${result.finishedAt}.txt",
        content = content
    )
}

private fun copyText(context: Context, value: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard.setPrimaryClip(ClipData.newPlainText("WarpScout parameters", value))
}
