@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.openwarpkit.warpscout.ui.screen

import io.github.openwarpkit.warpscout.ui.components.OperationSnackbarHost
import io.github.openwarpkit.warpscout.ui.components.showIssue
import io.github.openwarpkit.warpscout.core.AppIssue
import io.github.openwarpkit.warpscout.ui.components.OperationErrorCard
import io.github.openwarpkit.warpscout.core.appIssue

import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.core.StoredScanOptions
import io.github.openwarpkit.warpscout.core.isAwgProtocol
import io.github.openwarpkit.warpscout.core.parseStoredScanOptions
import io.github.openwarpkit.warpscout.core.tunnelProtocols
import io.github.openwarpkit.warpscout.data.ReportImageColumn
import io.github.openwarpkit.warpscout.data.ReportImageDocument
import io.github.openwarpkit.warpscout.data.ReportImageRow
import io.github.openwarpkit.warpscout.data.ReportImageRowStyle
import io.github.openwarpkit.warpscout.data.TextDocument
import io.github.openwarpkit.warpscout.data.configFileName
import io.github.openwarpkit.warpscout.data.configExtension
import io.github.openwarpkit.warpscout.data.AMNEZIA_VPN_FORMAT
import io.github.openwarpkit.warpscout.data.supportsAmneziaVpn
import io.github.openwarpkit.warpscout.ui.AppViewModel
import io.github.openwarpkit.warpscout.ui.components.ExpressiveSwitch
import io.github.openwarpkit.warpscout.ui.components.LocalNavigationOverlayHeight
import io.github.openwarpkit.warpscout.ui.components.RedesignScaffold
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject
import io.github.openwarpkit.warpscout.core.telegramDcCount
import io.github.openwarpkit.warpscout.core.telegramDcReplies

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
    val telegram: Boolean? = null,
    val telegramDcCount: Int? = null,
    val telegramDcReplies: List<Boolean>? = null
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

internal data class ScanSettingValue(val id: ScanSettingId, val value: String, val copyValue: String? = null)

internal data class DisplayScanSetting(val label: String, val value: String)

private enum class ReportPage { Overview, Table, Settings, Endpoint, Node, Text }

