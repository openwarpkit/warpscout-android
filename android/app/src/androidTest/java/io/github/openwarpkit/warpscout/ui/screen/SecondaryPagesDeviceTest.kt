package io.github.openwarpkit.warpscout.ui.screen

import android.Manifest
import android.os.Build
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import io.github.openwarpkit.warpscout.MainActivity
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.ui.AppViewModel
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

class SecondaryPagesDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    companion object {
        @BeforeClass @JvmStatic
        fun allowNotifications() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val instrumentation = InstrumentationRegistry.getInstrumentation()
                instrumentation.uiAutomation.grantRuntimePermission(
                    instrumentation.targetContext.packageName, Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    private fun text(id: Int) = compose.onNodeWithText(compose.activity.getString(id))

    @Test fun socksProtocolUsesDialogAndKeepsSelection() {
        compose.runOnUiThread {
            val vm = ViewModelProvider(compose.activity)[AppViewModel::class.java]
            compose.activity.setContent { MaterialTheme { ToolsScreen(vm, {}) } }
        }
        text(R.string.socks).performClick()
        text(R.string.protocol).performScrollTo().performClick()
        compose.onNode(hasText("AWG 3.1") and hasAnyAncestor(isDialog())).performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithText("AWG 3.1").assertExists()
    }

    @Test fun dependenciesExposeReleaseNoticesAndLastComponent() {
        compose.runOnUiThread {
            val vm = ViewModelProvider(compose.activity)[AppViewModel::class.java]
            compose.activity.setContent { MaterialTheme { AboutScreen(vm, {}) } }
        }
        compose.onNodeWithText("llimonix").assertExists()
        text(R.string.credits).assertDoesNotExist()
        text(R.string.project_dependencies).performScrollTo().performClick()
        compose.onNodeWithText("THIRD_PARTY_NOTICES.md").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Dagger and Hilt"))
        compose.onNodeWithText("Dagger and Hilt").assertExists()
        compose.onNodeWithText("Google • Apache License 2.0").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("nellimonix/base-relay"))
        compose.onNodeWithText(compose.activity.getString(R.string.credit_relay)).assertExists()
    }
}
