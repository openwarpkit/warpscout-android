package io.github.openwarpkit.warpscout.ui.screen

import android.content.Intent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.openwarpkit.warpscout.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AmneziaConfigActionsDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun savesWireGuardConfigurationsWithTheirConfExtension() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val formats = mapOf("wireguard" to "wg.conf", "amneziawg" to "awg.conf", "amneziavpn" to "av.vpn",
            "mihomo" to "mh.yaml", "usque" to "us.json", "xray" to "xr.json", "xray-masque" to "xr.json",
            "xray-3x-ui" to "xr.json", "sing-box" to "sb.json")
        for ((format, pattern) in formats) {
            val name = io.github.openwarpkit.warpscout.data.configFileName(format)
            val extension = pattern.substringAfter('.')
            val prefix = pattern.substringBefore('.')
            assertEquals(true, name.matches(Regex("""WARP${prefix}[0-9]{3}\.${extension}""")))
            val intent = CreateConfigFile.createIntent(context, name)
            assertEquals(Intent.ACTION_CREATE_DOCUMENT, intent.action)
            assertEquals(if (extension == "json") "application/json" else "application/octet-stream", intent.type)
            assertEquals(name, intent.getStringExtra(Intent.EXTRA_TITLE))
        }
    }

    @Test fun previewActionsRemainDistinctAndDownloadRequestsAVpnDocument() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val actions = mutableListOf<Int>()
        val name = "warpscout-42.vpn"
        compose.setContent {
            MaterialTheme {
                AmneziaConfigActions(
                    onCopy = { actions += R.string.copy },
                    onDownload = {
                        val intent = CreateConfigFile.createIntent(context, name)
                        assertEquals(Intent.ACTION_CREATE_DOCUMENT, intent.action)
                        assertEquals("application/octet-stream", intent.type)
                        assertEquals(name, intent.getStringExtra(Intent.EXTRA_TITLE))
                        actions += R.string.download
                    },
                    onOpen = { actions += R.string.open_in_amneziavpn }
                )
            }
        }
        val expected = listOf(R.string.copy, R.string.download, R.string.open_in_amneziavpn)
        expected.forEach { compose.onNodeWithText(context.getString(it)).assertIsDisplayed().performClick() }
        compose.runOnIdle { assertEquals(expected, actions) }
    }
}