@Composable
fun ReportScreen(
    viewModel: AppViewModel,
    historyId: Long,
    onBack: () -> Unit,
    onUseForScan: () -> Unit,
    onViewConfig: (String, String) -> Unit,
    onDetailChanged: (Boolean) -> Unit = {}
) {
    val snapshot by viewModel.historySnapshot.collectAsStateWithLifecycle()
    val item = snapshot.items.firstOrNull { it.id == historyId }
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    val exportError by viewModel.exportError.collectAsStateWithLifecycle()
    val enabled = !operation.running
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var page by rememberSaveable(historyId) { mutableStateOf(ReportPage.Overview) }
    var returnPage by rememberSaveable(historyId) { mutableStateOf(ReportPage.Overview) }
    var menuOrigin by rememberSaveable(historyId) { mutableStateOf(ReportPage.Overview) }
    var detailIndex by rememberSaveable(historyId) { mutableIntStateOf(0) }
    var nodeKey by rememberSaveable(historyId) { mutableStateOf("") }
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
            viewModel.saveReportConfig(historyId, format, address, uri)
        }
    }
    val jsonPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.saveReportJson(historyId, uri)
    }
    val textPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) viewModel.savePlainReport(historyId, uri)
    }
    var imageUri by rememberSaveable { mutableStateOf<String?>(null) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        imageUri = uri?.toString()
    }

    val results = remember(item?.resultJson) { parseReport(item?.resultJson.orEmpty()) }
    val options = remember(item?.optionsJson) { parseStoredScanOptions(item?.optionsJson.orEmpty()) }
    var byNode by rememberSaveable(historyId) { mutableStateOf(false) }
    val best = remember(results, options) { bestEndpointsByNode(results, options.bestBy, options.sweepPorts, options.checkTelegram) }
    val pager = rememberPagerState(pageCount = { best.size })
    val selected = best.getOrNull(pager.currentPage)
    val formats = remember(item?.protocol, options) {
        reportConfigFormats(item?.protocol.orEmpty(), options)
    }
    var chosenFormat by rememberSaveable(historyId) { mutableStateOf<String?>(null) }
    val format = chosenFormat?.takeIf(formats::contains) ?: formats.first()
    val rankedIndices = remember(results, options.checkTelegram) {
        if (options.checkTelegram) results.indices.sortedWith(compareBy(telegramRanking) { results[it] })
        else results.indices.toList()
    }
    val groups = remember(rankedIndices, results) { rankedIndices.groupBy { results[it].node } }
    val nodeSummaries = remember(groups, results, options) {
        val comparator = if (options.checkTelegram) telegramRanking else endpointRanking(options.bestBy)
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
        visibleReportColumns(results, hideEmpty, options.checkTelegram || results.any { it.hasTelegramResult })
    }
    val sorted = remember(results, rankedIndices, sortColumn, direction) {
        sortReportResults(rankedIndices.map(results::get), sortColumn?.let { ReportSort(it, direction) })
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
    fun imageDocument() = ReportImageDocument(
        historyId = historyId,
        title = imageTitle,
        metadata = imageMetadata,
        columns = columns.mapIndexed { index, col -> ReportImageColumn(columnLabels[index], (col.width.value * 2f).roundToInt()) },
        rows = sorted.map { endpoint ->
            ReportImageRow(
                columns.map { col -> reportImageValue(endpoint, col, workingLabel, tornLabel, failedLabel) },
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
            snackbar.showIssue(it)
            viewModel.clearExportError()
        }
    }
    fun download(address: String) {
        if (!enabled) return
        pendingFormat = format
        pendingEndpoint = address
        configPicker.launch(configFileName(format))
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
            ReportPage.Settings, ReportPage.Text -> page = menuOrigin
            else -> page = ReportPage.Overview
        }
    }
    BackHandler(enabled = page != ReportPage.Overview, onBack = back)
    val detailChanged by rememberUpdatedState(onDetailChanged)
    val emptyOverview = snapshot.loaded && item != null && results.isEmpty()
    LaunchedEffect(page, emptyOverview) { detailChanged(page != ReportPage.Overview || emptyOverview) }
    DisposableEffect(Unit) { onDispose { detailChanged(false) } }
    val imageName = "warpscout-report-$historyId.png"
    val activeAddress = if (page == ReportPage.Endpoint) detail?.endpoint else selected?.endpoint
    val settings = remember(item?.preset, item?.protocol, options, page) {
        if (item != null && page == ReportPage.Settings) scanSettings(item.preset, item.protocol, options) else emptyList()
    }
    val display = settings.map { displayScanSetting(it) }
    val copied = stringResource(R.string.scan_settings_copied)
    val plain by produceState<Result<TextDocument>?>(null, item, enabled, page == ReportPage.Text) {
        value = null
        if (item != null && enabled && page == ReportPage.Text) {
            value = try {
                Result.success(viewModel.renderPlainReport(item))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    val pages = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    pages.SaveableStateProvider(page.name) {
        RedesignScaffold(title, onBack = back, actions = {
            if (item?.resultJson != null && page == ReportPage.Text) {
                IconButton(onClick = { viewModel.openReport(item) }, enabled = enabled) {
                    Icon(Icons.Outlined.OpenInNew, stringResource(R.string.open_txt))
                }
            } else if (item?.resultJson != null && (page == ReportPage.Overview || page == ReportPage.Table)) {
                FilledTonalIconButton(onClick = { menu = true }, modifier = Modifier.padding(end = 8.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface)) {
                    Icon(Icons.Outlined.MoreHoriz, title, Modifier.size(22.dp))
                }
            }
        }, bottomBar = {
            if (item != null) {
                when {
                    emptyOverview && page == ReportPage.Overview -> ReportActionBar(primary = R.string.scan_settings,
                        primaryIcon = Icons.Outlined.Tune, primaryClick = { viewModel.applyHistoryScan(item); onUseForScan() }, enabled = enabled)
                    page == ReportPage.Table -> ReportFileActions(
                        onShare = { viewModel.shareReportImage(imageDocument()) }, onDownload = { imagePicker.launch(imageName) },
                        enabled = enabled, downloadLabel = R.string.save_report_image, shareLabel = R.string.share_report_image)
                    page == ReportPage.Settings -> ReportSettingsActionBar(
                        title, display, enabled, { scope.launch { snackbar.showSnackbar(copied) } },
                        { viewModel.applyHistoryScan(item); onUseForScan() }
                    )
                    page == ReportPage.Text -> ReportFileActions(onShare = { viewModel.shareReport(item) },
                        onDownload = { textPicker.launch("warpscout-report-$historyId.txt") }, enabled = enabled && plain?.isSuccess == true)
                }
            }
        }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                val issue = item?.issueKey?.let { AppIssue.resolve(it) } ?: AppIssue.SCAN_FAILED.takeIf { item?.status == "Failed" }
                when {
                    !snapshot.loaded -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    issue != null && (item?.resultJson == null || results.isEmpty() && page == ReportPage.Overview) -> Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)
                    ) { OperationErrorCard(issue) }
                    item?.resultJson == null || (results.isEmpty() && page == ReportPage.Overview) -> {
                        Column(Modifier.fillMaxSize()) {
                            Column(Modifier.weight(1f).fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                Icon(io.github.openwarpkit.warpscout.ui.components.ScanGlyph, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(20.dp))
                                Text(stringResource(R.string.no_results), textAlign = TextAlign.Center)
                            }
                        }
                    }
                    page == ReportPage.Table -> Column(Modifier.fillMaxSize()) {
                        DetailedReportTable(
                            sorted, columns, sortColumn, direction,
                            { column ->
                                val next = nextReportSort(sortColumn?.let { ReportSort(it, direction) }, column)
                                sortColumn = next.column; direction = next.direction
                            },
                            { endpoint -> showEndpoint(results.indexOf(endpoint)) },
                            Modifier.weight(1f)
                        )
                    }
                    page == ReportPage.Settings -> {
                        Column(Modifier.fillMaxSize()) {
                            LazyColumn(
                                Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(20.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                item { GroupTitle(stringResource(R.string.scan_general)) }
                                itemsIndexed(display) { index, row ->
                                    ReportSettingRow(settings[index], row, first = index == 0, last = index == display.lastIndex)
                                }
                            }
                        }
                    }
                    page == ReportPage.Text -> PlainReport(plain, enabled)
                    page == ReportPage.Endpoint && detail != null -> EndpointDetails(detail, columns, format, enabled,
                        download = { download(detail.endpoint) }, choose = { formatMenu = true })
                    page == ReportPage.Node -> {
                        val indices = groups[nodeKey].orEmpty()
                        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            item { Text(nodeKey.ifBlank { "-" }, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 16.dp)) }
                            items(indices) { index ->
                                ResultRow(results[index], options.bestBy, showTelegram = options.checkTelegram) { showEndpoint(index) }
                            }
                        }
                    }
                    else -> LazyColumn(
                        Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp,
                            bottom = 12.dp + LocalNavigationOverlayHeight.current),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        item {
                            Text(
                                listOfNotNull(date, protocolSummaryLabel(item.protocol), localizedPreset(item.preset),
                                    stringResource(R.string.status_interrupted).takeIf { item.status == "Interrupted" }).filter(String::isNotBlank).joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(20.dp))
                            issue?.let {
                                OperationErrorCard(it)
                                Spacer(Modifier.height(12.dp))
                            }
                            if (best.isNotEmpty()) {
                                HorizontalPager(state = pager, pageSpacing = 16.dp,
                                    key = { index -> "${best[index].node}/${best[index].endpoint}" }, modifier = Modifier.fillMaxWidth()) { index ->
                                    val endpoint = best[index]
                                    BestAddressCard(endpoint, index, best.size, options.checkTelegram,
                                        previous = { scope.launch { pager.animateScrollToPage((index - 1 + best.size) % best.size) } },
                                        next = { scope.launch { pager.animateScrollToPage((index + 1) % best.size) } },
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
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                GroupTitle(stringResource(R.string.report_section))
                                Text(stringResource(R.string.report_summary, working, tested), style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            ScanSegments(listOf(stringResource(R.string.by_endpoint), stringResource(R.string.by_node)), if (byNode) 1 else 0) { byNode = it == 1 }
                            Spacer(Modifier.height(10.dp))
                        }
                        if (byNode) {
                            items(nodeSummaries, key = { it.first }) { (node, bestMember) ->
                                ResultRow(
                                    bestMember, options.bestBy,
                                    titleOverride = listOf(node.ifBlank { "-" }, bestMember.nodeLocation).filter(String::isNotBlank).joinToString(" · ")
                                ) {
                                    val single = groups[node]?.singleOrNull()
                                    if (single != null) {
                                        showEndpoint(single)
                                    } else {
                                        nodeKey = node
                                        page = ReportPage.Node
                                    }
                                }
                            }
                        } else {
                            items(rankedIndices) { index ->
                                ResultRow(results[index], options.bestBy, showTelegram = options.checkTelegram) { showEndpoint(index) }
                            }
                        }
                    }
                }
                OperationSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = LocalNavigationOverlayHeight.current))
            }
        }
    }
    if (menu && item != null) {
        ReportMenuDialog(page == ReportPage.Table, enabled, hideEmpty, { hideEmpty = !hideEmpty }, { menu = false }) { label ->
            menu = false
            menuOrigin = page
            when (label) {
                R.string.show_report_table -> page = ReportPage.Table
                R.string.hide_report_table -> page = ReportPage.Overview
                R.string.scan_settings -> page = ReportPage.Settings
                R.string.plain_report -> page = ReportPage.Text
                R.string.share_txt -> viewModel.shareReport(item)
                R.string.export_report_json -> jsonPicker.launch("warpscout-report-$historyId.json")
                R.string.save_report_image -> imagePicker.launch(imageName)
                R.string.share_report_image -> viewModel.shareReportImage(imageDocument())
            }
        }
    }
    if (formatMenu && activeAddress != null) {
        OptionDialog(stringResource(R.string.configuration_format), { formatMenu = false }) {
            formats.forEach { option ->
                ReportDialogRow(configTitleResource(option),
                    if (option == "mihomo") Icons.Outlined.Layers else Icons.Outlined.Description, enabled) {
                    chosenFormat = option
                    formatMenu = false
                    onViewConfig(option, activeAddress)
                }
            }
        }
    }
}

