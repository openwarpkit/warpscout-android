package io.github.openwarpkit.warpscout.ui.screen

import io.github.openwarpkit.warpscout.core.AppIssue
import io.github.openwarpkit.warpscout.ui.components.OperationErrorCard

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.core.DEFAULT_SCAN_PROTOCOL
import io.github.openwarpkit.warpscout.core.ExpertScanOptions
import io.github.openwarpkit.warpscout.core.OperationRequest
import io.github.openwarpkit.warpscout.core.ScanPreset
import io.github.openwarpkit.warpscout.core.isAwgProtocol
import io.github.openwarpkit.warpscout.core.resolveScanOptions
import io.github.openwarpkit.warpscout.core.tunnelProtocols
import io.github.openwarpkit.warpscout.ui.AppViewModel
import io.github.openwarpkit.warpscout.ui.components.IconTone
import io.github.openwarpkit.warpscout.ui.components.LocalNavigationOverlayHeight
import io.github.openwarpkit.warpscout.ui.components.RedesignScaffold
import org.json.JSONArray
import org.json.JSONObject

private enum class ScanPage(@StringRes val title: Int) {
    Home(R.string.nav_scan),
    Connection(R.string.scan_connection),
    Advanced(R.string.expert_mode),
    Awg(R.string.awg_parameters),
    Checks(R.string.scan_checks),
    Filters(R.string.scan_filters);

    val parent: ScanPage get() = when (this) {
        Awg, Advanced -> Connection
        else -> Home
    }
}

