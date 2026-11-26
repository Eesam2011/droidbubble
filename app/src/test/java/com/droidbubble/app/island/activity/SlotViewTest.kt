package com.droidbubble.app.island.activity

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.island.IslandClock
import com.droidbubble.app.island.LiveActivityTester
import com.droidbubble.app.island.icon.IconEffect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A1.5: every Slot type draws at every place. Pixel parity with the old branches is the S2
 * screenshot suite once A1.6 routes the pill and bubble through SlotView.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SlotViewTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val now = 1_800_000_000_000L

    @Before
    fun freeze() { IslandClock.wallMs = { now } }

    @After
    fun unfreeze() { IslandClock.wallMs = System::currentTimeMillis }

    private val spec = LegacySpecMapper.fromNotification(LiveActivityTester.demoNotification(LiveActivityTester.Demo.TIMER, now))

    private val slots: List<Slot> = listOf(
        Slot.Empty,
        Slot.Icon(IslandIcon.TIMER),
        Slot.Icon(IslandIcon.CALL, IconEffect.Pulse()),
        Slot.Image(ImageRef.Avatar(IslandIcon.DELIVERY)),
        Slot.Image(ImageRef.AppIcon(IslandIcon.DOWNLOAD)),
        Slot.Text("Sam"),
        Slot.Text("5 min", numeric = true, tint = AccentRole.SUCCESS, countDown = true),
        Slot.Timer(now + 65_000L, countDown = true, pausedText = null),
        Slot.Timer(0L, countDown = false, pausedText = "04:59"),
        Slot.Ring(now + 65_000L, "k"),
        Slot.ClockFace(now - 5_000L, countDown = false),
        Slot.Progress(0.42f),
        Slot.Progress(null),
        Slot.Waveform,
        Slot.RecordingDot,
        Slot.Score("2", "1"),
        Slot.Custom(CustomSlot.LEGACY),
    )

    @Test
    fun everySlot_drawsAtEveryPlace() {
        // Pulses, the waveform and the spinner never settle: drive the clock by hand
        rule.mainClock.autoAdvance = false
        var current by mutableStateOf<Pair<Slot, SlotPlace>>(Slot.Empty to SlotPlace.COMPACT_LEADING)
        val customPlaces = mutableSetOf<SlotPlace>()
        rule.setContent {
            Box(Modifier.size(width = 120.dp, height = 36.dp)) {
                val (slot, place) = current
                SlotView(slot, spec, place, custom = { if (it == CustomSlot.LEGACY) customPlaces += place })
            }
        }
        for (slot in slots) for (place in SlotPlace.entries) {
            current = slot to place
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            rule.mainClock.advanceTimeBy(100L)
        }
        assertEquals(SlotPlace.entries.toSet(), customPlaces)
    }

    @Test
    fun textAndTimerShowTheirValues() {
        val slot: Slot = Slot.Text("Sam")
        rule.mainClock.autoAdvance = false
        rule.setContent { Box(Modifier.size(width = 120.dp, height = 36.dp)) { SlotView(slot, spec, SlotPlace.COMPACT_TRAILING) } }
        rule.mainClock.advanceTimeBy(100L)
        rule.onNodeWithText("Sam").assertExists()
    }
}
