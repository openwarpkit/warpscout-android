package io.github.openwarpkit.warpscout.ui.screen

import android.Manifest
import android.os.Build
import androidx.activity.compose.setContent
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.BeforeClass
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import io.github.openwarpkit.warpscout.MainActivity
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.data.SettingsStore
import io.github.openwarpkit.warpscout.ui.AppViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class SettingsAndScanDeviceTest {
    companion object {
        @BeforeClass
        @JvmStatic
        fun allowNotificationPromptBeforeActivityLaunch() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val instrumentation = InstrumentationRegistry.getInstrumentation()
                instrumentation.uiAutomation.grantRuntimePermission(
                    instrumentation.targetContext.packageName,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun text(id: Int) = compose.onNodeWithText(compose.activity.getString(id))
    private fun info(id: Int) = compose.onNodeWithContentDescription(compose.activity.getString(id))

    private fun tapSwitch(id: Int) {
        compose.onNode(isToggleable() and hasText(compose.activity.getString(id)))
            .performScrollTo()
            .performTouchInput { click(Offset(width * 0.08f, height * 0.5f)) }
    }

    @Test fun relayFieldFollowsSavedSetting() {
        val store = SettingsStore(compose.activity.applicationContext)
        val original = runBlocking { store.settings.first().relayEnabled }
        try {
            runBlocking { store.setRelayEnabled(true) }
            compose.runOnUiThread {
                val vm = ViewModelProvider(compose.activity)[AppViewModel::class.java]
                compose.activity.setContent { MaterialTheme { SettingsScreen(vm, {}, {}) } }
            }
            text(R.string.relay_url).assertExists()
            info(R.string.relay).assertDoesNotExist()
            info(R.string.dynamic_color).assertDoesNotExist()
            info(R.string.clear_app_data).assertDoesNotExist()
            text(R.string.relay).performScrollTo().performClick()
            compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty() }
            text(R.string.relay_url).assertDoesNotExist()
            text(R.string.relay).performClick()
            compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
            text(R.string.relay_url).assertExists()
            text(R.string.clear_app_data).performScrollTo().performClick()
            text(R.string.clear_data_confirm_message).assertExists()
            text(R.string.cancel).performClick()
        } finally {
            runBlocking { store.setRelayEnabled(original) }
        }
    }

    @Test fun manualI1AndInlineDescriptionsInDarkTheme() {
        compose.runOnUiThread {
            val vm = ViewModelProvider(compose.activity)[AppViewModel::class.java]
            compose.activity.setContent { MaterialTheme(colorScheme = darkColorScheme()) { ScanScreen(vm) } }
        }
        text(R.string.scan_description).assertExists()
        text(R.string.scan_connection).performClick()
        compose.onNodeWithText("AWG 3.1").assertExists()
        text(R.string.protocol).performClick()
        compose.onNodeWithText("AWG").performClick()
        compose.onNodeWithText("AWG").assertExists()
        text(R.string.awg_parameters).performClick()
        text(R.string.scan_auto_i1_hint).assertExists()
        info(R.string.awg_auto_i1).assertDoesNotExist()
        text(R.string.i1_domain).assertDoesNotExist()
        text(R.string.generate_i1).assertDoesNotExist()
        tapSwitch(R.string.awg_auto_i1)
        compose.onNode(isToggleable() and hasText(compose.activity.getString(R.string.awg_auto_i1))).assertIsOff()
        text(R.string.i1_domain).performScrollTo().performTextInput("example.org")
        text(R.string.generate_i1).assertExists()
        text(R.string.i1_domain).performTextClearance()
        text(R.string.generate_i1).assertDoesNotExist()
        tapSwitch(R.string.awg_auto_i1)
        text(R.string.i1_domain).assertDoesNotExist()
        info(R.string.navigate_up).performClick()
        info(R.string.navigate_up).performClick()
        text(R.string.scan_checks).performClick()
        info(R.string.check_telegram).assertDoesNotExist()
        text(R.string.check_telegram_description).assertExists()
    }

    @Test fun speedRankingLocksTheSwitchAndRestoresBothManualStates() {
        compose.runOnUiThread {
            val vm = ViewModelProvider(compose.activity)[AppViewModel::class.java]
            compose.activity.setContent { MaterialTheme { ScanScreen(vm) } }
        }
        text(R.string.scan_checks).performClick()
        val speed = compose.onNode(isToggleable() and hasText(compose.activity.getString(R.string.speed_test)))
        speed.assertIsEnabled().assertIsOff()
        text(R.string.best_by_speed).performScrollTo().performClick()
        speed.assertIsNotEnabled().assertIsOn()
        text(R.string.best_by_speed_notice).assertDoesNotExist()
        text(R.string.best_by_ping).performScrollTo().performClick()
        speed.assertIsEnabled().assertIsOff()
        tapSwitch(R.string.speed_test)
        text(R.string.best_by_speed).performScrollTo().performClick()
        speed.assertIsNotEnabled().assertIsOn()
        text(R.string.best_by_ping).performScrollTo().performClick()
        speed.assertIsEnabled().assertIsOn()
    }

    @Test fun nestedFieldsFollowTheirSwitchOnTheAdvancedScreen() {
        compose.runOnUiThread {
            val vm = ViewModelProvider(compose.activity)[AppViewModel::class.java]
            compose.activity.setContent { MaterialTheme { ScanScreen(vm) } }
        }
        text(R.string.scan_connection).performClick()
        text(R.string.expert_mode).performScrollTo().performClick()
        text(R.string.scan_nested_hint).assertExists()
        text(R.string.through_endpoint).assertIsNotEnabled()
        text(R.string.inner_protocol).assertIsNotEnabled()
        tapSwitch(R.string.warp_in_warp)
        text(R.string.through_endpoint).performScrollTo().performTextInput("192.0.2.1:2408")
        text(R.string.inner_protocol).performScrollTo().performClick()
        compose.onNodeWithText("AWG 3.1").performClick()
        tapSwitch(R.string.warp_in_warp)
        text(R.string.through_endpoint).assertIsNotEnabled()
        text(R.string.inner_protocol).assertIsNotEnabled()
        tapSwitch(R.string.warp_in_warp)
        compose.onNodeWithText("192.0.2.1:2408").assertExists()
        compose.onNodeWithText("AWG 3.1").assertExists()
    }
}
