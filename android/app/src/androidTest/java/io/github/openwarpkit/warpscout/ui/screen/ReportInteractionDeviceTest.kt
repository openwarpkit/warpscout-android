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
