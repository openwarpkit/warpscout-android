@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.openwarpkit.warpscout.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.core.StoredScanOptions
import io.github.openwarpkit.warpscout.core.isAwgProtocol
import io.github.openwarpkit.warpscout.core.parseStoredScanOptions
import io.github.openwarpkit.warpscout.core.tunnelProtocols
import io.github.openwarpkit.warpscout.data.HistoryEntity
import io.github.openwarpkit.warpscout.data.ReportImageColumn
import io.github.openwarpkit.warpscout.data.ReportImageDocument
import io.github.openwarpkit.warpscout.data.ReportImageRow
import io.github.openwarpkit.warpscout.data.ReportImageRowStyle
import io.github.openwarpkit.warpscout.data.TextDocument
import io.github.openwarpkit.warpscout.data.configFileName
import io.github.openwarpkit.warpscout.ui.AppViewModel
import io.github.openwarpkit.warpscout.ui.components.RedesignScaffold
import io.github.openwarpkit.warpscout.ui.components.connectedShape
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject

internal data class ReportEndpoint(
    val endpoint: String,
    val region: String,
    val node: String,
    val country: String,
    val nodeLocation: String,
    val endpointPingMs: Double,
    val tunnelPingMs: Double,
    val lossPercent: Double,
    val speedMbps: Double,
    val working: Boolean,
    val durable: Boolean,
    val telegram: Boolean? = null
)

internal enum class ReportColumn(val label: Int, val width: Dp) {
    Status(R.string.report_status, 68.dp),
    Endpoint(R.string.report_endpoint, 154.dp),
    Telegram(R.string.telegram, 80.dp),
    EndpointPing(R.string.endpoint_ping, 78.dp),
    TunnelPing(R.string.tunnel_ping, 78.dp),
    Loss(R.string.loss, 54.dp),
    Region(R.string.seen_as, 78.dp),
    Node(R.string.node, 52.dp),
    NodeLocation(R.string.node_location, 128.dp),
    Speed(R.string.speed, 84.dp)
}

internal enum class ReportSortDirection {
    Ascending,
    Descending
}

internal data class ReportSort(
    val column: ReportColumn,
    val direction: ReportSortDirection
)

internal enum class ScanSettingId(val label: Int) {
    ScanType(R.string.scan_type),
    Protocol(R.string.protocol),
    OuterEndpoint(R.string.through_endpoint),
    InnerProtocol(R.string.inner_protocol),
    IpFamily(R.string.ip_family),
    PortScanMode(R.string.port_scan_mode),
    Port(R.string.port),
    Target(R.string.custom_target),
    Timeout(R.string.timeout),
    Jobs(R.string.jobs),
    Sampling(R.string.sampling),
    TunnelPings(R.string.tunnel_pings),
    PingTarget(R.string.ping_target),
    BestBy(R.string.best_endpoint_by),
    SpeedTest(R.string.speed_test),
    Telegram(R.string.check_telegram),
    AWGParameters(R.string.awg_parameters),
    AWGI1(R.string.awg_i1),
    AWGAutoI1(R.string.awg_auto_i1),
    MASQUESNI(R.string.masque_sni),
    MASQUEAttempts(R.string.masque_attempts),
    IncludeNodes(R.string.include_nodes),
    IncludeCountries(R.string.include_countries),
    ExcludeNodes(R.string.exclude_nodes),
    ExcludeCountries(R.string.exclude_countries),
    MTU(R.string.mtu),
    DNS(R.string.dns),
    ConfigurationFormat(R.string.configuration_format)
}

internal data class ScanSettingValue(val id: ScanSettingId, val value: String)

internal data class DisplayScanSetting(val label: String, val value: String)

private enum class ReportPage { Overview, Table, Settings, Endpoint, Node, Text }

