package com.droidbubble.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.theme.DroidbubbleTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** C5.4: the slider chip keeps its width while the value changes. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ValueChipTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun widthIsSteady() {
        val text = mutableStateOf("5 dp")
        rule.setContent {
            DroidbubbleTheme { ValueChip(text = text.value, templates = listOf("50 dp", "260 dp")) }
        }
        val narrow = rule.onNodeWithTag(VALUE_CHIP_TAG).getBoundsInRoot()
        rule.runOnIdle { text.value = "50 dp" }
        val wide = rule.onNodeWithTag(VALUE_CHIP_TAG).getBoundsInRoot()
        assertEquals(narrow.right - narrow.left, wide.right - wide.left)
    }

    @Test
    fun textFormattingUnchanged() {
        assertEquals("5 dp", sliderValueText(5f, "dp", signed = false))
        assertEquals("1.2 x", sliderValueText(1.2f, "x", signed = false))
        assertEquals("1 x", sliderValueText(1.0f, "x", signed = false))
    }
}