@Composable
internal fun ReportMenuDialog(
    tableOpen: Boolean, enabled: Boolean, hideEmpty: Boolean, toggleEmpty: () -> Unit, close: () -> Unit, select: (Int) -> Unit
) {
    val choices = listOf(
        (if (tableOpen) R.string.hide_report_table else R.string.show_report_table) to Icons.Outlined.GridView,
        R.string.scan_settings to Icons.Outlined.Tune,
        R.string.plain_report to Icons.Outlined.Description,
        R.string.share_txt to Icons.Outlined.Share,
        R.string.export_report_json to Icons.Outlined.Download,
        R.string.save_report_image to Icons.Outlined.Save,
        R.string.share_report_image to Icons.Outlined.Share
    )
    OptionDialog(stringResource(R.string.report_section), close) {
        choices.forEachIndexed { index, (id, icon) ->
            ReportDialogRow(id, icon, enabled || index < 2) { select(id) }
        }
        if (tableOpen) {
            Row(Modifier.fillMaxWidth().toggleable(hideEmpty, role = androidx.compose.ui.semantics.Role.Switch) { toggleEmpty() }
                .heightIn(min = 51.dp).padding(horizontal = 24.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.ViewColumn, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.hide_empty_columns), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                ExpressiveSwitch(hideEmpty, onCheckedChange = null)
            }
        }
    }
}

