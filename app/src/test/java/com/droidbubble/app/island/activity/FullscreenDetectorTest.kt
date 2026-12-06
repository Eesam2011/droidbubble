package com.droidbubble.app.island.activity

import com.droidbubble.app.island.activity.privacy.FullscreenDetector
import com.droidbubble.app.island.activity.privacy.FullscreenDetector.Signals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A6.1: the pure combiner of the inset, game and camera signals, and the status-bar debounce. */
class FullscreenDetectorTest {

    @Test
    fun combiner() {
        assertFalse(FullscreenDetector.isFullscreen(Signals(statusBarVisible = true, foregroundIsGame = false, foregroundIsCamera = false)))
        assertFalse("no inset signal is not fullscreen", FullscreenDetector.isFullscreen(Signals(null, false, false)))
        assertTrue(FullscreenDetector.isFullscreen(Signals(false, false, false)))
        assertTrue("a game counts without insets", FullscreenDetector.isFullscreen(Signals(null, true, false)))
        assertTrue("the camera counts with the bar shown", FullscreenDetector.isFullscreen(Signals(true, false, true)))
    }

    @Test
    fun aHiddenBarCountsOnlyOnceItStaysHidden() {
        val d = FullscreenDetector.Debounce(settleMs = 400L)
        assertEquals(true, d.statusBar(false, 1_000L))
        assertEquals(true, d.statusBar(false, 1_300L))
        assertEquals(false, d.statusBar(false, 1_400L))
        // Shown again: at once, and the wait starts over
        assertEquals(true, d.statusBar(true, 1_500L))
        assertEquals(true, d.statusBar(false, 1_600L))
        assertEquals(null, d.statusBar(null, 1_700L))
    }
}
