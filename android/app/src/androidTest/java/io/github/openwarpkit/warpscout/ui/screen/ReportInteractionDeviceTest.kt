package io.github.openwarpkit.warpscout.ui.screen

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHasClickAction
import io.github.openwarpkit.warpscout.core.CoreBridge
import io.github.openwarpkit.warpscout.core.parseStoredScanOptions
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.ui.theme.WarpScoutTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReportInteractionDeviceTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var context: Context

    @Test
    fun tappingTelegramInAddressDetailsShowsEachDcReplyAndCollapsesAgain() {
        val rows = parseReport("""{"results":[
            {"endpoint":"new","telegramDcCount":2,"telegramDcReplies":[false,true,false,false,true]},
            {"endpoint":"old","telegramDcCount":2}, {"endpoint":"unchecked"}
        ]}""")
        val selected = mutableStateOf(rows.first())
        compose.setContent {
            context = LocalContext.current
            WarpScoutTheme(dynamicColor = false) {
                EndpointDetails(selected.value, listOf(ReportColumn.Telegram), "wireguard", true, {}, {})
            }
        }
        val header = compose.onNodeWithText(context.getString(R.string.telegram))
        fun dc(id: Int) = context.getString(R.string.telegram_dc_number, id)
        compose.onNodeWithText(dc(1)).assertDoesNotExist()
        header.performClick()
        for (id in 1..5) {
            val status = if (id == 2 || id == 5) R.string.telegram_dc_responded else R.string.telegram_dc_no_response
            compose.onNode(hasText(dc(id)) and hasText(context.getString(status))).performScrollTo().assertIsDisplayed()
        }
        header.performScrollTo().performClick()
        compose.onNodeWithText(dc(1)).assertDoesNotExist()
        compose.runOnIdle { selected.value = rows[1] }
        header.performClick()
        compose.onNodeWithText(context.getString(R.string.telegram_dc_details_unavailable)).assertIsDisplayed()
        compose.onNodeWithText(dc(1)).assertDoesNotExist()
        compose.runOnIdle { selected.value = rows[2] }
        header.assertHasNoClickAction()
    }

    @Test
    fun keepsIndividualDcRepliesAndOnlyInfersUnambiguousHistoricalResults() {
        val rows = parseReport("""{"results":[
            {"telegramDcCount":2,"telegramDcReplies":[false,true,false,false,true]},
            {"telegramDcCount":0}, {"telegram":true}, {"telegramDcCount":3}, {"telegram":false}, {}
        ]}""")
        assertEquals(listOf(false, true, false, false, true), rows[0].telegramDcReplies)
        assertEquals(List(5) { false }, rows[1].telegramDcReplies)
        assertEquals(List(5) { true }, rows[2].telegramDcReplies)
        assertTrue(rows.drop(3).all { it.telegramDcReplies == null })
    }

    @Test
    fun addressRowShowsTelegramCountAboveLatencyOnlyForCheckedScans() {
        val endpoint = ReportEndpoint("192.0.2.1:2408", "", "", "", "", 38.0, 25.0, 0.0, 0.0,
            working = true, durable = true, telegramDcCount = 4)
        val checked = mutableStateOf(true)
        compose.setContent {
            WarpScoutTheme(dynamicColor = false) {
                ResultRow(endpoint, "ping", showTelegram = checked.value) {}
            }
        }
        val count = compose.onNodeWithText("4 / 5", useUnmergedTree = true)
        val latency = compose.onNodeWithText(formatLatency(25.0), useUnmergedTree = true)
        assertTrue(count.assertIsDisplayed().fetchSemanticsNode().boundsInRoot.bottom <=
            latency.assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top)
        compose.runOnIdle { checked.value = false }
        count.assertDoesNotExist()
        compose.onNodeWithText(formatLatency(38.0)).assertIsDisplayed()
    }

    @Test
    fun telegramTableShowsCurrentAndHistoricalResultsAndOpensTheSelectedAddress() {
        val results = parseReport("""{"results":[
            {"endpoint":"partial","working":true,"durable":true,"telegram":false,"telegramDcCount":4},
            {"endpoint":"zero","working":true,"durable":true,"telegram":false,"telegramDcCount":0},
            {"endpoint":"old-full","working":true,"durable":true,"telegram":true},
            {"endpoint":"old-partial","working":true,"durable":true,"telegram":false},
            {"endpoint":"unchecked","working":true,"durable":true}
        ]}""")
        val rows = results.sortedWith(telegramRanking)
        assertEquals(listOf("5 / 5", "4 / 5", "0 / 5", "< 5 / 5", "-"), rows.map { it.telegramLabel() })
        assertEquals("old-full", bestEndpointsByNode(results, checkTelegram = true).single().endpoint)
        var picked: ReportEndpoint? = null
        compose.setContent {
            WarpScoutTheme(dynamicColor = false) {
                DetailedReportTable(rows, listOf(ReportColumn.Endpoint, ReportColumn.Telegram),
                    null, ReportSortDirection.Descending, {}, { picked = it }, Modifier.fillMaxSize())
            }
        }
        compose.onNodeWithText("4 / 5").performClick()
        compose.runOnIdle { assertEquals("partial", picked?.endpoint) }
    }

    @Test
    fun overflowShowsSevenActionsAndCancelDismissesWithoutAnAction() {
        var selected: Int? = null
        compose.setContent {
            context = LocalContext.current
            var open by remember { mutableStateOf(true) }
            WarpScoutTheme(dynamicColor = false) {
                if (open) ReportMenuDialog(false, true, true, {}, { open = false }) { selected = it }
            }
        }
        compose.onNode(isDialog()).assertIsDisplayed()
        listOf(R.string.show_report_table, R.string.scan_settings, R.string.plain_report, R.string.share_txt,
            R.string.export_report_json, R.string.save_report_image, R.string.share_report_image).forEach { label ->
            compose.onNodeWithText(context.getString(label)).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText(context.getString(R.string.cancel)).performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.runOnIdle { assertEquals(null, selected) }
    }

    @Test
    fun tablePagesSwipeAndWrapToggleEmptyColumnsAndSort() {
        val endpoint = ReportEndpoint("192.0.2.1:2408", "", "", "", "", 34.0, 0.0, 0.0, 0.0, true, true)
        val other = endpoint.copy(endpoint = "192.0.2.2:2408", endpointPingMs = 62.0)
        val results = listOf(other, endpoint)
        var picked: ReportEndpoint? = null
        compose.setContent {
            context = LocalContext.current
            var hideEmpty by remember { mutableStateOf(true) }
            var sort by remember { mutableStateOf<ReportSort?>(null) }
            WarpScoutTheme(dynamicColor = false) {
                var menu by remember { mutableStateOf(false) }
                Column {
                    TextButton(onClick = { menu = true }, modifier = Modifier.testTag("report.menu")) { Text(context.getString(R.string.report_section)) }
                    DetailedReportTable(
                        rows = sortReportResults(results, sort), columns = visibleReportColumns(results, hideEmpty),
                        sortColumn = sort?.column, direction = sort?.direction ?: ReportSortDirection.Ascending,
                        onSort = { sort = nextReportSort(sort, it) }, onRow = { picked = it }, modifier = Modifier.fillMaxSize()
                    )
                }
                if (menu) ReportMenuDialog(true, true, hideEmpty, { hideEmpty = !hideEmpty }, { menu = false }) {}
            }
        }
        assertVisiblePage("1 / 2", endpoint.endpoint)
        compose.onNodeWithText(context.getString(R.string.endpoint_ping)).performClick()
        compose.onNodeWithContentDescription(context.getString(R.string.sorted_descending)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.endpoint_ping)).performClick()
        compose.onNodeWithContentDescription(context.getString(R.string.sorted_ascending)).assertIsDisplayed()
        compose.onNodeWithTag("report.table.pages").performTouchInput { swipeLeft() }
        assertVisiblePage("2 / 2", endpoint.endpoint)
        compose.onNodeWithTag("report.table.next").performClick()
        assertVisiblePage("1 / 2", endpoint.endpoint)
        compose.onNodeWithTag("report.menu").performClick()
        compose.onNodeWithText(context.getString(R.string.hide_empty_columns)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.cancel)).performClick()
        assertVisiblePage("1 / 5", endpoint.endpoint)
        compose.onNodeWithTag("report.table.previous").performClick()
        assertVisiblePage("5 / 5", endpoint.endpoint)
        compose.onNodeWithText(endpoint.endpoint).performClick()
        compose.runOnIdle { assertEquals(endpoint, picked) }
    }

    @Test
    fun savedI1AndNetworkParametersCopyFullValuesInRtl() {
        val generated = CoreBridge().generateI1("example.org")
        assertTrue(generated.length > 40)
        val rawI1 = "  \n$generated\t "
        val saved = JSONObject()
            .put("protocol", "awg")
            .put("awgI1", rawI1)
            .put("awgJunkCount", 11).put("awgJunkMin", 51).put("awgJunkMax", 202)
            .put("mtu", 1376)
            .put("dns", JSONArray(listOf("192.0.2.53", "2001:db8::53", "198.51.100.53")))
            .toString()
        val rows = scanSettings("standard", "awg", parseStoredScanOptions(saved)).filter {
            it.id in setOf(ScanSettingId.AWGParameters, ScanSettingId.AWGI1, ScanSettingId.MTU, ScanSettingId.DNS)
        }
        compose.setContent {
            context = LocalContext.current
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WarpScoutTheme(dynamicColor = false) {
                    val display = rows.map { displayScanSetting(it) }
                    Column {
                        rows.forEachIndexed { index, setting ->
                            ReportSettingRow(setting, display[index], index == 0, index == rows.lastIndex)
                        }
                        ReportSettingsActionBar(context.getString(R.string.scan_settings), display, true, {}, {})
                    }
                }
            }
        }
        compose.onNodeWithText(generated.take(20) + "\u2026" + generated.takeLast(19)).assertIsDisplayed()
        for ((label, expected) in listOf(
            R.string.awg_i1 to rawI1,
            R.string.awg_parameters to "Jc = 11\nJmin = 51\nJmax = 202",
            R.string.mtu to "1376",
            R.string.dns to "192.0.2.53, 2001:db8::53, 198.51.100.53"
        )) {
            compose.onNodeWithText(context.getString(label)).assertHasClickAction().performClick()
            compose.runOnIdle { assertEquals(expected, clipboardText()) }
        }
        compose.onNodeWithContentDescription(context.getString(R.string.copy_scan_settings)).performClick()
        compose.runOnIdle {
            assertEquals(
                listOf(context.getString(R.string.scan_settings),
                    context.getString(R.string.awg_parameters) + ": Jc=11  Jmin=51  Jmax=202",
                    context.getString(R.string.awg_i1) + ": " + rawI1,
                    context.getString(R.string.mtu) + ": 1376",
                    context.getString(R.string.dns) + ": 192.0.2.53, 2001:db8::53, 198.51.100.53"
                ).joinToString("\n"), clipboardText()
            )
        }
    }

    @Test
    fun implicitMtuDnsAndI1HaveNoCopyAction() {
        val rows = scanSettings("standard", "awg", parseStoredScanOptions("{}")).filter {
            it.id in setOf(ScanSettingId.MTU, ScanSettingId.DNS, ScanSettingId.AWGI1)
        }
        compose.setContent {
            context = LocalContext.current
            WarpScoutTheme(dynamicColor = false) {
                Column {
                    rows.forEachIndexed { i, setting ->
                        ReportSettingRow(setting, displayScanSetting(setting), i == 0, i == rows.lastIndex)
                    }
                }
            }
        }
        for (setting in rows) {
            compose.onNodeWithText(context.getString(setting.id.label)).assertHasNoClickAction()
        }
        compose.onAllNodesWithText(context.getString(R.string.setting_default)).assertCountEquals(3)
    }

    private fun clipboardText() = context.getSystemService(ClipboardManager::class.java)
        .primaryClip?.getItemAt(0)?.text?.toString()

    private fun assertVisiblePage(counter: String, address: String) {
        compose.waitForIdle()
        compose.onNodeWithText(counter).assertIsDisplayed()
        for (arrow in listOf("report.table.previous", "report.table.next")) {
            compose.onAllNodesWithTag(arrow).assertCountEquals(1)
            compose.onNodeWithTag(arrow).assertIsDisplayed()
        }
        compose.onAllNodesWithText(address).assertCountEquals(1)
        compose.onNodeWithText(address).assertIsDisplayed()
    }
}