@Composable
fun ReportScreen(
    viewModel: AppViewModel,
    historyId: Long,
    onBack: () -> Unit,
    onUseForScan: () -> Unit,
    onViewConfig: (String, String) -> Unit
) {
    val snapshot by viewModel.historySnapshot.collectAsStateWithLifecycle()
    val item = snapshot.items.firstOrNull { it.id == historyId }
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    val exportError by viewModel.exportError.collectAsStateWithLifecycle()
    val enabled = !operation.running
    val errorMessage = stringResource(R.string.operation_failed)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var page by rememberSaveable(historyId) { mutableStateOf(ReportPage.Overview) }
    var returnPage by rememberSaveable(historyId) { mutableStateOf(ReportPage.Overview) }
    var detailIndex by rememberSaveable(historyId) { mutableIntStateOf(0) }
    var nodeKey by rememberSaveable(historyId) { mutableStateOf("") }
    var byNode by rememberSaveable(historyId) { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var formatMenu by remember { mutableStateOf(false) }
    var pendingFormat by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingEndpoint by rememberSaveable { mutableStateOf<String?>(null) }
    val configPicker = rememberLauncherForActivityResult(CreateConfigFile) { uri ->
        val format = pendingFormat
        val address = pendingEndpoint
        pendingFormat = null
        pendingEndpoint = null
        if (uri != null && format != null && address != null) {
            viewModel.saveReportConfig(historyId, format, address, uri, errorMessage)
        }
    }
    val jsonPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.saveReportJson(historyId, uri, errorMessage)
    }
    val textPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) viewModel.savePlainReport(historyId, uri, errorMessage)
    }
    var imageUri by rememberSaveable { mutableStateOf<String?>(null) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        imageUri = uri?.toString()
    }

    val results = remember(item?.resultJson) { parseReport(item?.resultJson.orEmpty()) }
    val options = remember(item?.optionsJson) { parseStoredScanOptions(item?.optionsJson.orEmpty()) }
    val best = remember(results, options) { bestEndpointsByNode(results, options.bestBy, options.sweepPorts) }
    val pager = rememberPagerState(pageCount = { best.size })
    val selected = best.getOrNull(pager.currentPage)
    val formats = remember(item?.protocol, options) {
        listOfNotNull(nativeConfigFormat(item?.protocol.orEmpty(), options), "mihomo").distinct()
    }
    var chosenFormat by rememberSaveable(historyId) { mutableStateOf<String?>(null) }
    val format = chosenFormat?.takeIf(formats::contains) ?: formats.first()
    val groups = remember(results) { results.indices.groupBy { results[it].node } }
    val nodeSummaries = remember(groups, results, options.bestBy) {
        val comparator = compareBy<ReportEndpoint> { !it.working || !it.durable }
            .thenComparator { a, b -> compareBestEndpoints(a, b, options.bestBy) }
        groups.map { (node, indices) -> node to indices.map(results::get).minWith(comparator) }
    }
    val working = remember(results) { results.count { it.working && it.durable } }
    val tested = maxOf(item?.progressCompleted ?: 0, results.size)
    val detail = results.getOrNull(detailIndex)
    val date = remember(item?.startedAt) {
        item?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it.startedAt)) }.orEmpty()
    }
    val title = stringResource(when (page) {
        ReportPage.Overview, ReportPage.Table -> R.string.report_section
        ReportPage.Settings -> R.string.scan_settings
        ReportPage.Endpoint -> R.string.report_endpoint
        ReportPage.Node -> R.string.node
        ReportPage.Text -> R.string.plain_report
    })
    var hideEmpty by rememberSaveable(historyId) { mutableStateOf(true) }
    var sortColumn by rememberSaveable(historyId) { mutableStateOf<ReportColumn?>(null) }
    var direction by rememberSaveable(historyId) { mutableStateOf(ReportSortDirection.Ascending) }
    val columns = remember(results, options.checkTelegram, hideEmpty) {
        visibleReportColumns(results, hideEmpty, options.checkTelegram || results.any { it.telegram != null })
    }
    val sorted = remember(results, sortColumn, direction) {
        sortReportResults(results, sortColumn?.let { ReportSort(it, direction) })
    }
    val imageTitle = stringResource(R.string.report_image_title)
    val imageMetadata = listOf(
        stringResource(R.string.protocol) to protocolSummaryLabel(item?.protocol.orEmpty()),
        stringResource(R.string.report_image_working) to "$working / $tested",
        stringResource(R.string.report_image_date) to date
    )
    val columnLabels = columns.map { stringResource(it.label) }
    val workingLabel = stringResource(R.string.status_working)
    val tornLabel = stringResource(R.string.status_torn_down)
    val failedLabel = stringResource(R.string.status_failed)
    val yes = stringResource(R.string.telegram_yes)
    val no = stringResource(R.string.telegram_no)
    fun imageDocument() = ReportImageDocument(
        historyId = historyId,
        title = imageTitle,
        metadata = imageMetadata,
        columns = columns.mapIndexed { index, col -> ReportImageColumn(columnLabels[index], (col.width.value * 2f).roundToInt()) },
        rows = sorted.map { endpoint ->
            ReportImageRow(
                columns.map { col -> reportImageValue(endpoint, col, workingLabel, tornLabel, failedLabel, yes, no) },
                when {
                    !endpoint.working -> ReportImageRowStyle.Failed
                    endpoint.durable -> ReportImageRowStyle.Working
                    else -> ReportImageRowStyle.TornDown
                }
            )
        }
    )
    LaunchedEffect(imageUri, item) {
        val uri = imageUri ?: return@LaunchedEffect
        if (item != null) {
            viewModel.saveReportImage(imageDocument(), Uri.parse(uri))
            imageUri = null
        }
    }
    LaunchedEffect(exportError) {
        exportError?.let {
            snackbar.showSnackbar(it)
            viewModel.clearExportError()
        }
    }
    fun download(address: String) {
        if (!enabled) return
        pendingFormat = format
        pendingEndpoint = address
        configPicker.launch(configFileName(historyId, format))
    }
    fun showEndpoint(index: Int) {
        returnPage = page
        detailIndex = index
        page = ReportPage.Endpoint
    }
    val back = {
        when (page) {
            ReportPage.Overview -> onBack()
            ReportPage.Endpoint -> page = returnPage
            else -> page = ReportPage.Overview
        }
    }
    BackHandler(enabled = page != ReportPage.Overview, onBack = back)
    val imageName = "warpscout-report-$historyId.png"
    val activeAddress = if (page == ReportPage.Endpoint) detail?.endpoint else selected?.endpoint
    RedesignScaffold(title, onBack = back, actions = {
        if (item?.resultJson != null && page == ReportPage.Text) {
            IconButton(onClick = { viewModel.openReport(item) }, enabled = enabled) {
                Icon(Icons.Outlined.OpenInNew, stringResource(R.string.open_txt))
            }
        } else if (item?.resultJson != null && page == ReportPage.Overview) {
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, title) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    ReportMenuItem(R.string.show_report_table) { menu = false; page = ReportPage.Table }
                    ReportMenuItem(R.string.scan_settings) { menu = false; page = ReportPage.Settings }
                    ReportMenuItem(R.string.plain_report, enabled) { menu = false; page = ReportPage.Text }
                    ReportMenuItem(R.string.share_txt, enabled) { menu = false; viewModel.shareReport(item) }
                    ReportMenuItem(R.string.export_report_json, enabled) { menu = false; jsonPicker.launch("warpscout-report-$historyId.json") }
                    ReportMenuItem(R.string.save_report_image, enabled) { menu = false; imagePicker.launch(imageName) }
                    ReportMenuItem(R.string.share_report_image, enabled) { menu = false; viewModel.shareReportImage(imageDocument()) }
                }
            }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                !snapshot.loaded -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                item?.resultJson == null || (results.isEmpty() && page == ReportPage.Overview) -> {
                    Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Search, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.no_results), textAlign = TextAlign.Center)
                        if (item != null) {
                            TextButton(onClick = { viewModel.applyHistoryScan(item); onUseForScan() }, enabled = enabled) {
                                Text(stringResource(R.string.use_scan_settings))
                            }
                        }
                    }
                }
                page == ReportPage.Table -> Column(Modifier.fillMaxSize()) {
                    DetailedReportTable(
                        sorted, columns, sortColumn, direction, hideEmpty, { hideEmpty = !hideEmpty },
                        { column ->
                            val next = nextReportSort(sortColumn?.let { ReportSort(it, direction) }, column)
                            sortColumn = next.column; direction = next.direction
                        },
                        { endpoint -> showEndpoint(results.indexOf(endpoint)) },
                        Modifier.weight(1f)
                    )
                    ReportFileActions(
                        onShare = { viewModel.shareReportImage(imageDocument()) },
                        onDownload = { imagePicker.launch(imageName) },
                        enabled = enabled, downloadLabel = R.string.save_report_image, shareLabel = R.string.share_report_image
                    )
                }
                page == ReportPage.Settings -> {
                    val settings = remember(item.preset, item.protocol, options) { scanSettings(item.preset, item.protocol, options) }
                    val display = settings.map { DisplayScanSetting(stringResource(it.id.label), localizedScanSettingValue(it)) }
                    val copied = stringResource(R.string.scan_settings_copied)
                    Column(Modifier.fillMaxSize()) {
                        LazyColumn(
                            Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(20.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            itemsIndexed(display) { index, row ->
                                Surface(shape = connectedShape(index == 0, index == display.lastIndex), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                    Column(Modifier.fillMaxWidth().padding(16.dp)) { ScanSettingRow(row) }
                                }
                            }
                        }
                        ReportActionBar(
                            R.string.copy_scan_settings, Icons.Outlined.ContentCopy, {
                                context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(title, scanSettingsCopyText(title, display)))
                                scope.launch { snackbar.showSnackbar(copied) }
                            }, R.string.use_scan_settings, Icons.Outlined.Check, { viewModel.applyHistoryScan(item); onUseForScan() }, enabled
                        )
                    }
                }
                page == ReportPage.Text -> PlainReport(item, viewModel, enabled, { textPicker.launch("warpscout-report-$historyId.txt") })
                page == ReportPage.Endpoint && detail != null -> Column(Modifier.fillMaxSize()) {
                    EndpointDetails(detail, columns, Modifier.weight(1f))
                    if (detail.working && detail.durable) {
                        ReportActionBar(R.string.configuration_format, Icons.Outlined.ExpandMore, { formatMenu = true },
                            R.string.download_configuration, Icons.Outlined.Download, { download(detail.endpoint) }, enabled)
                    }
                }
                page == ReportPage.Node -> {
                    val indices = groups[nodeKey].orEmpty()
                    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        item { Text(nodeKey.ifBlank { "-" }, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 16.dp)) }
                        itemsIndexed(indices) { row, index ->
                            ResultRow(results[index], options.bestBy, row == 0, row == indices.lastIndex) { showEndpoint(index) }
                        }
                    }
                }
                else -> LazyColumn(
                    Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    item {
                        Text(
                            listOf(date, protocolSummaryLabel(item.protocol), localizedPreset(item.preset)).filter(String::isNotBlank).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(20.dp))
                        if (best.isNotEmpty()) {
                            HorizontalPager(state = pager, key = { index -> "${best[index].node}/${best[index].endpoint}" }, modifier = Modifier.fillMaxWidth()) { index ->
                                val endpoint = best[index]
                                BestAddressCard(endpoint, index, best.size,
                                    previous = { scope.launch { pager.animateScrollToPage(index - 1) } },
                                    next = { scope.launch { pager.animateScrollToPage(index + 1) } },
                                    onClick = { showEndpoint(results.indexOf(endpoint)) })
                            }
                            Spacer(Modifier.height(12.dp))
                            ConfigSplitButton(format, enabled, { selected?.let { download(it.endpoint) } }, { formatMenu = true })
                        } else {
                            OutlinedButton(
                                onClick = { viewModel.applyHistoryScan(item); onUseForScan() },
                                enabled = enabled, modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.use_scan_settings)) }
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(stringResource(R.string.report_summary, working, tested), style = MaterialTheme.typography.labelLarge)
                        AddressGrouping(byNode) { byNode = it }
                    }
                    if (byNode) {
                        itemsIndexed(nodeSummaries, key = { _, row -> row.first }) { index, (node, bestMember) ->
                            ResultRow(
                                bestMember, options.bestBy, index == 0, index == nodeSummaries.lastIndex,
                                titleOverride = listOf(node.ifBlank { "-" }, bestMember.nodeLocation).filter(String::isNotBlank).joinToString(" · ")
                            ) {
                                nodeKey = node
                                page = ReportPage.Node
                            }
                        }
                    } else {
                        itemsIndexed(results) { index, endpoint ->
                            ResultRow(endpoint, options.bestBy, index == 0, index == results.lastIndex) { showEndpoint(index) }
                        }
                    }
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
    }
    if (formatMenu && activeAddress != null) {
        AlertDialog(
            onDismissRequest = { formatMenu = false },
            title = { Text(stringResource(R.string.configuration_format)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    formats.forEachIndexed { index, option ->
                        Surface(
                            onClick = { chosenFormat = option; formatMenu = false; onViewConfig(option, activeAddress) },
                            enabled = enabled, modifier = Modifier.fillMaxWidth(),
                            shape = connectedShape(index == 0, index == formats.lastIndex),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Description, null)
                                Text(stringResource(configTitleResource(option)), Modifier.weight(1f))
                                Icon(Icons.Outlined.ChevronRight, null)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { formatMenu = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun ReportMenuItem(label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, enabled = enabled, onClick = onClick)
}

@Composable
internal fun localizedPreset(preset: String): String = when (preset.lowercase(Locale.ROOT)) {
    "", "standard" -> stringResource(R.string.preset_standard)
    "durable" -> stringResource(R.string.preset_durable)
    "full" -> stringResource(R.string.preset_full)
    else -> preset
}


@Composable
private fun ScanSettingRow(setting: DisplayScanSetting) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            setting.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            setting.value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun localizedScanSettingValue(setting: ScanSettingValue): String = when (setting.id) {
    ScanSettingId.ScanType -> stringResource(
        when (setting.value) {
            "durable" -> R.string.preset_durable
            "full" -> R.string.preset_full
            else -> R.string.preset_standard
        }
    )
    ScanSettingId.Protocol,
    ScanSettingId.InnerProtocol -> protocolDisplayName(setting.value)
    ScanSettingId.IpFamily -> stringResource(
        if (setting.value == "ipv6") R.string.ipv6 else R.string.ipv4
    )
    ScanSettingId.PortScanMode -> stringResource(
        when (setting.value) {
            "open" -> R.string.port_scan_open
            "all" -> R.string.port_scan_all
            "per-endpoint" -> R.string.port_scan_per_endpoint
            else -> R.string.port_scan_first
        }
    )
    ScanSettingId.Port -> if (setting.value == "automatic") {
        stringResource(R.string.setting_automatic)
    } else {
        setting.value
    }
    ScanSettingId.Target -> if (setting.value == "built-in") {
        stringResource(R.string.setting_builtin_pools)
    } else {
        setting.value
    }
    ScanSettingId.Sampling -> if (setting.value == "full") {
        stringResource(R.string.setting_full_sampling)
    } else {
        stringResource(R.string.setting_sample_per_subnet, setting.value.toIntOrNull() ?: 0)
    }
    ScanSettingId.TunnelPings -> if (setting.value == "disabled") {
        stringResource(R.string.setting_disabled)
    } else {
        setting.value
    }
    ScanSettingId.BestBy -> stringResource(
        if (setting.value == "speed") R.string.best_by_speed else R.string.best_by_ping
    )
    ScanSettingId.Telegram, ScanSettingId.SpeedTest,
    ScanSettingId.AWGAutoI1 -> stringResource(
        if (setting.value == "enabled") R.string.setting_enabled else R.string.setting_disabled
    )
    ScanSettingId.AWGI1,
    ScanSettingId.MASQUESNI,
    ScanSettingId.MTU,
    ScanSettingId.DNS -> if (setting.value == "default") {
        stringResource(R.string.setting_default)
    } else {
        setting.value
    }
    else -> setting.value
}

private fun protocolDisplayName(protocol: String): String =
    tunnelProtocols.firstOrNull { it.id.equals(protocol, ignoreCase = true) }?.label ?: "WG"

internal fun protocolSummaryLabel(protocol: String): String =
    if (protocol.equals("awg31", ignoreCase = true)) protocolDisplayName(protocol) else protocol.uppercase(Locale.ROOT)

internal fun nativeConfigFormat(reportProtocol: String, options: StoredScanOptions): String? {
    val protocol = options.protocol.ifBlank { reportProtocol }.lowercase(Locale.ROOT)
    return when (protocol) {
        "wg" -> if (options.throughEndpoint.isNotBlank() && options.innerProtocol.isAwgProtocol()) "amneziawg" else "wireguard"
        "awg", "awg31" -> "amneziawg"
        "masque", "masque-h2" -> "usque"
        else -> null
    }
}

internal fun scanSettings(
    preset: String,
    reportProtocol: String,
    options: StoredScanOptions
): List<ScanSettingValue> {
    val protocol = options.protocol.ifBlank { reportProtocol }.lowercase(Locale.ROOT)
    val through = options.throughEndpoint.trim()
    val sweepPorts = options.sweepPorts.trim()
    val tunnelPings = options.tunnelPingCount
    val bestBy = options.bestBy.ifBlank { "ping" }

    return buildList {
        add(ScanSettingValue(ScanSettingId.ScanType, preset.ifBlank { "standard" }))
        add(ScanSettingValue(ScanSettingId.Protocol, protocol.ifBlank { "awg" }))
        if (through.isNotEmpty()) {
            add(ScanSettingValue(ScanSettingId.OuterEndpoint, through))
            add(ScanSettingValue(ScanSettingId.InnerProtocol, options.innerProtocol))
        }
        add(ScanSettingValue(ScanSettingId.IpFamily, if (options.ipv6) "ipv6" else "ipv4"))
        add(
            ScanSettingValue(
                ScanSettingId.PortScanMode,
                if (protocol.startsWith("masque")) "per-endpoint" else sweepPorts.ifBlank { "first" }
            )
        )
        add(
            ScanSettingValue(
                ScanSettingId.Port,
                options.port.takeIf { it > 0 }?.toString() ?: "automatic"
            )
        )
        add(
            ScanSettingValue(
                ScanSettingId.Target,
                options.customTarget.trim().ifBlank { "built-in" }
            )
        )
        add(ScanSettingValue(ScanSettingId.Timeout, options.timeoutSec.toString()))
        add(ScanSettingValue(ScanSettingId.Jobs, options.jobs.toString()))
        add(
            ScanSettingValue(
                ScanSettingId.Sampling,
                if (options.full || preset == "full") {
                    "full"
                } else {
                    options.samplePerSubnet.toString()
                }
            )
        )
        add(
            ScanSettingValue(
                ScanSettingId.TunnelPings,
                tunnelPings.takeIf { it > 0 }?.toString() ?: "disabled"
            )
        )
        if (tunnelPings > 0) {
            add(
                ScanSettingValue(
                    ScanSettingId.PingTarget,
                    options.pingTarget.trim().ifBlank { "1.1.1.1" }
                )
            )
        }
        add(ScanSettingValue(ScanSettingId.BestBy, bestBy))
        if (options.checkTelegram) add(ScanSettingValue(ScanSettingId.Telegram, "enabled"))
        add(
            ScanSettingValue(
                ScanSettingId.SpeedTest,
                if (options.speedTest || bestBy == "speed") "enabled" else "disabled"
            )
        )
        if (protocol.isAwgProtocol() || (through.isNotEmpty() && options.innerProtocol.isAwgProtocol())) {
            add(ScanSettingValue(ScanSettingId.AWGAutoI1, if (options.awgAutoI1) "enabled" else "disabled"))
            val junkCount = options.awgJunkCount.takeIf { it > 0 } ?: 6
            val junkMin = options.awgJunkMin.takeIf { it > 0 } ?: 10
            val junkMax = options.awgJunkMax.takeIf { it > 0 } ?: 50
            add(
                ScanSettingValue(
                    ScanSettingId.AWGParameters,
                    "Jc=$junkCount  Jmin=$junkMin  Jmax=$junkMax"
                )
            )
            add(
                ScanSettingValue(
                    ScanSettingId.AWGI1,
                    options.awgI1.trim().ifBlank { "default" }
                )
            )
        }
        if (protocol.startsWith("masque")) {
            add(
                ScanSettingValue(
                    ScanSettingId.MASQUESNI,
                    options.masqueSni.trim().ifBlank { "default" }
                )
            )
            add(
                ScanSettingValue(
                    ScanSettingId.MASQUEAttempts,
                    options.masqueAttempts.toString()
                )
            )
        }
        addSettingList(options.includeNodes, ScanSettingId.IncludeNodes)
        addSettingList(options.includeCountries, ScanSettingId.IncludeCountries)
        addSettingList(options.excludeNodes, ScanSettingId.ExcludeNodes)
        addSettingList(options.excludeCountries, ScanSettingId.ExcludeCountries)
        add(
            ScanSettingValue(
                ScanSettingId.MTU,
                options.mtu.takeIf { it > 0 }?.toString() ?: "default"
            )
        )
        add(ScanSettingValue(ScanSettingId.DNS, options.dns.joinToString(", ").ifBlank { "default" }))
        options.configurationFormat.trim().takeIf(String::isNotEmpty)?.let {
            add(ScanSettingValue(ScanSettingId.ConfigurationFormat, it))
        }
    }
}

private fun MutableList<ScanSettingValue>.addSettingList(values: List<String>, id: ScanSettingId) {
    values.takeIf(List<String>::isNotEmpty)?.let {
        add(ScanSettingValue(id, it.joinToString(", ")))
    }
}

internal fun scanSettingsCopyText(title: String, settings: List<DisplayScanSetting>): String =
    buildString {
        appendLine(title)
        settings.forEach { appendLine("${it.label}: ${it.value}") }
    }.trimEnd()

@Composable
private fun BestAddressCard(
    endpoint: ReportEndpoint, index: Int, count: Int, previous: () -> Unit, next: () -> Unit, onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val flag = countryFlag(endpoint.country)
                if (flag.isNotEmpty()) {
                    Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
                        Text(flag, fontSize = with(LocalDensity.current) { 20.dp.toSp() }, maxLines = 1, softWrap = false)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.best_endpoint), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                if (count > 1) {
                    IconButton(onClick = previous, enabled = index > 0) {
                        Icon(Icons.Outlined.ChevronLeft, stringResource(R.string.previous_best_endpoint))
                    }
                    Text("${index + 1}/$count", style = MaterialTheme.typography.labelMedium)
                    IconButton(onClick = next, enabled = index + 1 < count) {
                        Icon(Icons.Outlined.ChevronRight, stringResource(R.string.next_best_endpoint))
                    }
                }
            }
            Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
                Text(endpoint.endpoint, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleLarge)
                Text(listOf(endpoint.node, endpoint.nodeLocation).filter(String::isNotBlank).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EndpointMetric(stringResource(R.string.endpoint_ping), formatLatency(endpoint.endpointPingMs))
                EndpointMetric(stringResource(R.string.loss), formatPercent(endpoint.lossPercent, endpoint.tunnelPingMs > 0))
                EndpointMetric(stringResource(R.string.speed), formatSpeed(endpoint.speedMbps))
            }
        }
    }
}

@Composable
private fun ConfigSplitButton(format: String, enabled: Boolean, download: () -> Unit, choose: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Button(
                onClick = download, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp, topEnd = 4.dp, bottomEnd = 4.dp)
            ) {
                Icon(Icons.Outlined.Download, null)
                Text(stringResource(R.string.download_configuration), Modifier.padding(start = 8.dp))
            }
            Button(
                onClick = choose, enabled = enabled, modifier = Modifier.heightIn(min = 52.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 26.dp, bottomEnd = 26.dp)
            ) { Icon(Icons.Outlined.ExpandMore, stringResource(R.string.configuration_format)) }
        }
        Text(stringResource(configTitleResource(format)), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AddressGrouping(byNode: Boolean, onSelect: (Boolean) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        listOf(R.string.by_endpoint, R.string.by_node).forEachIndexed { index, id ->
            SegmentedButton(
                selected = byNode == (index == 1), onClick = { onSelect(index == 1) },
                shape = SegmentedButtonDefaults.itemShape(index, 2)
            ) { Text(stringResource(id)) }
        }
    }
}

@Composable
private fun ResultRow(
    endpoint: ReportEndpoint, bestBy: String, first: Boolean, last: Boolean,
    titleOverride: String? = null, onClick: () -> Unit
) {
    val color = when {
        !endpoint.working -> MaterialTheme.colorScheme.error
        !endpoint.durable -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        onClick = onClick, shape = connectedShape(first, last), color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val flag = countryFlag(endpoint.country)
            if (flag.isNotBlank()) Text(flag, modifier = Modifier.width(24.dp), fontSize = 17.sp)
            else Icon(if (endpoint.working && endpoint.durable) Icons.Outlined.Check else Icons.Outlined.Info, null, tint = color, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(titleOverride ?: endpoint.endpoint, style = MaterialTheme.typography.bodyMedium, fontFamily = if (titleOverride == null) FontFamily.Monospace else FontFamily.Default)
                Text(stringResource(when {
                    !endpoint.working -> R.string.status_failed
                    endpoint.durable -> R.string.status_working
                    else -> R.string.status_torn_down
                }), style = MaterialTheme.typography.labelSmall, color = color)
            }
            val metric = if (bestBy == "speed") formatSpeed(endpoint.speedMbps) else formatLatency(endpoint.endpointPingMs)
            Text(metric, style = MaterialTheme.typography.labelMedium)
            Icon(Icons.Outlined.ChevronRight, null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun EndpointDetails(endpoint: ReportEndpoint, columns: List<ReportColumn>, modifier: Modifier) {
    val context = LocalContext.current
    val copy = stringResource(R.string.report_endpoint)
    val working = stringResource(R.string.status_working)
    val torn = stringResource(R.string.status_torn_down)
    val failed = stringResource(R.string.status_failed)
    val yes = stringResource(R.string.telegram_yes)
    val no = stringResource(R.string.telegram_no)
    val metrics = columns.filter { it != ReportColumn.Endpoint }
    LazyColumn(modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    SelectionContainer(Modifier.weight(1f)) { Text(endpoint.endpoint, style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Monospace) }
                    IconButton(onClick = { context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(copy, endpoint.endpoint)) }) {
                        Icon(Icons.Outlined.ContentCopy, stringResource(R.string.copy))
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
        itemsIndexed(metrics) { i, col ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = connectedShape(i == 0, i == metrics.lastIndex)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(col.label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(reportImageValue(endpoint, col, working, torn, failed, yes, no), Modifier.weight(1f), textAlign = TextAlign.End)
                }
            }
        }
    }
}

@Composable
private fun DetailedReportTable(
    rows: List<ReportEndpoint>, columns: List<ReportColumn>, sortColumn: ReportColumn?, direction: ReportSortDirection,
    hideEmpty: Boolean, onToggleEmpty: () -> Unit, onSort: (ReportColumn) -> Unit, onRow: (ReportEndpoint) -> Unit,
    modifier: Modifier
) {
    val metrics = columns.filter { it != ReportColumn.Endpoint }.chunked(2)
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val page = selected.coerceIn(0, metrics.lastIndex.coerceAtLeast(0))
    val visible = listOf(ReportColumn.Endpoint) + metrics.getOrElse(page) { emptyList() }
    val working = stringResource(R.string.status_working)
    val torn = stringResource(R.string.status_torn_down)
    val failed = stringResource(R.string.status_failed)
    val yes = stringResource(R.string.telegram_yes)
    val no = stringResource(R.string.telegram_no)
    LazyColumn(modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = hideEmpty, onClick = onToggleEmpty, label = { Text(stringResource(R.string.hide_empty_columns)) })
                Spacer(Modifier.weight(1f))
                if (metrics.size > 1) {
                    IconButton(enabled = page > 0, onClick = { selected = page - 1 }) { Icon(Icons.Outlined.ChevronLeft, stringResource(metrics[(page - 1).coerceAtLeast(0)][0].label)) }
                    Text("${page + 1}/${metrics.size}", style = MaterialTheme.typography.labelSmall)
                    IconButton(enabled = page < metrics.lastIndex, onClick = { selected = page + 1 }) { Icon(Icons.Outlined.ChevronRight, stringResource(metrics[(page + 1).coerceAtMost(metrics.lastIndex)][0].label)) }
                }
            }
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = connectedShape(true, rows.isEmpty())) {
                Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) {
                    visible.forEach { col ->
                        Column(Modifier.weight(if (col == ReportColumn.Endpoint) 1.65f else 1f).heightIn(min = 48.dp).clickable { onSort(col) }.padding(8.dp)) {
                            Text(stringResource(col.label), style = MaterialTheme.typography.labelMedium)
                            if (sortColumn == col) Icon(
                                if (direction == ReportSortDirection.Ascending) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                                stringResource(if (direction == ReportSortDirection.Ascending) R.string.sorted_ascending else R.string.sorted_descending), Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
        itemsIndexed(rows) { i, endpoint ->
            Surface(onClick = { onRow(endpoint) }, color = MaterialTheme.colorScheme.surfaceContainerLow, shape = connectedShape(false, i == rows.lastIndex)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                    visible.forEach { col ->
                        Text(reportImageValue(endpoint, col, working, torn, failed, yes, no),
                            Modifier.weight(if (col == ReportColumn.Endpoint) 1.65f else 1f).padding(8.dp),
                            fontFamily = if (col == ReportColumn.Endpoint) FontFamily.Monospace else FontFamily.Default,
                            style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlainReport(item: HistoryEntity, viewModel: AppViewModel, enabled: Boolean, save: () -> Unit) {
    val failure = stringResource(R.string.operation_failed)
    val result by produceState<Result<TextDocument>?>(null, item, enabled) {
        value = null
        if (enabled) {
            value = try {
                Result.success(viewModel.renderPlainReport(item))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp)) {
            val document = result?.getOrNull()
            when {
                !enabled -> Text(stringResource(R.string.active_operation), Modifier.align(Alignment.Center))
                document != null -> SelectionContainer {
                    Text(document.content, Modifier.verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                }
                result == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                else -> Text(result?.exceptionOrNull()?.message ?: failure, Modifier.align(Alignment.Center))
            }
        }
        ReportFileActions(onShare = { viewModel.shareReport(item) }, onDownload = save, enabled = enabled && result?.isSuccess == true)
    }
}

internal fun bestEndpointsByNode(
    results: List<ReportEndpoint>,
    bestBy: String = "ping",
    sweepPorts: String = ""
): List<ReportEndpoint> =
    results
        .asSequence()
        .filter { it.working && it.durable && it.endpoint.isNotBlank() }
        .groupBy { if (sweepPorts.isNotEmpty()) it.endpoint else it.node.ifBlank { "-" } }
        .values
        .mapNotNull { group ->
            group.minWithOrNull { first, second -> compareBestEndpoints(first, second, bestBy) }
        }
        .sortedWith { first, second -> compareBestEndpoints(first, second, bestBy) }

private fun compareBestEndpoints(first: ReportEndpoint, second: ReportEndpoint, bestBy: String): Int {
    if (bestBy == "speed") {
        val speed = second.speedMbps.compareTo(first.speedMbps)
        if (speed != 0) return speed
    }
    val loss = first.lossPercent.compareTo(second.lossPercent)
    if (loss != 0) return loss
    val firstPing = first.tunnelPingMs.takeIf { it > 0 } ?: first.endpointPingMs
    val secondPing = second.tunnelPingMs.takeIf { it > 0 } ?: second.endpointPingMs
    val ping = firstPing.compareTo(secondPing)
    if (ping != 0) return ping
    return first.endpoint.compareTo(second.endpoint)
}

@Composable
private fun EndpointMetric(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
    }
}

internal fun visibleReportColumns(
    results: List<ReportEndpoint>,
    hideEmptyColumns: Boolean,
    checkTelegram: Boolean = results.any { it.telegram != null }
): List<ReportColumn> {
    val columns = ReportColumn.entries.filter { it != ReportColumn.Telegram || checkTelegram }
    if (!hideEmptyColumns) return columns
    return columns.filter { column ->
        when (column) {
            ReportColumn.Status, ReportColumn.Endpoint, ReportColumn.Telegram -> true
            ReportColumn.EndpointPing -> results.any { it.endpointPingMs > 0 }
            ReportColumn.TunnelPing, ReportColumn.Loss -> results.any { it.tunnelPingMs > 0 }
            ReportColumn.Region -> results.any { it.region.isNotBlank() }
            ReportColumn.Node -> results.any { it.node.isNotBlank() }
            ReportColumn.NodeLocation -> results.any { it.country.isNotBlank() || it.nodeLocation.isNotBlank() }
            ReportColumn.Speed -> results.any { it.speedMbps > 0 }
        }
    }
}

internal fun nextReportSort(current: ReportSort?, column: ReportColumn): ReportSort {
    if (current?.column == column) {
        return current.copy(
            direction = if (current.direction == ReportSortDirection.Ascending) {
                ReportSortDirection.Descending
            } else {
                ReportSortDirection.Ascending
            }
        )
    }
    val direction = when (column) {
        ReportColumn.EndpointPing,
        ReportColumn.TunnelPing,
        ReportColumn.Loss,
        ReportColumn.Speed -> ReportSortDirection.Descending
        else -> ReportSortDirection.Ascending
    }
    return ReportSort(column, direction)
}

internal fun sortReportResults(
    results: List<ReportEndpoint>,
    sort: ReportSort?
): List<ReportEndpoint> {
    if (sort == null) return results
    return results.sortedWith { first, second ->
        val firstMissing = !first.hasData(sort.column)
        val secondMissing = !second.hasData(sort.column)
        when {
            firstMissing && !secondMissing -> 1
            !firstMissing && secondMissing -> -1
            firstMissing && secondMissing -> 0
            else -> {
                val comparison = first.compareColumn(second, sort.column)
                if (sort.direction == ReportSortDirection.Ascending) comparison else -comparison
            }
        }
    }
}

private fun ReportEndpoint.hasData(column: ReportColumn): Boolean = when (column) {
    ReportColumn.Telegram -> telegram != null
    ReportColumn.Status, ReportColumn.Endpoint -> true
    ReportColumn.EndpointPing -> endpointPingMs > 0
    ReportColumn.TunnelPing, ReportColumn.Loss -> tunnelPingMs > 0
    ReportColumn.Region -> region.isNotBlank()
    ReportColumn.Node -> node.isNotBlank()
    ReportColumn.NodeLocation -> country.isNotBlank() || nodeLocation.isNotBlank()
    ReportColumn.Speed -> speedMbps > 0
}

private fun ReportEndpoint.compareColumn(other: ReportEndpoint, column: ReportColumn): Int = when (column) {
    ReportColumn.Telegram -> compareValues(telegram, other.telegram)
    ReportColumn.Status -> statusKey().compareTo(other.statusKey(), ignoreCase = true)
    ReportColumn.Endpoint -> endpoint.compareTo(other.endpoint, ignoreCase = true)
    ReportColumn.EndpointPing -> endpointPingMs.compareTo(other.endpointPingMs)
    ReportColumn.TunnelPing -> tunnelPingMs.compareTo(other.tunnelPingMs)
    ReportColumn.Loss -> lossPercent.compareTo(other.lossPercent)
    ReportColumn.Region -> region.compareTo(other.region, ignoreCase = true)
    ReportColumn.Node -> node.compareTo(other.node, ignoreCase = true)
    ReportColumn.NodeLocation -> nodeLocation.ifBlank { country }
        .compareTo(other.nodeLocation.ifBlank { other.country }, ignoreCase = true)
    ReportColumn.Speed -> speedMbps.compareTo(other.speedMbps)
}

private fun ReportEndpoint.statusKey(): String = when {
    !working -> "failed"
    durable -> "working"
    else -> "torn_down"
}

internal fun parseReport(json: String): List<ReportEndpoint> {
    val results = runCatching { JSONObject(json).optJSONArray("results") }.getOrNull() ?: return emptyList()
    return (0 until results.length()).mapNotNull { index ->
        results.optJSONObject(index)?.let {
            ReportEndpoint(
                endpoint = it.optString("endpoint"),
                region = it.optString("region"),
                node = it.optString("node"),
                country = it.optString("country"),
                nodeLocation = it.optString("nodeLocation"),
                endpointPingMs = measurementOrZero(it.optDouble("endpointPingMs")),
                tunnelPingMs = measurementOrZero(it.optDouble("tunnelPingMs")),
                lossPercent = measurementOrZero(it.optDouble("lossPercent")),
                speedMbps = measurementOrZero(it.optDouble("speedMbps")),
                working = it.optBoolean("working"),
                durable = it.optBoolean("durable"),
                telegram = it.opt("telegram") as? Boolean
            )
        }
    }
}

fun countryFlag(code: String): String {
    val normalized = code.trim().uppercase()
    if (normalized.length != 2 || normalized.any { it !in 'A'..'Z' }) return ""
    return normalized.map { Character.toChars(0x1F1E6 + (it - 'A')).concatToString() }.joinToString("")
}

internal fun withFlag(code: String, value: String): String {
    val label = value.ifBlank { code }.ifBlank { "-" }
    return countryFlag(code).takeIf(String::isNotBlank)?.let { "$it $label" } ?: label
}

internal fun formatLatency(value: Double): String = if (value > 0) "%.1f ms".format(value) else "-"

internal fun measurementOrZero(value: Double): Double = if (value.isFinite()) value else 0.0

internal fun formatPercent(value: Double, measured: Boolean): String =
    if (measured && value.isFinite() && value >= 0) "%.0f%%".format(value) else "-"

internal fun formatSpeed(value: Double): String = if (value > 0) "%.1f Mbps".format(value) else "-"

private fun reportImageValue(
    result: ReportEndpoint,
    column: ReportColumn,
    workingLabel: String,
    tornDownLabel: String,
    failedLabel: String,
    yesLabel: String,
    noLabel: String
): String = when (column) {
    ReportColumn.Telegram -> telegramLabel(result.telegram, yesLabel, noLabel)
    ReportColumn.Status -> when {
        !result.working -> failedLabel
        result.durable -> workingLabel
        else -> tornDownLabel
    }
    ReportColumn.Endpoint -> result.endpoint
    ReportColumn.EndpointPing -> formatLatency(result.endpointPingMs)
    ReportColumn.TunnelPing -> formatLatency(result.tunnelPingMs)
    ReportColumn.Loss -> formatPercent(result.lossPercent, result.tunnelPingMs > 0)
    ReportColumn.Region -> withFlag(result.region, result.region)
    ReportColumn.Node -> result.node.ifBlank { "-" }
    ReportColumn.NodeLocation -> withFlag(result.country, result.nodeLocation)
    ReportColumn.Speed -> formatSpeed(result.speedMbps)
}

private fun telegramLabel(value: Boolean?, yes: String, no: String): String = when (value) {
    true -> yes
    false -> no
    null -> "-"
}
