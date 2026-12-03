package io.github.openwarpkit.warpscout.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import io.github.openwarpkit.warpscout.data.AccountProfile
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ProfileGesturesTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun swipesTargetTheVisibleProfileAfterScrolling() {
        var renamed = 0
        var deleted = 0
        compose.setContent {
            MaterialTheme {
                LazyColumn(Modifier.testTag("profiles")) {
                    items(60, key = { it }) { index ->
                        val number = index + 1
                        Box(Modifier.fillMaxWidth().testTag("row-$number")) {
                            ProfileRow(
                                AccountProfile(number, "Test $number", "abcd…wxyz"), false, true,
                                onSelect = {}, onRename = { renamed = number }, onDelete = { deleted = number }
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("profiles").performScrollToIndex(48)
        val row = compose.onNodeWithTag("row-49")
        row.performTouchInput { swipeRight() }
        compose.runOnIdle { assertEquals(49, renamed) }
        row.performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(49, deleted) }
    }
}
