package com.droidbubble.app.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** C4.1: the timed pause is a setting; it's over exactly when its time is. */
class IslandSettingsPauseTest {

    @Test
    fun notPausedByDefault() {
        assertFalse(IslandSettings().isPaused(1_000L))
        assertFalse(IslandSettings().isPaused(0L))
    }

    @Test
    fun pausedUntilTheEndTime_notAfterIt() {
        val s = IslandSettings(pausedUntilEpochMs = 5_000L)
        assertTrue(s.isPaused(4_999L))
        assertFalse(s.isPaused(5_000L))
        assertFalse(s.isPaused(6_000L))
    }
}
