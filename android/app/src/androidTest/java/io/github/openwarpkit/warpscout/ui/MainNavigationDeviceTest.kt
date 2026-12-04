package io.github.openwarpkit.warpscout.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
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
}
