package com.droidbubble.app.island.activity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A3.5: pure position math for the journey bar, LTR and mirrored for RTL. */
class JourneyGeometryTest {

    private val eps = 0.001f

    // 100 px wide, 4 px gaps, 3 segments of 10/20/10 units: 92 px shared, so 23 + 46 + 23
    private fun ltr() = JourneyGeometry(listOf(10, 20, 10), 100f, 4f, rtl = false)
    private fun rtl() = JourneyGeometry(listOf(10, 20, 10), 100f, 4f, rtl = true)

    private fun assertSpan(start: Float, end: Float, s: JourneyGeometry.Span) {
        assertEquals(start, s.start, eps)
        assertEquals(end, s.end, eps)
    }

    @Test
    fun segmentsShareTheWidthLessTheGaps() {
        val g = ltr()
        assertEquals(40, g.total)
        assertSpan(0f, 23f, g.segments[0])
        assertSpan(27f, 73f, g.segments[1])
        assertSpan(77f, 100f, g.segments[2])
    }

    @Test
    fun rtlMirrorsEverySpan_andTheFirstSegmentIsOnTheRight() {
        val g = rtl()
        assertSpan(77f, 100f, g.segments[0])
        assertSpan(27f, 73f, g.segments[1])
        assertSpan(0f, 23f, g.segments[2])
        for (i in 0..2) assertEquals(ltr().segments[i].width, g.segments[i].width, eps)
    }

    @Test
    fun progressIsPlacedInsideItsOwnSegment() {
        val g = ltr()
        assertEquals(0f, g.xAt(0), eps)
        assertEquals(11.5f, g.xAt(5), eps)
        assertEquals(23f, g.xAt(10), eps)
        assertEquals(27f + 11.5f, g.xAt(15), eps)
        assertEquals(50f, g.xAt(20), eps)
        assertEquals(73f, g.xAt(30), eps)
        assertEquals(100f, g.xAt(40), eps)
    }

    @Test
    fun progressIsClamped() {
        val g = ltr()
        assertEquals(0f, g.xAt(-7), eps)
        assertEquals(100f, g.xAt(999), eps)
    }

    @Test
    fun rtlPositionsAreMirrored() {
        val a = ltr()
        val b = rtl()
        for (p in listOf(0, 3, 10, 15, 20, 30, 40)) assertEquals(100f - a.xAt(p), b.xAt(p), eps)
        assertEquals(100f, b.xAt(0), eps)
        assertEquals(0f, b.xAt(40), eps)
    }

    @Test
    fun pointsAreXsAtTheirPositions() {
        val xs = ltr().pointXs(listOf(10, 30))
        assertEquals(listOf(23f, 73f), xs)
    }

    @Test
    fun progressIsMonotonic() {
        for (g in listOf(ltr(), rtl())) {
            var last = g.xAt(0)
            for (p in 1..40) {
                val x = g.xAt(p)
                if (g.rtl) assertTrue(x <= last + eps) else assertTrue(x >= last - eps)
                last = x
            }
        }
    }

    @Test
    fun filledSpansGrowFromTheStartSide() {
        val f = ltr().filled(20)
        assertSpan(0f, 23f, f[0])
        assertSpan(27f, 50f, f[1])
        assertEquals(0f, f[2].width, eps)
        assertEquals(77f, f[2].start, eps)
        val r = rtl().filled(20)
        assertSpan(77f, 100f, r[0])
        assertSpan(50f, 73f, r[1])
        assertEquals(0f, r[2].width, eps)
        assertEquals(23f, r[2].end, eps)
    }

    @Test
    fun zeroProgressFillsNothing_andFullFillsEverything() {
        assertTrue(ltr().filled(0).all { it.width == 0f })
        val full = ltr().filled(40)
        for (i in 0..2) assertSpan(ltr().segments[i].start, ltr().segments[i].end, full[i])
    }

    @Test
    fun aSingleSegmentHasNoGap() {
        val g = JourneyGeometry(listOf(100), 80f, 6f, rtl = false)
        assertSpan(0f, 80f, g.segments[0])
        assertEquals(40f, g.xAt(50), eps)
    }

    @Test
    fun zeroLengthSegmentsGetNoWidth() {
        val g = JourneyGeometry(listOf(10, 0, 10), 100f, 0f, rtl = false)
        assertEquals(0f, g.segments[1].width, eps)
        assertEquals(50f, g.xAt(10), eps)
        assertEquals(75f, g.xAt(15), eps)
    }

    @Test
    fun oversizedGapsAreSqueezedInsideTheWidth() {
        val g = JourneyGeometry(listOf(1, 1, 1), 10f, 50f, rtl = false)
        for (s in g.segments) assertTrue(s.start >= 0f && s.end <= 10f + eps)
    }

    @Test
    fun emptyOrZeroWidthDoesNotCrash() {
        assertTrue(JourneyGeometry(emptyList(), 100f, 4f, false).segments.isEmpty())
        assertEquals(0f, JourneyGeometry(emptyList(), 100f, 4f, false).xAt(5), eps)
        assertEquals(100f, JourneyGeometry(emptyList(), 100f, 4f, true).xAt(5), eps)
        val flat = JourneyGeometry(listOf(5, 5), 0f, 4f, false)
        assertEquals(0f, flat.xAt(5), eps)
        assertTrue(JourneyGeometry(listOf(0, 0), 100f, 4f, false).filled(3).all { it.width == 0f })
    }
}
