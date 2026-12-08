package com.droidbubble.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.theme.DroidbubbleTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** C2.3: a slider shows "Reset <label>" only while it differs from its default. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class SliderResetTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun resetShowsOnlyWhenChanged() {
        val value = mutableFloatStateOf(180f)
        var resets = 0
        rule.setContent {
            DroidbubbleTheme {
                SliderSettingItem(
                    label = "Width", value = value.floatValue, unit = "dp", valueRange = 50f..260f,
                    defaultValue = 180f, onReset = { resets++; value.floatValue = 180f }, onCommit = {}
                )
            }
        }
        rule.onAllNodesWithContentDescription("Reset Width").assertCountEquals(0)
        rule.runOnIdle { value.floatValue = 200f }
        rule.onNodeWithContentDescription("Reset Width").performClick()
        assertEquals(1, resets)
        rule.onAllNodesWithContentDescription("Reset Width").assertCountEquals(0)
    }
}