@Composable
private fun ReportDialogRow(label: Int, icon: ImageVector, enabled: Boolean, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = click).heightIn(min = 51.dp)
        .padding(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else .38f))
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else .38f))
    }
}

@Composable
internal fun localizedPreset(preset: String): String = when (preset.lowercase(Locale.ROOT)) {
    "", "standard" -> stringResource(R.string.preset_standard)
    "durable" -> stringResource(R.string.preset_durable)
    "full" -> stringResource(R.string.preset_full)
    else -> preset
}


@Composable
internal fun ReportSettingsActionBar(title: String, rows: List<DisplayScanSetting>, enabled: Boolean, onCopied: () -> Unit, onApply: () -> Unit) {
    val context = LocalContext.current
    ReportActionBar(R.string.copy_scan_settings, Icons.Outlined.ContentCopy, {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(title, scanSettingsCopyText(title, rows)))
        onCopied()
    }, R.string.use_scan_settings, Icons.Outlined.Check, onApply, enabled)
}

@Composable
internal fun ReportSettingRow(setting: ScanSettingValue, text: DisplayScanSetting, first: Boolean, last: Boolean) {
    val context = LocalContext.current
    val payload = setting.copyValue
    val compact = setting.id == ScanSettingId.AWGI1 && payload != null
    GroupItem(
        title = text.label, icon = scanSettingIcon(setting.id),
        value = if (compact) compactI1(text.value) else text.value,
        first = first, last = last, compactValue = compact,
        trailingIcon = if (payload != null) Icons.Outlined.ContentCopy else null,
        actionLabel = if (payload != null) stringResource(R.string.copy) else null,
        onClick = payload?.let { fullValue ->
            { context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(text.label, fullValue)) }
        }
    )
}

private val i1Whitespace = Regex("\\s+")

internal fun compactI1(raw: String): String {
    val preview = raw.trim().replace(i1Whitespace, " ")
    val length = preview.codePointCount(0, preview.length)
    if (length <= 40) return preview
    return preview.substring(0, preview.offsetByCodePoints(0, 20)) + "\u2026" +
        preview.substring(preview.offsetByCodePoints(preview.length, -19))
}

