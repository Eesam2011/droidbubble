package com.droidbubble.app.island

import android.app.NotificationManager.Policy
import com.droidbubble.app.model.NotificationInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** C4.4: while Do Not Disturb is on, the island follows the notification's DND verdict. */
@OptIn(ExperimentalCoroutinesApi::class)
class DndStateTest {

    private val scheduler = TestCoroutineScheduler()

    private fun msg(
        key: String = "m", matches: Boolean = true, effects: Int = 0,
        timer: Boolean = false,
    ) = NotificationInfo(
        key = key, packageName = "com.whatsapp", appName = "WhatsApp", title = "Sam", text = "Hi $key",
        dndMatches = matches, dndSuppressedEffects = effects,
        isOngoing = timer, liveTimerBaseMs = if (timer) 1_000L else 0L,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher(scheduler))
        IslandStateManager.resetForTest()
        IslandStateManager.nowMs = { scheduler.currentTime }
        IslandStateManager.peekBanners = true
        IslandStateManager.dndActiveProvider = { true }
    }

    @After
    fun tearDown() {
        IslandStateManager.resetForTest()
        IslandStateManager.nowMs = { System.nanoTime() / 1_000_000L }
        Dispatchers.resetMain()
    }

    @Suppress("DEPRECATION")
    private val peek = Policy.SUPPRESSED_EFFECT_PEEK

    @Suppress("DEPRECATION")
    private val bar = Policy.SUPPRESSED_EFFECT_STATUS_BAR

    @Test
    fun suppressedMessage_updatesState_butNoPopInOrPeek() {
        IslandStateManager.updateNotification(msg(matches = false, effects = peek))
        assertNotNull(IslandStateManager.activeNotification.value)
        assertFalse(IslandStateManager.isPopInActive.value)
        assertFalse(IslandStateManager.isExpanded.value)
        assertFalse(IslandStateManager.isPeeking.value)
    }

    @Test
    fun allowedMessage_duringDnd_popsInAndPeeks() {
        IslandStateManager.updateNotification(msg(matches = true, effects = peek))
        assertTrue(IslandStateManager.isPopInActive.value)
        assertTrue(IslandStateManager.isExpanded.value)
    }

    @Test
    fun dndOff_suppressedFlagsAreIgnored() {
        IslandStateManager.dndActiveProvider = { false }
        IslandStateManager.updateNotification(msg(matches = false, effects = peek))
        assertTrue(IslandStateManager.isPopInActive.value)
    }

    @Test
    fun statusBarSuppressed_isNotShown() {
        IslandStateManager.updateNotification(msg(matches = false, effects = peek or bar))
        assertNull(IslandStateManager.activeNotification.value)
    }

    @Test
    fun runningTimer_staysInCompact() {
        IslandStateManager.updateNotification(msg(matches = false, effects = peek or bar, timer = true))
        assertNotNull(IslandStateManager.activeNotification.value)
        assertFalse(IslandStateManager.isPopInActive.value)
        assertFalse(IslandStateManager.isExpanded.value)
    }

    @Test
    fun blockedCaller_showsCompactOnly_allowedCallerExpands() {
        val call = msg(key = "call").copy(isCall = true, isIncomingCall = true, dndMatches = false, dndSuppressedEffects = peek)
        IslandStateManager.updateNotification(call)
        assertNotNull(IslandStateManager.activeNotification.value)
        assertFalse(IslandStateManager.isExpanded.value)

        IslandStateManager.resetForTest()
        IslandStateManager.dndActiveProvider = { true }
        IslandStateManager.updateNotification(call.copy(dndMatches = true))
        assertTrue(IslandStateManager.isExpanded.value)
    }

    @Test
    fun decisionForSpokenAlerts_followsTheSameRule() {
        assertFalse(IslandStateManager.dndDecisionFor(msg(matches = false, effects = peek)).allowSoundAndSpeech)
        assertEquals(true, IslandStateManager.dndDecisionFor(msg(matches = true, effects = peek)).allowSoundAndSpeech)
    }
}