@Composable
fun ScanScreen(
    viewModel: AppViewModel,
    onStartActionChanged: ((() -> Unit)?) -> Unit = {},
    onDetailChanged: (Boolean) -> Unit = {}
) {
    val operation by viewModel.operation.collectAsStateWithLifecycle()
    val toolProfile by viewModel.toolScanProfile.collectAsStateWithLifecycle()
    val historyProfile by viewModel.historyScanProfile.collectAsStateWithLifecycle()
    var preset by rememberSaveable { mutableStateOf(ScanPreset.Standard) }
    var page by rememberSaveable { mutableStateOf(ScanPage.Home) }
    val notifyDetail by rememberUpdatedState(onDetailChanged)
    LaunchedEffect(page) { notifyDetail(page != ScanPage.Home) }
    DisposableEffect(Unit) { onDispose { notifyDetail(false) } }
    var protocol by rememberSaveable { mutableStateOf(DEFAULT_SCAN_PROTOCOL) }
    var ipv6 by rememberSaveable { mutableStateOf(false) }
    var port by rememberSaveable { mutableStateOf("0") }
    var timeout by rememberSaveable { mutableStateOf("2") }
    var jobs by rememberSaveable { mutableStateOf("10") }
    var target by rememberSaveable { mutableStateOf("") }
    var tunnelPings by rememberSaveable { mutableStateOf("0") }
    var junkCount by rememberSaveable { mutableStateOf("0") }
    var junkMin by rememberSaveable { mutableStateOf("0") }
    var junkMax by rememberSaveable { mutableStateOf("0") }
    var i1 by rememberSaveable { mutableStateOf("") }
    var autoI1 by rememberSaveable { mutableStateOf(true) }
    var i1Domain by rememberSaveable { mutableStateOf("") }
    var i1GenerationFailed by rememberSaveable { mutableStateOf(false) }
    var masqueSni by rememberSaveable { mutableStateOf("") }
    var masqueAttempts by rememberSaveable { mutableStateOf("3") }
    var nodes by rememberSaveable { mutableStateOf("") }
    var countries by rememberSaveable { mutableStateOf("") }
    var mtu by rememberSaveable { mutableStateOf("0") }
    var dns by rememberSaveable { mutableStateOf("") }
    var speedTest by rememberSaveable { mutableStateOf(false) }
    var checkTelegram by rememberSaveable { mutableStateOf(false) }
    var bestBy by rememberSaveable { mutableStateOf("ping") }
    var sweepPorts by rememberSaveable { mutableStateOf("") }
    var pingTarget by rememberSaveable { mutableStateOf("") }
    var nested by rememberSaveable { mutableStateOf(false) }
    var through by rememberSaveable { mutableStateOf("") }
    var innerProtocol by rememberSaveable { mutableStateOf("wg") }

    LaunchedEffect(toolProfile) {
        val profile = toolProfile ?: return@LaunchedEffect
        page = ScanPage.Home
        protocol = profile.protocol
        if (profile.protocol == "awg") {
            junkCount = profile.junkCount.toString()
            junkMin = profile.junkMin.toString()
            junkMax = profile.junkMax.toString()
            i1 = profile.i1
            autoI1 = false
        } else if (profile.protocol.startsWith("masque")) {
            masqueSni = profile.sni
            masqueAttempts = profile.attempts.coerceAtLeast(1).toString()
        }
        viewModel.consumeToolScanProfile(profile)
    }

    LaunchedEffect(historyProfile) {
        val profile = historyProfile ?: return@LaunchedEffect
        val selected = profile.expert
        preset = profile.preset
        page = ScanPage.Home
        protocol = selected.protocol
        innerProtocol = selected.innerProtocol
        ipv6 = selected.ipv6
        port = selected.port.toString()
        timeout = selected.timeoutSec.toString()
        jobs = selected.jobs.toString()
        target = selected.customTarget
        tunnelPings = selected.tunnelPingCount.toString()
        junkCount = selected.awgJunkCount.toString()
        junkMin = selected.awgJunkMin.toString()
        junkMax = selected.awgJunkMax.toString()
        i1 = selected.awgI1
        autoI1 = selected.awgAutoI1
        masqueSni = selected.masqueSni
        masqueAttempts = selected.masqueAttempts.toString()
        nodes = selected.includeNodes.joinToString(", ")
        countries = selected.includeCountries.joinToString(", ")
        mtu = selected.mtu.toString()
        dns = selected.dns.joinToString(", ")
        speedTest = selected.speedTest
        checkTelegram = selected.checkTelegram
        bestBy = selected.bestBy
        sweepPorts = selected.sweepPorts
        pingTarget = selected.pingTarget
        through = selected.throughEndpoint
        nested = selected.throughEndpoint.isNotBlank()
        viewModel.consumeHistoryScanProfile(profile)
    }

    fun startScan() {
        val resolved = resolveScanOptions(
            preset = preset,
            expertEnabled = true,
            expert = ExpertScanOptions(
                protocol = protocol,
                innerProtocol = innerProtocol,
                ipv6 = ipv6,
                port = port.intOr(0),
                timeoutSec = timeout.intOr(2),
                jobs = jobs.intOr(10),
                customTarget = target.trim(),
                tunnelPingCount = tunnelPings.intOr(0),
                awgJunkCount = junkCount.intOr(0),
                awgJunkMin = junkMin.intOr(0),
                awgJunkMax = junkMax.intOr(0),
                awgI1 = i1.trim(),
                awgAutoI1 = autoI1,
                masqueSni = masqueSni.trim(),
                masqueAttempts = masqueAttempts.intOr(3),
                includeNodes = nodes.stringList(),
                includeCountries = countries.stringList(),
                mtu = mtu.intOr(0),
                dns = dns.stringList(),
                speedTest = speedTest,
                checkTelegram = checkTelegram,
                bestBy = bestBy,
                sweepPorts = sweepPorts,
                pingTarget = pingTarget.trim(),
                throughEndpoint = if (nested) through.trim() else ""
            )
        )
        val payload = JSONObject()
            .put("protocol", resolved.protocol)
            .put("innerProtocol", resolved.innerProtocol)
            .put("ipv6", resolved.ipv6)
            .put("port", resolved.port)
            .put("timeoutSec", resolved.timeoutSec)
            .put("jobs", resolved.jobs)
            .put("samplePerSubnet", resolved.samplePerSubnet)
            .put("full", resolved.full)
            .put("tunnelPingCount", resolved.tunnelPingCount)
            .put("customTarget", resolved.customTarget)
            .put("awgJunkCount", resolved.awgJunkCount)
            .put("awgJunkMin", resolved.awgJunkMin)
            .put("awgJunkMax", resolved.awgJunkMax)
            .put("awgI1", resolved.awgI1)
            .put("awgAutoI1", resolved.awgAutoI1)
            .put("masqueSni", resolved.masqueSni)
            .put("masqueAttempts", resolved.masqueAttempts)
            .put("includeNodes", JSONArray(resolved.includeNodes))
            .put("includeCountries", JSONArray(resolved.includeCountries))
            .put("mtu", resolved.mtu)
            .put("dns", JSONArray(resolved.dns))
            .put("speedTest", resolved.speedTest)
            .put("checkTelegram", resolved.checkTelegram)
            .put("bestBy", resolved.bestBy)
            .put("sweepPorts", resolved.sweepPorts)
            .put("pingTarget", resolved.pingTarget)
            .put("throughEndpoint", resolved.throughEndpoint)
            .toString()
        viewModel.start(OperationRequest("scan", payload, preset.id, resolved.protocol))
    }

    val currentStart by rememberUpdatedState {
        if (!viewModel.operation.value.running) startScan()
    }
    DisposableEffect(onStartActionChanged) {
        onStartActionChanged { currentStart() }
        onDispose { onStartActionChanged(null) }
    }
    val onBack: (() -> Unit)? = if (page == ScanPage.Home) null else ({ page = page.parent })
    BackHandler(enabled = onBack != null) { onBack?.invoke() }

    val protocols = tunnelProtocols.map { it.id to it.label }
    val protocolName = tunnelProtocols.firstOrNull { it.id == protocol }?.label ?: protocol
    val enabled = !operation.running

    key(page) {
        RedesignScaffold(title = stringResource(page.title), onBack = onBack) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = LocalNavigationOverlayHeight.current)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (page) {
                    ScanPage.Home -> {
                        Text(stringResource(R.string.scan_description), style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ScanHeading(R.string.scan_type)
                        ScanSegments(
                            listOf(stringResource(R.string.preset_standard), stringResource(R.string.preset_durable),
                                stringResource(R.string.preset_full)),
                            ScanPreset.entries.indexOf(preset), enabled
                        ) { preset = ScanPreset.entries[it] }
                        Text(stringResource(when (preset) {
                            ScanPreset.Standard -> R.string.preset_standard_description
                            ScanPreset.Durable -> R.string.preset_durable_description
                            ScanPreset.Full -> R.string.preset_full_description
                        }), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ScanHeading(R.string.scan_settings)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            ScanGroup(last = false) {
                                ScanRow(stringResource(R.string.scan_connection), "$protocolName · " + if (ipv6) "IPv6" else "IPv4",
                                    Icons.Outlined.Router, { page = ScanPage.Connection },
                                    iconTint = IconTone.Blue.tint, iconContainer = IconTone.Blue.container)
                            }
                            ScanGroup(first = false, last = false) {
                                val state = stringResource(if (checkTelegram) R.string.setting_enabled else R.string.setting_disabled)
                                ScanRow(stringResource(R.string.scan_checks), "Telegram · $state",
                                    Icons.Outlined.NetworkCheck, { page = ScanPage.Checks },
                                    iconTint = IconTone.Green.tint, iconContainer = IconTone.Green.container)
                            }
                            ScanGroup(first = false) {
                                val filters = listOf(target, nodes, countries).filter(String::isNotBlank).joinToString(" · ")
                                ScanRow(stringResource(R.string.scan_filters), filters.ifBlank { stringResource(R.string.setting_default) },
                                    Icons.Outlined.FilterAlt, { page = ScanPage.Filters },
                                    iconTint = IconTone.Violet.tint, iconContainer = IconTone.Violet.container)
                            }
                        }
                    }
                    ScanPage.Connection -> {
                        val masque = protocol.startsWith("masque")
                        ScanHeading(R.string.scan_general)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            ScanGroup(last = false) {
                                ScanChoice(R.string.protocol, protocols, protocol, Icons.Outlined.Layers, enabled) {
                                    protocol = it
                                    if (it.startsWith("masque")) sweepPorts = ""
                                }
                            }
                            ScanGroup(first = false, last = masque) {
                                ScanChoice(R.string.ip_family, listOf("4" to "IPv4", "6" to "IPv6"),
                                    if (ipv6) "6" else "4", Icons.Outlined.Language, enabled) { ipv6 = it == "6" }
                            }
                            if (!masque) ScanGroup(first = false) {
                                ScanChoice(
                                    R.string.port_scan_mode,
                                    listOf("" to stringResource(R.string.port_scan_first),
                                        "open" to stringResource(R.string.port_scan_open), "all" to stringResource(R.string.port_scan_all)),
                                    sweepPorts, Icons.Outlined.Router, enabled,
                                    when (sweepPorts) {
                                        "all" -> R.string.port_scan_all_notice
                                        "open" -> R.string.port_scan_open_notice
                                        else -> null
                                    }
                                ) {
                                    sweepPorts = it
                                    if (it.isNotEmpty()) port = "0"
                                }
                            }
                        }
                        ScanHeading(R.string.scan_settings)
                        val awg = protocol.isAwgProtocol() || (nested && innerProtocol.isAwgProtocol())
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (masque) ScanGroup(last = false) {
                                FieldStack {
                                    ScanField(stringResource(R.string.masque_sni), masqueSni, { masqueSni = it }, enabled = enabled, icon = Icons.Outlined.Language)
                                    ScanField(stringResource(R.string.masque_attempts), masqueAttempts, { masqueAttempts = it }, numeric = true, enabled = enabled)
                                }
                            }
                            if (awg) ScanGroup(first = !masque, last = false) {
                                ScanRow(stringResource(R.string.awg_parameters), "Jc · Jmin · Jmax · I1",
                                    Icons.Outlined.Shield, { page = ScanPage.Awg }, tonalIcon = false)
                            }
                            ScanGroup(first = !masque && !awg) {
                                ScanRow(stringResource(R.string.expert_mode), "MTU · DNS",
                                    Icons.Outlined.Settings, { page = ScanPage.Advanced }, tonalIcon = false)
                            }
                        }
                    }
                    ScanPage.Advanced -> {
                        ScanHeading(R.string.scan_general)
                        ScanGroup {
                            FieldStack {
                                if (sweepPorts.isEmpty()) ScanField(stringResource(R.string.port), port, { port = it }, true, enabled)
                                ScanField(stringResource(R.string.timeout), timeout, { timeout = it }, true, enabled)
                                ScanField(stringResource(R.string.jobs), jobs, { jobs = it }, true, enabled)
                                ScanField(stringResource(R.string.mtu), mtu, { mtu = it }, true, enabled)
                                ScanField(stringResource(R.string.dns), dns, { dns = it }, enabled = enabled, icon = Icons.Outlined.Dns)
                            }
                        }
                        ScanHeading(R.string.scan_connection)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            ScanGroup(last = false) {
                                ScanSwitch(R.string.warp_in_warp, nested, Icons.Outlined.Layers, R.string.scan_nested_hint, enabled) { nested = it }
                            }
                            ScanGroup(first = false, last = false) {
                                FieldStack {
                                    ScanField(stringResource(R.string.through_endpoint), through, { through = it },
                                        enabled = enabled && nested, icon = Icons.Outlined.Language)
                                }
                            }
                            ScanGroup(first = false) {
                                ScanChoice(
                                    R.string.inner_protocol, protocols.filter { (id, _) -> id == "wg" || id.isAwgProtocol() },
                                    innerProtocol, Icons.Outlined.Layers, enabled && nested
                                ) { innerProtocol = it }
                            }
                        }
                    }
                    ScanPage.Awg -> {
                        ScanHeading(R.string.scan_general)
                        ScanGroup {
                            ScanSwitch(R.string.awg_auto_i1, autoI1, Icons.Outlined.Shield, R.string.scan_auto_i1_hint, enabled) { autoI1 = it }
                        }
                        ScanHeading(R.string.scan_settings)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            val canGenerate = !autoI1 && i1Domain.isNotBlank()
                            ScanGroup(last = !canGenerate) {
                                FieldStack {
                                    ScanField("Jc", junkCount, { junkCount = it }, true, enabled)
                                    ScanField("Jmin", junkMin, { junkMin = it }, true, enabled)
                                    ScanField("Jmax", junkMax, { junkMax = it }, true, enabled)
                                    if (!autoI1) {
                                        ScanField("I1", i1, { i1 = it }, enabled = enabled, lines = 2)
                                        ScanField(
                                            stringResource(R.string.i1_domain), i1Domain,
                                            {
                                                i1Domain = it
                                                i1GenerationFailed = false
                                            },
                                            enabled = enabled, help = R.string.i1_domain_description, icon = Icons.Outlined.Language
                                        )
                                        if (i1GenerationFailed) OperationErrorCard(AppIssue.GENERATE_I1_FAILED)
                                    }
                                }
                            }
                            if (canGenerate) ScanGroup(first = false) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.generateI1(i1Domain.trim())
                                            .onSuccess {
                                                    i1 = it
                                                    i1GenerationFailed = false
                                                }
                                            .onFailure { i1GenerationFailed = true }
                                    },
                                    enabled = enabled,
                                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                                ) { Text(stringResource(R.string.generate_i1)) }
                            }
                        }
                    }
                    ScanPage.Checks -> {
                        val speedRequired = bestBy == "speed"
                        ScanHeading(R.string.scan_general)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            ScanGroup(last = false) {
                                ScanSwitch(R.string.check_telegram, checkTelegram, Icons.Outlined.ChatBubbleOutline, R.string.check_telegram_description, enabled) { checkTelegram = it }
                            }
                            ScanGroup(first = false) {
                                ScanSwitch(R.string.speed_test, speedRequired || speedTest, Icons.Outlined.Speed,
                                    R.string.speed_test_selection_notice, enabled && !speedRequired) { speedTest = it }
                            }
                        }
                        ScanHeading(R.string.best_endpoint_by)
                        ScanSegments(listOf(stringResource(R.string.best_by_ping), stringResource(R.string.best_by_speed)),
                            if (speedRequired) 1 else 0, enabled) { bestBy = if (it == 1) "speed" else "ping" }
                        ScanHeading(R.string.scan_connection)
                        ScanGroup {
                            FieldStack {
                                ScanField(stringResource(R.string.tunnel_pings),
                                    if (preset == ScanPreset.Durable) "10" else tunnelPings,
                                    { tunnelPings = it }, numeric = true, enabled = enabled && preset != ScanPreset.Durable)
                                ScanField(
                                    stringResource(R.string.ping_target), pingTarget, {
                                        pingTarget = it
                                        if (it.isNotBlank() && tunnelPings.intOr(0) <= 0) tunnelPings = "10"
                                    }, enabled = enabled, hint = stringResource(R.string.ping_target_description), icon = Icons.Outlined.GpsFixed
                                )
                            }
                        }
                    }
                    ScanPage.Filters -> {
                        ScanHeading(R.string.scan_general)
                        ScanGroup {
                            FieldStack {
                                ScanField(stringResource(R.string.custom_target), target, { target = it }, enabled = enabled, hint = stringResource(R.string.scan_target_hint), icon = Icons.Outlined.Language)
                                ScanField(stringResource(R.string.node_filters), nodes, { nodes = it }, enabled = enabled, hint = stringResource(R.string.scan_nodes_hint), icon = Icons.Outlined.AccountTree)
                                ScanField(stringResource(R.string.country_filters), countries, { countries = it }, enabled = enabled, hint = stringResource(R.string.scan_countries_hint), icon = Icons.Outlined.Flag)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun String.intOr(default: Int): Int = toIntOrNull() ?: default
private fun String.stringList(): List<String> = split(',').map(String::trim).filter(String::isNotEmpty)