private fun scanSettingIcon(id: ScanSettingId): ImageVector = when (id) {
    ScanSettingId.ScanType -> Icons.Outlined.Layers
    ScanSettingId.Protocol, ScanSettingId.InnerProtocol -> Icons.Outlined.Shield
    ScanSettingId.IpFamily, ScanSettingId.DNS, ScanSettingId.Target -> Icons.Outlined.Language
    ScanSettingId.Port, ScanSettingId.PortScanMode -> Icons.Outlined.Router
    ScanSettingId.AWGAutoI1, ScanSettingId.AWGI1, ScanSettingId.AWGParameters -> Icons.Outlined.Key
    ScanSettingId.Telegram -> Icons.Outlined.Chat
    ScanSettingId.Timeout -> Icons.Outlined.Schedule
    ScanSettingId.SpeedTest -> Icons.Outlined.Speed
    else -> Icons.Outlined.Tune
}

@Composable
internal fun displayScanSetting(setting: ScanSettingValue) =
    DisplayScanSetting(stringResource(setting.id.label), localizedScanSettingValue(setting))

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
    ScanSettingId.DNS -> if (setting.value == "default" && setting.copyValue == null) {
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

internal fun reportConfigFormats(reportProtocol: String, options: StoredScanOptions): List<String> = buildList {
    nativeConfigFormat(reportProtocol, options)?.let(::add)
    add("mihomo")
    if (supportsAmneziaVpn(reportProtocol, options)) add(AMNEZIA_VPN_FORMAT)
    val protocol = options.protocol.ifBlank { reportProtocol }.lowercase(Locale.ROOT)
    val nested = options.throughEndpoint.isNotBlank()
    if (nested && !options.innerProtocol.equals("wg", ignoreCase = true)) return@buildList
    when (protocol) {
        "wg" -> {
            add("xray")
            if (options.dns.isEmpty()) add("sing-box")
        }
        "awg", "awg31" -> add("xray-3x-ui")
        "masque", "masque-h2" -> if (!nested) add("xray-masque")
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
                    "Jc=$junkCount  Jmin=$junkMin  Jmax=$junkMax",
                    "Jc = $junkCount\nJmin = $junkMin\nJmax = $junkMax"
                )
            )
            add(
                ScanSettingValue(
                    ScanSettingId.AWGI1,
                    options.awgI1.ifBlank { "default" }, options.awgI1.takeUnless(String::isBlank)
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
        val mtu = options.mtu.takeIf { it > 0 }?.toString()
        add(ScanSettingValue(ScanSettingId.MTU, mtu ?: "default", mtu))
        val dns = options.dns.filter(String::isNotBlank).joinToString(", ").ifEmpty { null }
        add(ScanSettingValue(ScanSettingId.DNS, dns ?: "default", dns))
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
        append(title)
        settings.forEach { append("\n${it.label}: ${it.value}") }
    }

@Composable
private fun BestAddressCard(
    endpoint: ReportEndpoint, index: Int, count: Int, showTelegram: Boolean, previous: () -> Unit, next: () -> Unit, onClick: () -> Unit
) {
    Surface(
        onClick = onClick, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(27.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 200.dp).padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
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
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = previous, modifier = Modifier.size(40.dp, 44.dp)) {
                                Icon(Icons.Outlined.ChevronLeft, stringResource(R.string.previous_best_endpoint), Modifier.size(18.dp))
                            }
                            Text("${index + 1}/$count", style = MaterialTheme.typography.labelMedium)
                            IconButton(onClick = next, modifier = Modifier.size(40.dp, 44.dp)) {
                                Icon(Icons.Outlined.ChevronRight, stringResource(R.string.next_best_endpoint), Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth()) {
                Text(endpoint.endpoint, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleLarge)
                Text(listOf(endpoint.node, endpoint.nodeLocation).filter(String::isNotBlank).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EndpointMetric(stringResource(R.string.endpoint_ping), formatLatency(endpoint.endpointPingMs))
                EndpointMetric(stringResource(R.string.loss), formatPercent(endpoint.lossPercent, endpoint.tunnelPingMs > 0))
                EndpointMetric(stringResource(R.string.speed), formatSpeed(endpoint.speedMbps))
                if (showTelegram) EndpointMetric(stringResource(R.string.telegram), endpoint.telegramLabel())
            }
        }
    }
}

@Composable
internal fun ConfigSplitButton(format: String, enabled: Boolean, download: () -> Unit, choose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(shape = RoundedCornerShape(24.dp),
            color = if (enabled) colors.primary else colors.onSurface.copy(alpha = .12f),
            contentColor = if (enabled) colors.onPrimary else colors.onSurface.copy(alpha = .38f)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = download)
                    .heightIn(min = 54.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Outlined.Download, null, Modifier.size(22.dp))
                    Text(stringResource(R.string.download_configuration), Modifier.padding(start = 9.dp),
                        style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                }
                VerticalDivider(Modifier.height(28.dp), color = colors.onPrimary.copy(alpha = .6f))
                Box(Modifier.width(60.dp).heightIn(min = 54.dp).clickable(enabled = enabled,
                    role = androidx.compose.ui.semantics.Role.Button, onClick = choose), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.ExpandMore, stringResource(R.string.configuration_format), Modifier.size(20.dp))
                }
            }
        }
        val name = when (format) {
            "amneziawg" -> "AmneziaWG"
            "wireguard" -> "WireGuard"
            "usque" -> "usque"
            AMNEZIA_VPN_FORMAT -> "AmneziaVPN"
            "xray", "xray-masque" -> "Xray"
            "xray-3x-ui" -> "3x-ui"
            "sing-box" -> "sing-box"
            else -> "Mihomo"
        }
        val extension = configExtension(format)
        Text("$name · .$extension", Modifier.padding(start = 5.dp), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

@Composable
internal fun ResultRow(
    endpoint: ReportEndpoint, bestBy: String,
    titleOverride: String? = null, showTelegram: Boolean = false, onClick: () -> Unit
) {
    val color = when {
        !endpoint.working -> MaterialTheme.colorScheme.error
        !endpoint.durable -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        onClick = onClick, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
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
            if (showTelegram) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(endpoint.telegramLabel(), style = MaterialTheme.typography.labelMedium)
                    Text(formatLatency(endpoint.rankingPing), style = MaterialTheme.typography.labelSmall)
                }
            } else {
                val metric = if (bestBy == "speed") formatSpeed(endpoint.speedMbps) else formatLatency(endpoint.endpointPingMs)
                Text(metric, style = MaterialTheme.typography.labelMedium)
            }
            Icon(Icons.Outlined.ChevronRight, null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun EndpointDetails(endpoint: ReportEndpoint, columns: List<ReportColumn>, format: String, enabled: Boolean, download: () -> Unit, choose: () -> Unit) {
    val context = LocalContext.current
    val copy = stringResource(R.string.report_endpoint)
    val working = stringResource(R.string.status_working)
    val torn = stringResource(R.string.status_torn_down)
    val failed = stringResource(R.string.status_failed)
    val metrics = listOf(ReportColumn.EndpointPing, ReportColumn.TunnelPing, ReportColumn.Loss, ReportColumn.Speed,
        ReportColumn.Telegram, ReportColumn.Region, ReportColumn.Node, ReportColumn.NodeLocation, ReportColumn.Status).filter(columns::contains)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        item {
            GroupTitle(stringResource(R.string.scan_general))
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SelectionContainer(Modifier.weight(1f)) { Text(endpoint.endpoint, style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Monospace) }
                        IconButton(onClick = { context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(copy, endpoint.endpoint)) }) {
                            Icon(Icons.Outlined.ContentCopy, stringResource(R.string.copy), Modifier.size(20.dp))
                        }
                    }
                    val node = listOf(endpoint.node, endpoint.nodeLocation).filter(String::isNotBlank).joinToString(" · ")
                    if (node.isNotEmpty()) {
                        Text(withFlag(endpoint.country, node), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text(if (!endpoint.working) failed else if (endpoint.durable) working else torn,
                            color = if (!endpoint.working) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (endpoint.working && endpoint.durable) {
                Spacer(Modifier.height(12.dp))
                ConfigSplitButton(format, enabled, download, choose)
            }
            Spacer(Modifier.height(16.dp))
        }
        items(metrics, key = { it.name }) { col ->
            if (col == ReportColumn.Telegram && endpoint.hasTelegramResult) {
                TelegramDetailsRow(endpoint)
                return@items
            }
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(col.label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(reportImageValue(endpoint, col, working, torn, failed), Modifier.weight(1f), textAlign = TextAlign.End)
                }
            }
        }
    }
}

@Composable
private fun TelegramDetailsRow(endpoint: ReportEndpoint) {
    var expanded by rememberSaveable(endpoint.endpoint) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainerLow, shape = RoundedCornerShape(12.dp)) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { expanded = !expanded }
                    .semantics {
                        if (expanded) collapse { expanded = false; true }
                        else expand { expanded = true; true }
                    }
                    .heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.telegram), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant)
                Text(endpoint.telegramLabel(), style = MaterialTheme.typography.bodyMedium)
                Icon(Icons.Outlined.ExpandMore, null, Modifier.size(20.dp).rotate(if (expanded) 180f else 0f))
            }
            if (expanded) {
                val replies = endpoint.telegramDcReplies
                if (replies == null) {
                    Text(stringResource(R.string.telegram_dc_details_unavailable),
                        Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                } else {
                    replies.forEachIndexed { index, replied ->
                        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.telegram_dc_number, index + 1), Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium)
                            Text(stringResource(if (replied) R.string.telegram_dc_responded else R.string.telegram_dc_no_response),
                                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DetailedReportTable(
    rows: List<ReportEndpoint>, columns: List<ReportColumn>, sortColumn: ReportColumn?, direction: ReportSortDirection,
    onSort: (ReportColumn) -> Unit, onRow: (ReportEndpoint) -> Unit,
    modifier: Modifier
) {
    val panels = remember(columns) {
        listOf(
            listOf(ReportColumn.EndpointPing, ReportColumn.TunnelPing),
            listOf(ReportColumn.Loss, ReportColumn.Speed),
            listOf(ReportColumn.Node, ReportColumn.Region),
            listOf(ReportColumn.NodeLocation, ReportColumn.Telegram),
            listOf(ReportColumn.Status, ReportColumn.Node)
        ).map { group -> group.filter(columns::contains) }.filter { it.isNotEmpty() }
    }
    val pager = rememberPagerState(pageCount = { panels.size })
    val scope = rememberCoroutineScope()
    val working = stringResource(R.string.status_working)
    val torn = stringResource(R.string.status_torn_down)
    val failed = stringResource(R.string.status_failed)
    val colors = MaterialTheme.colorScheme
    if (panels.isEmpty()) return
    val currentPage = pager.currentPage.coerceIn(panels.indices)
    Column(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
            GroupTitle(stringResource(R.string.report_section))
            Surface(color = colors.primaryContainer, shape = RoundedCornerShape(22.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    val previous = (currentPage - 1 + panels.size) % panels.size
                    val next = (currentPage + 1) % panels.size
                    IconButton(onClick = { scope.launch { pager.animateScrollToPage(previous) } }, enabled = panels.size > 1,
                        modifier = Modifier.testTag("report.table.previous")) {
                        Icon(Icons.Outlined.ChevronLeft, stringResource(panels[previous].first().label), tint = colors.primary)
                    }
                    Text("${currentPage + 1} / ${panels.size}", style = MaterialTheme.typography.titleSmall, color = colors.primary)
                    IconButton(onClick = { scope.launch { pager.animateScrollToPage(next) } }, enabled = panels.size > 1,
                        modifier = Modifier.testTag("report.table.next")) {
                        Icon(Icons.Outlined.ChevronRight, stringResource(panels[next].first().label), tint = colors.primary)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth().testTag("report.table.pages")) { page ->
            val visible = listOf(ReportColumn.Endpoint) + panels[page]
            val pageSemantics = if (page == currentPage) Modifier else Modifier.clearAndSetSemantics { }
            Box(Modifier.fillMaxSize().then(pageSemantics)) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item {
                        Surface(color = colors.surfaceContainer, shape = RoundedCornerShape(12.dp)) {
                            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                                visible.forEach { col ->
                                    Row(Modifier.weight(if (col == ReportColumn.Endpoint) 1.65f else 1f)
                                        .clickable { onSort(col) }.heightIn(min = 48.dp).padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Text(stringResource(col.label), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                                            color = colors.onSurfaceVariant)
                                        val active = sortColumn == col
                                        val ascending = direction == ReportSortDirection.Ascending
                                        Icon(if (!active) Icons.Outlined.SwapVert else if (ascending) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                                            if (active) stringResource(if (ascending) R.string.sorted_ascending else R.string.sorted_descending) else null,
                                            Modifier.size(14.dp), tint = if (active) colors.primary else colors.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    items(rows) { endpoint ->
                        Surface(onClick = { onRow(endpoint) }, color = colors.surfaceContainerLow, shape = RoundedCornerShape(9.dp)) {
                            Row(Modifier.fillMaxWidth().heightIn(min = 59.dp), verticalAlignment = Alignment.CenterVertically) {
                                visible.forEach { col ->
                                    Text(reportImageValue(endpoint, col, working, torn, failed),
                                        Modifier.weight(if (col == ReportColumn.Endpoint) 1.65f else 1f).padding(horizontal = 8.dp, vertical = 6.dp),
                                        fontFamily = if (col == ReportColumn.Endpoint) FontFamily.Monospace else FontFamily.Default,
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlainReport(result: Result<TextDocument>?, enabled: Boolean) {
    val document = result?.getOrNull()
    Box(Modifier.fillMaxSize()) {
        when {
            !enabled -> Text(stringResource(R.string.active_operation), Modifier.align(Alignment.Center))
            document != null -> Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)) {
                GroupTitle(stringResource(R.string.report_section))
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Description, null, tint = MaterialTheme.colorScheme.primary)
                            Text(document.fileName, style = MaterialTheme.typography.titleMedium)
                        }
                        SelectionContainer {
                            Text(document.content, Modifier.horizontalScroll(rememberScrollState()), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            result == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            else -> Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)) {
                OperationErrorCard(result.exceptionOrNull().appIssue(AppIssue.REPORT_MISSING))
            }
        }
    }
}

internal fun bestEndpointsByNode(
    results: List<ReportEndpoint>,
    bestBy: String = "ping",
    sweepPorts: String = "",
    checkTelegram: Boolean = false
): List<ReportEndpoint> {
    val ranking = if (checkTelegram) telegramRanking else endpointRanking(bestBy)
    return results
        .asSequence()
        .filter { it.working && it.durable && it.endpoint.isNotBlank() }
        .filter { !checkTelegram || (it.telegramDcCount ?: 0) > 0 }
        .groupBy { if (sweepPorts.isNotEmpty()) it.endpoint else it.node.ifBlank { "-" } }
        .values
        .map { group -> group.minWith(ranking) }
        .sortedWith(ranking)
}

private val ReportEndpoint.hasTelegramResult get() = telegramDcCount != null || telegram != null
private val ReportEndpoint.rankingPing get() = tunnelPingMs.takeIf { it > 0 } ?: endpointPingMs

private val reportPingOrder = compareBy<ReportEndpoint> {
    if (it.rankingPing > 0) Math.round(it.rankingPing * 10) else Long.MAX_VALUE
}.thenBy { it.endpointPingMs.takeIf { ping -> ping > 0 } ?: Double.POSITIVE_INFINITY }

internal val telegramRanking = compareBy<ReportEndpoint> { !it.working || !it.durable }
    .thenByDescending { it.telegramDcCount ?: -1 }
    .then(reportPingOrder)
    .thenBy { it.lossPercent }
    .thenByDescending { it.speedMbps }
    .thenBy { it.endpoint }

private fun endpointRanking(bestBy: String) = compareBy<ReportEndpoint> { !it.working || !it.durable }
    .thenComparator { a, b -> compareBestEndpoints(a, b, bestBy) }

private fun compareBestEndpoints(first: ReportEndpoint, second: ReportEndpoint, bestBy: String): Int {
    if (bestBy == "speed") {
        val speed = second.speedMbps.compareTo(first.speedMbps)
        if (speed != 0) return speed
    }
    val loss = first.lossPercent.compareTo(second.lossPercent)
    if (loss != 0) return loss
    val ping = reportPingOrder.compare(first, second)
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
    checkTelegram: Boolean = results.any { it.hasTelegramResult }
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
        ReportColumn.Speed, ReportColumn.Telegram -> ReportSortDirection.Descending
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
    ReportColumn.Telegram -> telegramDcCount != null
    ReportColumn.Status, ReportColumn.Endpoint -> true
    ReportColumn.EndpointPing -> endpointPingMs > 0
    ReportColumn.TunnelPing, ReportColumn.Loss -> tunnelPingMs > 0
    ReportColumn.Region -> region.isNotBlank()
    ReportColumn.Node -> node.isNotBlank()
    ReportColumn.NodeLocation -> country.isNotBlank() || nodeLocation.isNotBlank()
    ReportColumn.Speed -> speedMbps > 0
}

private fun ReportEndpoint.compareColumn(other: ReportEndpoint, column: ReportColumn): Int = when (column) {
    ReportColumn.Telegram -> compareValues(telegramDcCount, other.telegramDcCount)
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
            val telegramCount = it.telegramDcCount()
            val dcReplies = it.telegramDcReplies(telegramCount)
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
                telegram = it.opt("telegram") as? Boolean,
                telegramDcCount = telegramCount ?: dcReplies?.count { replied -> replied },
                telegramDcReplies = dcReplies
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
    failedLabel: String
): String = when (column) {
    ReportColumn.Telegram -> result.telegramLabel()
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

internal fun ReportEndpoint.telegramLabel(): String = when {
    telegramDcCount != null -> "$telegramDcCount / 5"
    telegram == false -> "< 5 / 5"
    else -> "-"
}
