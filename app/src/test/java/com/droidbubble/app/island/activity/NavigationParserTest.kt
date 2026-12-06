package com.droidbubble.app.island.activity

import android.app.Notification
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.fixtures.NotificationFixtures
import com.droidbubble.app.island.activity.adapters.NavigationParser
import com.droidbubble.app.island.activity.adapters.NavigationParser.Input
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A3.6: the nav/ fixtures (Robolectric for the Notification) and the pure cases around them. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class NavigationParserTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun fixture(name: String): NavigationParser.Navigation? {
        val f = NotificationFixtures.load(context, name)
        val e = f.notification.extras
        return NavigationParser.parse(
            Input(
                packageName = f.sbn.packageName,
                category = f.notification.category,
                ongoing = f.sbn.isOngoing,
                title = e.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                text = e.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
                subText = e.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString(),
                shortCriticalText = e.getCharSequence("android.shortCriticalText")?.toString(),
            )
        )
    }

    private fun input(
        title: String? = null, text: String? = null, sub: String? = null, critical: String? = null,
        pkg: String = "com.example", category: String? = null, ongoing: Boolean = true,
    ) = Input(pkg, category, ongoing, title, text, sub, critical)

    @Test
    fun gmapsTurnEnglish() {
        val n = fixture("nav/gmaps_turn_en")!!
        assertEquals("200 m", n.distanceText)
        assertEquals(200, n.distanceMeters)
        assertEquals("Turn right onto Main St", n.instruction)
        assertEquals("12 min · 4.1 km", n.etaText)
        assertEquals("200 m", n.chipText)
    }

    @Test
    fun gmapsTurnArabicKeepsTheOriginalText() {
        val n = fixture("nav/gmaps_turn_ar")!!
        assertEquals("200 م", n.distanceText)
        assertEquals(200, n.distanceMeters)
        assertEquals("انعطف يمينًا", n.instruction)
        assertEquals("12 دقيقة", n.etaText)
        assertEquals("200 م", n.chipText)
    }

    @Test
    fun arabicIndicDigitsAreMeasuredButShownAsWritten() {
        val n = NavigationParser.parse(input(title = "انعطف يمينًا", text = "٢٠٠ م", category = "navigation"))!!
        assertEquals("٢٠٠ م", n.distanceText)
        assertEquals(200, n.distanceMeters)
        assertEquals("٢٠٠ م", n.chipText)
        val km = NavigationParser.parse(input(title = "Turn", text = "١.٢ كم", category = "navigation"))!!
        assertEquals(1200, km.distanceMeters)
    }

    @Test
    fun liveUpdateUsesShortCriticalTextAsTheChip() {
        val n = fixture("nav/gmaps_liveupdate_36_en")!!
        assertEquals("350 m", n.chipText)
        assertEquals("350 m", n.distanceText)
        assertEquals(350, n.distanceMeters)
        assertEquals("Turn left onto Park Ave", n.instruction)
        assertNull(n.etaText)
        val timeToTurn = NavigationParser.parse(input(title = "Turn left", text = "350 m", critical = "12 s", category = "navigation"))!!
        assertEquals("12 s", timeToTurn.chipText)
        assertEquals("350 m", timeToTurn.distanceText)
    }

    @Test
    fun wazeKeepsTheDistanceInsideTheInstruction() {
        val n = fixture("nav/waze_en")!!
        assertEquals("300 m", n.distanceText)
        assertEquals(300, n.distanceMeters)
        assertEquals("In 300 m turn left", n.instruction)
        assertEquals("Arrive 10:45", n.etaText)
        assertEquals("300 m", n.chipText)
    }

    @Test
    fun oldLayoutTitleIsTheDistanceTextIsTheInstruction() {
        val n = NavigationParser.parse(input(title = "0.5 km", text = "Continue straight", sub = "ETA 10:45", category = "navigation"))!!
        assertEquals("0.5 km", n.distanceText)
        assertEquals(500, n.distanceMeters)
        assertEquals("Continue straight", n.instruction)
        assertEquals("ETA 10:45", n.etaText)
    }

    @Test
    fun noDistanceStillGivesTheInstruction() {
        val n = NavigationParser.parse(input(title = "Head north", category = "navigation"))!!
        assertNull(n.distanceText)
        assertNull(n.distanceMeters)
        assertNull(n.chipText)
        assertEquals("Head north", n.instruction)
    }

    @Test
    fun mapsAndMilesAndFeet() {
        assertEquals(804, NavigationParser.parse(input(title = "Turn", text = "0.5 mi", category = "navigation"))!!.distanceMeters)
        assertEquals(152, NavigationParser.parse(input(title = "Turn", text = "500 ft", category = "navigation"))!!.distanceMeters)
        assertEquals(1500, NavigationParser.parse(input(title = "Turn", text = "1,5 km", category = "navigation"))!!.distanceMeters)
    }

    @Test
    fun aWordEndingInMIsNotADistance() {
        val n = NavigationParser.parse(input(title = "Exit 12 maybe", category = "navigation"))!!
        assertNull(n.distanceText)
    }

    @Test
    fun recognition() {
        assertTrue(NavigationParser.isNavigation("com.example", "navigation", true))
        assertTrue(NavigationParser.isNavigation("com.google.android.apps.maps", null, true))
        assertTrue(NavigationParser.isNavigation("com.waze", "service", true))
        assertFalse(NavigationParser.isNavigation("com.google.android.apps.maps", "navigation", false))
        assertFalse(NavigationParser.isNavigation("com.example", "service", true))
        assertNull(NavigationParser.parse(input(title = "200 m", pkg = "com.example", category = "msg")))
        assertNull(NavigationParser.parse(input(title = "200 m", category = "navigation", ongoing = false)))
    }

    @Test
    fun emptyNavigationNotificationGivesNull() {
        assertNull(NavigationParser.parse(input(title = " ", text = null, category = "navigation")))
    }

    @Test
    fun everyReturnedStringIsAnOriginalSubstring() {
        for (name in listOf("nav/gmaps_turn_en", "nav/gmaps_turn_ar", "nav/gmaps_liveupdate_36_en", "nav/waze_en")) {
            val f = NotificationFixtures.load(context, name)
            val e = f.notification.extras
            val source = listOf(Notification.EXTRA_TITLE, Notification.EXTRA_TEXT, Notification.EXTRA_SUB_TEXT, "android.shortCriticalText")
                .mapNotNull { e.getCharSequence(it)?.toString() }
            val n = fixture(name)!!
            for (s in listOfNotNull(n.distanceText, n.instruction, n.etaText, n.chipText)) {
                assertTrue("$name: $s", source.any { s in it })
            }
        }
    }
}
