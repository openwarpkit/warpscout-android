package io.github.openwarpkit.warpscout.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import io.github.openwarpkit.warpscout.MainActivity
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.ui.theme.WarpScoutTheme
import org.junit.BeforeClass
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MainNavigationDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    companion object {
        @BeforeClass @JvmStatic fun allowNotifications() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val instrumentation = InstrumentationRegistry.getInstrumentation()
                instrumentation.uiAutomation.grantRuntimePermission(
                    instrumentation.targetContext.packageName, Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    @Test fun tabsReturnOnlyAfterLeavingTheDetailHierarchy() {
        compose.runOnUiThread {
            val activity = compose.activity
            val viewModel = ViewModelProvider(activity)[AppViewModel::class.java]
            activity.setContent { WarpScoutTheme(dynamicColor = false) { MainNavigation(viewModel) } }
        }
        fun icon(id: Int) = compose.onNodeWithContentDescription(compose.activity.getString(id))
        fun open(id: Int) = compose.onNodeWithText(compose.activity.getString(id)).performScrollTo().performClick()
        val settingsTab = icon(R.string.nav_settings)
        settingsTab.assertIsDisplayed()
        open(R.string.scan_connection)
        settingsTab.assertDoesNotExist()
        open(R.string.expert_mode)
        settingsTab.assertDoesNotExist()
        icon(R.string.navigate_up).performClick()
        settingsTab.assertDoesNotExist()
        icon(R.string.navigate_up).performClick()
        settingsTab.assertIsDisplayed().performClick()
        open(R.string.about)
        settingsTab.assertDoesNotExist()
        icon(R.string.navigate_up).performClick()
        settingsTab.assertIsDisplayed()
    }

    @Test fun settingsScrollBehindFloatingTabsAndLastActionClearsThem() {
        compose.runOnUiThread {
            val activity = compose.activity
            val viewModel = ViewModelProvider(activity)[AppViewModel::class.java]
            activity.setContent {
                WarpScoutTheme(dynamicColor = false) {
                    Box(Modifier.fillMaxWidth().height(480.dp)) { MainNavigation(viewModel) }
                }
            }
        }
        val tab = compose.onNodeWithContentDescription(compose.activity.getString(R.string.nav_settings))
        tab.performClick()
        val lastLabel = compose.activity.getString(R.string.clear_app_data)
        val list = compose.onNode(hasScrollAction() and hasAnyDescendant(hasText(lastLabel)))
        val bar = tab.fetchSemanticsNode().boundsInRoot
        assertTrue(list.fetchSemanticsNode().boundsInRoot.bottom > bar.bottom)
        list.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10_000f) }
        val lastRow = compose.onNodeWithText(lastLabel).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(lastRow.bottom <= bar.top)
    }

    @Test fun rapidTabSwitchesRemoveTheOldScreenAndReselectKeepsTheCurrentOne() {
        compose.runOnUiThread {
            val activity = compose.activity
            val vm = ViewModelProvider(activity)[AppViewModel::class.java]
            activity.setContent { WarpScoutTheme(dynamicColor = false) { MainNavigation(vm) } }
        }
        fun tab(id: Int) = compose.onNodeWithContentDescription(compose.activity.getString(id))
        fun row(id: Int) = compose.onNodeWithText(compose.activity.getString(id))
        tab(R.string.nav_tools).assertIsDisplayed()
        compose.mainClock.autoAdvance = false
        fun switchTo(id: Int, expectedRow: Int) {
            tab(id).performClick()
            for (frame in 1..6) {
                compose.mainClock.advanceTimeByFrame()
                if (row(expectedRow).isDisplayed()) return
            }
            row(expectedRow).assertIsDisplayed()
        }
        switchTo(R.string.nav_tools, R.string.find_junk)
        row(R.string.scan_connection).assertDoesNotExist()
        switchTo(R.string.nav_settings, R.string.dynamic_color)
        row(R.string.find_junk).assertDoesNotExist()
        val settingsId = row(R.string.dynamic_color).fetchSemanticsNode().id
        switchTo(R.string.nav_settings, R.string.dynamic_color)
        assertEquals(settingsId, row(R.string.dynamic_color).fetchSemanticsNode().id)
        switchTo(R.string.nav_scan, R.string.scan_connection)
        row(R.string.dynamic_color).assertDoesNotExist()
    }
}
