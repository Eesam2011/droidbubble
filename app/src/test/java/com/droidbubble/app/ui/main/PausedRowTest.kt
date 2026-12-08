package com.droidbubble.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.theme.DroidbubbleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** C4.2: the app shows when the island is paused and can resume it. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class PausedRowTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val time: (Long) -> String = { "15:40" }

    @Test
    fun line() {
        assertEquals("Paused until 15:40", pausedLine(IslandSettings(pausedUntilEpochMs = 5_000L), 1_000L, time))
        assertNull("not paused", pausedLine(IslandSettings(), 1_000L, time))
        assertNull("pause over", pausedLine(IslandSettings(pausedUntilEpochMs = 500L), 1_000L, time))
        assertNull("switched off", pausedLine(IslandSettings(isEnabled = false, pausedUntilEpochMs = 5_000L), 1_000L, time))
    }

    @Test
    fun resume() {
        var resumed = 0
        rule.setContent { DroidbubbleTheme { PausedRow("Paused until 15:40", onResume = { resumed++ }) } }
        rule.onNodeWithText("Paused until 15:40").assertExists()
        rule.onNodeWithText("Resume").performClick()
        assertEquals(1, resumed)
    }
}
