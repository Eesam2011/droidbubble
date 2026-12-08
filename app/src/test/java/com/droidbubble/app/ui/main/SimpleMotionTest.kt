package com.droidbubble.app.ui.main

import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.model.MotionPreset
import org.junit.Assert.assertEquals
import org.junit.Test

/** The simplified animation settings: one Duration and one Bounce for every motion. */
class SimpleMotionTest {

    @Test
    fun bounceSetsEveryMotion() {
        val s = IslandSettings().withBounce(0.234f)
        listOf(s.expandBounce, s.collapseBounce, s.appearBounce, s.splitBounce).forEach { assertEquals(0.23f, it, 0.0001f) }
    }

    @Test
    fun durationScalesEveryMotionTogether() {
        val base = MotionPreset.DROID.applyTo(IslandSettings())
        val s = base.withDuration(base.expandDuration * 1.2f)
        assertEquals(base.expandDuration * 1.2f, s.expandDuration, 0.011f)
        // Collapse stays quicker than expand, in the same proportion
        assertEquals(base.collapseDuration / base.expandDuration, s.collapseDuration / s.expandDuration, 0.03f)
        assertEquals(base.expandBounce, s.expandBounce)
    }

    @Test
    fun durationStaysInRange() {
        val s = IslandSettings().withDuration(5f)
        listOf(s.expandDuration, s.collapseDuration, s.appearDuration, s.splitDuration).forEach {
            assertEquals(true, it in 0.2f..0.8f)
        }
    }
}
