package io.github.openwarpkit.warpscout.ui.screen

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import io.github.openwarpkit.warpscout.core.OperationState
import io.github.openwarpkit.warpscout.ui.components.ScanProgressScreen
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class OperationErrorDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun failedScanUsesLocalCopyAndRetainsCount() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resources = mutableStateOf(context.resources)
        val diagnostic = "no MASQUE endpoint passed data - this network blocks it, try -p awg"
        val state = OperationState(operation = "scan", completed = 70, total = 70,
            errorCode = "no_endpoints", errorReason = "masque_no_data", errorMessage = diagnostic)
        compose.setContent {
            CompositionLocalProvider(LocalResources provides resources.value) {
                ScanProgressScreen(state, null, {}, {})
            }
        }
        for ((language, title, hint) in listOf(
            Triple("ru", "Не удалось передать данные через MASQUE", "Выберите AWG в настройках сканирования и запустите проверку снова."),
            Triple("en", "No data passed through MASQUE", "Select AWG in scan settings and run the scan again.")
        )) {
            val config = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) }
            compose.runOnIdle { resources.value = context.createConfigurationContext(config).resources }
            compose.onNodeWithText(title, useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText(hint, useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText("70 / 70", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText(diagnostic, useUnmergedTree = true).assertDoesNotExist()
        }
    }
}
