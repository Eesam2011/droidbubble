package com.droidbubble.app.island.activity

import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.island.activity.adapters.ProgressJourney
import com.droidbubble.app.island.activity.adapters.ProgressJourneyParser
import com.droidbubble.app.util.CrashLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A3.4: the raw-key path. The recoverBuilder path is left out (see ProgressJourney.kt). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ProgressJourneyParserTest {

    @Before
    fun clean() = CrashLog.resetForTest()

    private fun segment(length: Int?, color: Int? = null) = Bundle().apply {
        if (length != null) putInt("length", length)
        if (color != null) putInt("color", color)
    }

    private fun point(position: Int?, color: Int? = null) = Bundle().apply {
        if (position != null) putInt("position", position)
        if (color != null) putInt("color", color)
    }

    /** The shape of the uber_progressstyle_36_en notification: 3 segments, 2 points, 60 of 100. */
    private fun uber() = Bundle().apply {
        putParcelableArrayList(ProgressJourneyParser.KEY_SEGMENTS, arrayListOf(segment(20, 0xFF00AA00.toInt()), segment(40), segment(40, 0xFF888888.toInt())))
        putParcelableArrayList(ProgressJourneyParser.KEY_POINTS, arrayListOf(point(20, 0xFFFFFFFF.toInt()), point(60)))
        putInt(ProgressJourneyParser.KEY_PROGRESS, 60)
        putInt(ProgressJourneyParser.KEY_PROGRESS_MAX, 100)
        putBoolean(ProgressJourneyParser.KEY_STYLED_BY_PROGRESS, true)
    }

    private fun journeyCrumbs() = CrashLog.breadcrumbs().filter { " journey " in it }

    @Test
    fun parsesSegmentsPointsAndTheRest() {
        val j = ProgressJourneyParser.parse(uber())!!
        assertEquals(3, j.segments.size)
        assertEquals(2, j.points.size)
        assertEquals(listOf(20, 40, 40), j.segments.map { it.length })
        assertEquals(0xFF00AA00.toInt(), j.segments[0].argb)
        assertNull(j.segments[1].argb)
        assertEquals(ProgressJourney.Point(20, 0xFFFFFFFF.toInt()), j.points[0])
        assertEquals(ProgressJourney.Point(60, null), j.points[1])
        assertEquals(60, j.progress)
        assertEquals(100, j.max)
        assertFalse(j.indeterminate)
        assertTrue(j.styledByProgress)
        assertTrue(journeyCrumbs().isEmpty())
    }

    @Test
    fun noSegmentsKeyIsNotAJourney_andNotMalformed() {
        assertNull(ProgressJourneyParser.parse(Bundle()))
        assertNull(ProgressJourneyParser.parse(null))
        assertTrue(journeyCrumbs().isEmpty())
    }

    @Test
    fun maxFallsBackToTheSumOfSegmentLengths() {
        val b = uber().apply { remove(ProgressJourneyParser.KEY_PROGRESS_MAX) }
        assertEquals(100, ProgressJourneyParser.parse(b)!!.max)
    }

    @Test
    fun pointsAreOptional() {
        val b = uber().apply { remove(ProgressJourneyParser.KEY_POINTS) }
        assertTrue(ProgressJourneyParser.parse(b)!!.points.isEmpty())
    }

    @Test
    fun indeterminateAndNegativeProgress() {
        val b = uber().apply {
            putBoolean(ProgressJourneyParser.KEY_INDETERMINATE, true)
            putInt(ProgressJourneyParser.KEY_PROGRESS, -5)
        }
        val j = ProgressJourneyParser.parse(b)!!
        assertTrue(j.indeterminate)
        assertEquals(0, j.progress)
    }

    @Test
    fun segmentsStoredAsAnArrayAreRead() {
        val b = Bundle().apply {
            putParcelableArray(ProgressJourneyParser.KEY_SEGMENTS, arrayOf(segment(30), segment(70)))
        }
        assertEquals(listOf(30, 70), ProgressJourneyParser.parse(b)!!.segments.map { it.length })
    }

    @Test
    fun segmentsHoldingAStringGiveNullAndABreadcrumb() {
        val b = Bundle().apply { putString(ProgressJourneyParser.KEY_SEGMENTS, "oops") }
        assertNull(ProgressJourneyParser.parse(b))
        assertEquals(1, journeyCrumbs().size)
    }

    @Test
    fun segmentsHoldingAListOfStringsGiveNullAndABreadcrumb() {
        val b = Bundle().apply { putStringArrayList(ProgressJourneyParser.KEY_SEGMENTS, arrayListOf("a", "b")) }
        assertNull(ProgressJourneyParser.parse(b))
        assertEquals(1, journeyCrumbs().size)
    }

    @Test
    fun segmentWithoutLengthOrWithZeroLengthIsMalformed() {
        for (bad in listOf(segment(null), segment(0), segment(-3))) {
            CrashLog.resetForTest()
            val b = Bundle().apply {
                putParcelableArrayList(ProgressJourneyParser.KEY_SEGMENTS, arrayListOf(segment(10), bad))
            }
            assertNull(ProgressJourneyParser.parse(b))
            assertEquals(1, journeyCrumbs().size)
        }
    }

    @Test
    fun emptySegmentListIsMalformed() {
        val b = Bundle().apply { putParcelableArrayList(ProgressJourneyParser.KEY_SEGMENTS, arrayListOf<Bundle>()) }
        assertNull(ProgressJourneyParser.parse(b))
        assertEquals(1, journeyCrumbs().size)
    }

    @Test
    fun badPointsMakeTheWholeJourneyNull() {
        val wrongType = uber().apply { putInt(ProgressJourneyParser.KEY_POINTS, 3) }
        assertNull(ProgressJourneyParser.parse(wrongType))
        val noPosition = uber().apply {
            putParcelableArrayList(ProgressJourneyParser.KEY_POINTS, arrayListOf(point(null)))
        }
        assertNull(ProgressJourneyParser.parse(noPosition))
        assertEquals(2, journeyCrumbs().size)
    }

    @Test
    fun breadcrumbsCarryNoNotificationText() {
        val b = Bundle().apply { putString(ProgressJourneyParser.KEY_SEGMENTS, "secret text") }
        ProgressJourneyParser.parse(b)
        assertNotNull(journeyCrumbs().firstOrNull())
        assertTrue(journeyCrumbs().none { "secret" in it })
    }
}
