package io.github.openwarpkit.warpscout.ui.screen

import android.content.ComponentName
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.platform.app.InstrumentationRegistry
import io.github.openwarpkit.warpscout.R
import io.github.openwarpkit.warpscout.core.OperationRepository
import io.github.openwarpkit.warpscout.core.OperationState
import io.github.openwarpkit.warpscout.data.AvailableUpdate
import io.github.openwarpkit.warpscout.service.OperationService
import kotlinx.coroutines.launch
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UpdatePromptDeviceTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val stops = mutableListOf<Long>()
    private val operations = OperationRepository(object : ContextWrapper(context) {
        override fun startService(service: Intent): ComponentName? {
            assertEquals(OperationService.ACTION_STOP, service.action)
            stops += service.getLongExtra(OperationService.EXTRA_SCAN_STARTED_AT, -1)
            return service.component
        }
    })
    private var downloads = 0

    private fun show(operation: String = "") {
        operations.setState(OperationState(operation = operation, running = operation.isNotEmpty(), startedAt = 42))
        compose.setContent {
            val state by operations.state.collectAsState()
            var visible by remember { mutableStateOf(true) }
            val scope = rememberCoroutineScope()
            MaterialTheme {
                if (visible) UpdateAvailableSheet(
                    update = AvailableUpdate("2.0", "https://example.org", null, null, 0),
                    operation = state,
                    onUpdate = { confirmed ->
                        scope.launch {
                            if (operations.prepareForUpdate(confirmed)) {
                                downloads++
                                visible = false
                            }
                        }
                    },
                    onDismiss = { visible = false }
                )
            }
        }
        node(R.string.update_later).assertDoesNotExist()
    }

    private fun node(id: Int) = compose.onNodeWithText(context.getString(id))

    @Test fun idleStartsImmediately() {
        show()
        node(R.string.update_now).performClick()
        compose.runOnIdle {
            assertEquals(1, downloads)
            assertTrue(stops.isEmpty())
        }
    }

    @Test fun cancelKeepsScanAndConfirmationWaitsForItsEnd() {
        show("scan")
        node(R.string.update_now).performClick()
        node(R.string.cancel).performClick()
        node(R.string.stop_scan_for_update_title).assertDoesNotExist()
        compose.runOnIdle {
            assertTrue(operations.state.value.running)
            assertTrue(stops.isEmpty())
            assertEquals(0, downloads)
        }
        node(R.string.update_now).performClick()
        node(R.string.confirm_update_ok).performClick()
        compose.runOnIdle {
            assertEquals(listOf(42L), stops)
            assertEquals(0, downloads)
            operations.setState(operations.state.value.copy(running = false))
        }
        compose.runOnIdle { assertEquals(1, downloads) }
    }

    @Test fun oldConfirmationCannotStopANewScan() {
        show("find-sni")
        node(R.string.update_now).performClick()
        compose.runOnIdle { operations.setState(operations.state.value.copy(startedAt = 43)) }
        node(R.string.confirm_update_ok).performClick()
        compose.runOnIdle {
            assertTrue(stops.isEmpty())
            assertEquals(0, downloads)
        }
    }

    @Test fun activeProxyIsNotStoppedByUpdate() {
        show("socks")
        node(R.string.update_now).performClick()
        node(R.string.update_operation_in_progress).assertExists()
        node(R.string.dismiss).performClick()
        compose.runOnIdle {
            assertTrue(stops.isEmpty())
            assertEquals(0, downloads)
        }
    }

    @Test fun downwardSwipeDismissesWithoutAnUpdate() {
        show()
        node(R.string.update_available_title).performTouchInput {
            swipe(center, center + Offset(0f, height * 3f), 120)
        }
        node(R.string.update_available_title).assertDoesNotExist()
        compose.runOnIdle {
            assertTrue(stops.isEmpty())
            assertEquals(0, downloads)
        }
    }
}
