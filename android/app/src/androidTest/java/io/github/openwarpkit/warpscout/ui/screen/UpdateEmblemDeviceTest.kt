package io.github.openwarpkit.warpscout.ui.screen

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.openwarpkit.warpscout.ui.components.UpdateEmblem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class UpdateEmblemDeviceTest {
    @get:Rule val compose = createComposeRule()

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
