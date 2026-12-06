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
        for (format in listOf("wireguard", "amneziawg")) {
            val name = io.github.openwarpkit.warpscout.data.configFileName(42, format)
            val intent = CreateConfigFile.createIntent(context, name)
            assertEquals(Intent.ACTION_CREATE_DOCUMENT, intent.action)
            assertEquals("application/octet-stream", intent.type)
            assertEquals("warpscout-$format-42.conf", intent.getStringExtra(Intent.EXTRA_TITLE))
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
