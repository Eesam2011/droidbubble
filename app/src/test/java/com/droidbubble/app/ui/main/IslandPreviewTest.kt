package com.droidbubble.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.model.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** C2.2: the settings pages show the preview while in the foreground and clear it after. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class IslandPreviewTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var shows = 0
    private var clears = 0

    private fun content(running: Boolean, occupied: Boolean = false, present: androidx.compose.runtime.MutableState<Boolean>? = null) {
        rule.setContent {
            if (present == null || present.value) {
                IslandPreviewEffect(running = running, show = { shows++ }, clear = { clears++ }, occupied = { occupied })
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun showsOnStart_clearsOnStop() {
        content(running = true)
        assertEquals(1, shows)
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        assertEquals(1, clears)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        assertEquals(2, shows)
    }

    @Test
    fun clearsWhenThePageLeaves() {
        val present = mutableStateOf(true)
        content(running = true, present = present)
        rule.runOnIdle { present.value = false }
        rule.waitForIdle()
        assertEquals(1, clears)
    }

    @Test
    fun notRunningOrOccupied_showsNothing() {
        content(running = false)
        assertEquals(0, shows)
    }

    @Test
    fun somethingRealIsThePreview() {
        content(running = true, occupied = true)
        assertEquals(0, shows)
    }

    @Test
    fun hints() {
        val now = 1_000L
        assertEquals("Turn on the island to see your changes live.", islandPreviewHint(IslandSettings(isEnabled = false), true, now))
        assertEquals("Turn on the island to see your changes live.", islandPreviewHint(IslandSettings(), false, now))
        assertEquals("Turn on the island to see your changes live.", islandPreviewHint(IslandSettings(pausedUntilEpochMs = 5_000L), true, now))
        assertEquals("Turn on Live Progress & Activities to preview.", islandPreviewHint(IslandSettings(showLiveProgress = false), true, now))
        assertNull(islandPreviewHint(IslandSettings(), true, now))
    }
}
