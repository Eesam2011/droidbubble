package com.droidbubble.app.island

import android.app.NotificationManager.Policy
import org.junit.Assert.assertEquals
import org.junit.Test

/** C4.4: the full truth table of [DndPolicy.decide]. */
@Suppress("DEPRECATION")
class DndPolicyTest {

    private val peek = Policy.SUPPRESSED_EFFECT_PEEK
    private val bar = Policy.SUPPRESSED_EFFECT_STATUS_BAR
    private val all = DndDecision.AllowAll

    @Test
    fun dndOff_allowsEverything() {
        for (matches in listOf(true, false)) for (fx in listOf(0, peek, bar, peek or bar)) for (live in listOf(true, false)) {
            assertEquals(all, DndPolicy.decide(false, matches, fx, live))
        }
    }

    @Test
    fun dndOn_matching_allowsEverything() {
        for (fx in listOf(0, peek, bar, peek or bar)) for (live in listOf(true, false)) {
            assertEquals(all, DndPolicy.decide(true, true, fx, live))
        }
    }

    @Test
    fun dndOn_notMatching_peekSuppressed_noPopInExpandOrSpeech_butCompact() {
        val d = DndPolicy.decide(true, false, peek, false)
        assertEquals(DndDecision(showCompact = true, allowPopIn = false, allowAutoExpand = false, allowSoundAndSpeech = false), d)
    }

    @Test
    fun dndOn_notMatching_statusBarToo_hidesCompact() {
        val d = DndPolicy.decide(true, false, peek or bar, false)
        assertEquals(DndDecision(showCompact = false, allowPopIn = false, allowAutoExpand = false, allowSoundAndSpeech = false), d)
    }

    @Test
    fun dndOn_notMatching_onlyStatusBar_hidesCompactButKeepsPopInFlags() {
        val d = DndPolicy.decide(true, false, bar, false)
        assertEquals(DndDecision(showCompact = false, allowPopIn = true, allowAutoExpand = true, allowSoundAndSpeech = true), d)
    }

    @Test
    fun ongoingLive_alwaysKeepsCompact() {
        for (fx in listOf(0, peek, bar, peek or bar)) {
            assertEquals(true, DndPolicy.decide(true, false, fx, true).showCompact)
        }
        // ...but a blocked live activity still gets no pop-in
        val d = DndPolicy.decide(true, false, peek or bar, true)
        assertEquals(DndDecision(showCompact = true, allowPopIn = false, allowAutoExpand = false, allowSoundAndSpeech = false), d)
    }

    @Test
    fun noEffectsReported_fallsBackToMatchesAlone() {
        // like PEEK suppressed, but the compact pill stays
        assertEquals(
            DndDecision(showCompact = true, allowPopIn = false, allowAutoExpand = false, allowSoundAndSpeech = false),
            DndPolicy.decide(true, false, 0, false),
        )
        assertEquals(all, DndPolicy.decide(true, true, 0, false))
    }

    @Test
    fun unrelatedEffectBits_areNotPeek() {
        val d = DndPolicy.decide(true, false, Policy.SUPPRESSED_EFFECT_LIGHTS, false)
        assertEquals(all, d)
    }
}
