package com.droidbubble.app.island.layout

import android.content.Context
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.droidbubble.app.island.IslandClock
import com.droidbubble.app.island.IslandType
import com.droidbubble.app.island.LiveActivityTester
import com.droidbubble.app.island.activity.LegacySpecMapper
import com.droidbubble.app.island.activity.Slot
import com.droidbubble.app.island.harness.IslandFixtures
import com.droidbubble.app.model.IslandPriority
import com.droidbubble.app.model.NotificationInfo
import com.droidbubble.app.model.ScreenRecordingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The pill-length rule, for every pill the app can draw: a word label ("Time's up", "Boarding",
 * a name) takes at most about 5 letters and fades; only a short value (a time, "5 min", "100%",
 * at most an hours timer) is drawn at value size. A pill that breaks it grows long (owner,
 * 2026-12-06: "Time's up" made the pill wide).
 *
 * Checked two ways for each activity: what the pill draws (the spec's trailing slot) and what the
 * pill is sized for (CompactSlots.sides + sideWidth) agree, and neither is past its allowance.
 */
@RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
@Config(sdk = [35])
class PillLengthRuleTest {

    private val h = 36.dp
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val density = Density(1f, 1f)
    private val measurer = TextMeasurer(createFontFamilyResolver(context), density, LayoutDirection.Ltr)
    private val type = IslandType(expandedScale = 1f)

    private fun width(text: String, style: TextStyle): Dp =
        CompactFit.measure(measurer, density, text, style, squeeze = false).dp

    /** The widest a value side may be: an hours timer at value size, plus the end pad. */
    private val valueMax: Dp
        get() = width("00:00:00", CompactText.value(type)) + CompactSlots.TEXT_END_PAD

    /** The widest a word side may be: the name allowance, plus the end pad. */
    private val nameMax: Dp = CompactSlots.NAME_MAX + CompactSlots.TEXT_END_PAD

    private fun notifications(): List<Pair<String, NotificationInfo>> {
        val now = IslandClock.wallMs()
        val demos = LiveActivityTester.Demo.entries.map { "demo ${it.name}" to LiveActivityTester.demoNotification(it, now) }
        val fixtures = listOf(
            "message" to IslandFixtures.message(),
            "incoming call" to IslandFixtures.incomingCall,
            "answered call" to IslandFixtures.answeredCall,
            "recorder" to IslandFixtures.recorder,
            "timer" to IslandFixtures.timer,
            "app timer" to IslandFixtures.appTimer(),
            "alarm" to IslandFixtures.alarmRinging,
            "time's up" to IslandFixtures.timesUp,
            "ride" to IslandFixtures.ride,
            "score" to IslandFixtures.score,
        )
        // What apps may send: long chips with and without digits, a long name, an hours timer
        val hostile = listOf(
            "long chip with digits" to IslandFixtures.ride.copy(shortCriticalText = "Gate B12 boarding now"),
            "long chip, words" to IslandFixtures.ride.copy(shortCriticalText = "Arriving very soon"),
            "long first name" to IslandFixtures.message().copy(title = "Maximilianus Augustinus"),
            "hours timer" to IslandFixtures.timer.copy(liveTimerBaseMs = now + 10 * 3_600_000L),
            "long alarm label" to IslandFixtures.alarmRinging.copy(title = "Wake up for the early meeting", text = "Wake up for the early meeting"),
        )
        return demos + fixtures + hostile
    }

    @Test
    fun everyNotificationPill_staysWithinTheRule() {
        val broken = mutableListOf<String>()
        for ((name, n) in notifications()) {
            val spec = LegacySpecMapper.fromNotification(n)
            val sides = CompactSlots.sides(IslandPriority.POP_NOTIFICATION, null, n, ScreenRecordingState(), h)
            val side = CompactSlots.sideWidth(sides, maxSide = CompactSlots.TEXT_SIDE_MAX, type = type) { t, s -> width(t, s) }

            val drawn = spec.compactTrailing
            if (drawn is Slot.Text) {
                // The pill draws a value only when it is sized as one, and only a short one
                if (drawn.numeric != sides.trailValue) broken += "$name: draws \"${drawn.text}\" as ${if (drawn.numeric) "a value" else "a word"}, sized as ${if (sides.trailValue) "a value" else "a word"}"
                if (drawn.numeric && !CompactSlots.isValue(drawn.text)) broken += "$name: \"${drawn.text}\" is too long for value size"
            }
            val limit = if (sides.trailValue) valueMax else nameMax
            if (side > limit + 0.5.dp) broken += "$name: side ${side.value} dp, allowed ${limit.value} dp (\"${sides.trailText}\")"
        }
        assertTrue(broken.joinToString("\n"), broken.isEmpty())
    }

    @Test
    fun theOtherPills_showOnlyShortValues() {
        val rec = ScreenRecordingState(isRecording = true, durationSeconds = 10 * 3600L)
        for (p in listOf(IslandPriority.CALL, IslandPriority.SCREEN_RECORDING, IslandPriority.FLASHLIGHT, IslandPriority.PROGRESS)) {
            val sides = CompactSlots.sides(p, null, IslandFixtures.progress(100), rec, h)
            val text = sides.trailText ?: continue
            assertTrue("$p: \"$text\"", sides.trailValue && CompactSlots.isValue(text))
            val side = CompactSlots.sideWidth(sides, maxSide = CompactSlots.TEXT_SIDE_MAX, type = type) { t, s -> width(t, s) }
            assertTrue("$p: side ${side.value} dp", side <= valueMax + 0.5.dp)
        }
    }

    @Test
    fun timesUp_isAWord_andFadesLikeAName() {
        val sides = CompactSlots.sides(IslandPriority.POP_NOTIFICATION, null, IslandFixtures.timesUp, ScreenRecordingState(), h)
        assertEquals("Time's up", sides.trailText)
        assertEquals(false, sides.trailValue)
    }
}
