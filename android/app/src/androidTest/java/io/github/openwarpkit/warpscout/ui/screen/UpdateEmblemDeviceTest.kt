package io.github.openwarpkit.warpscout.ui.screen

import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import io.github.openwarpkit.warpscout.data.AvailableUpdate
import io.github.openwarpkit.warpscout.data.DownloadPhase
import io.github.openwarpkit.warpscout.data.UpdateDownloadState
import io.github.openwarpkit.warpscout.ui.components.UpdateEmblem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class UpdateEmblemDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun phaseHeadingsFollowTheDownloadInBothLanguages() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val update = AvailableUpdate("2.0", "https://example.org", null, null, 100)
        val phase = mutableStateOf(DownloadPhase.Queued)
        val localized = mutableStateOf(context.resources)
        compose.setContent {
            CompositionLocalProvider(LocalResources provides localized.value) {
                UpdateWizardScreen(UpdateDownloadState.Downloading(update, 38, 100, phase.value), {}, {}, {}, {}, {})
            }
        }
        val phases = listOf(DownloadPhase.Queued, DownloadPhase.Receiving, DownloadPhase.Paused, DownloadPhase.Receiving, DownloadPhase.Verifying)
        val headings = mapOf(
            "ru" to listOf("В очереди", "Загрузка обновления", "Загрузка приостановлена", "Загрузка обновления", "Проверка файла"),
            "en" to listOf("Queued", "Downloading update", "Download paused", "Downloading update", "Verifying file")
        )
        for ((language, expected) in headings) {
            val config = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) }
            compose.runOnIdle { localized.value = context.createConfigurationContext(config).resources }
            for ((next, heading) in phases.zip(expected)) {
                compose.runOnIdle { phase.value = next }
                compose.onNodeWithText(heading).assertIsDisplayed()
            }
        }
    }

    @Test fun downloadWaveMovesAtReportedProgressAndStopsWhenPaused() {
        val moving = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme { UpdateEmblem(.38f, moving.value, Modifier.testTag("emblem")) }
        }
        val emblem = compose.onNodeWithTag("emblem")
        emblem.assert(SemanticsMatcher.expectValue(
            SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(.38f, 0f..1f)
        ))
        fun frame() = emblem.captureToImage().asAndroidBitmap()
        val initial = frame()
        compose.mainClock.advanceTimeBy(320)
        assertFalse(initial.sameAs(frame()))
        compose.runOnIdle { moving.value = false }
        compose.mainClock.advanceTimeByFrame()
        val paused = frame()
        compose.mainClock.advanceTimeBy(320)
        assertTrue(paused.sameAs(frame()))
    }
}
