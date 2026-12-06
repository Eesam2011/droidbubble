package com.droidbubble.app.island.activity

import com.droidbubble.app.island.activity.adapters.LiveUpdateRules
import com.droidbubble.app.island.activity.adapters.LiveUpdateRules.Chip
import com.droidbubble.app.island.activity.adapters.LiveUpdateRules.PromotionInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A3.3: promotion eligibility, the chip order, the minutes rule and the masked signature. */
class LiveUpdateRulesTest {

    private val now = 1_800_000_000_000L
    private val promoted = LiveUpdateRules.FLAG_PROMOTED_ONGOING

    private fun input(
        sdk: Int = 36, flags: Int = promoted, heuristic: Boolean = false, colorized: Boolean = false,
        custom: Boolean = false, summary: Boolean = false, min: Boolean = false,
    ) = PromotionInput(sdk, flags, heuristic, colorized, custom, summary, min)

    @Test
    fun api36UsesThePlatformFlag() {
        assertTrue(LiveUpdateRules.isPromoted(input()))
        assertFalse(LiveUpdateRules.isPromoted(input(flags = 0)))
        // the heuristic is ignored once the platform decides
        assertFalse(LiveUpdateRules.isPromoted(input(flags = 0, heuristic = true)))
    }

    @Test
    fun belowApi36OnlyTheHeuristicCounts() {
        assertTrue(LiveUpdateRules.isPromoted(input(sdk = 35, flags = 0, heuristic = true)))
        assertFalse(LiveUpdateRules.isPromoted(input(sdk = 35, flags = promoted, heuristic = false)))
    }

    @Test
    fun exclusionsWinOnEveryLevel() {
        for (sdk in listOf(29, 35, 36)) {
            val base = input(sdk = sdk, heuristic = true)
            assertFalse(LiveUpdateRules.isPromoted(base.copy(isColorized = true)))
            assertFalse(LiveUpdateRules.isPromoted(base.copy(hasCustomView = true)))
            assertFalse(LiveUpdateRules.isPromoted(base.copy(isGroupSummary = true)))
            assertFalse(LiveUpdateRules.isPromoted(base.copy(importanceMin = true)))
            assertTrue(LiveUpdateRules.isPromoted(base))
        }
    }

    private fun chip(
        critical: String? = null, whenMs: Long = 0L, showWhen: Boolean = true, chrono: Boolean = false,
        progress: Int = -1, max: Int = 0, indeterminate: Boolean = false,
    ) = LiveUpdateRules.chooseChip(critical, whenMs, showWhen, chrono, now, progress, max, indeterminate)

    @Test
    fun shortCriticalTextWinsOverEverything() {
        assertEquals(Chip.Text("5 min"), chip(critical = " 5 min ", whenMs = now + 600_000, progress = 10, max = 100))
    }

    @Test
    fun blankCriticalTextFallsThrough() {
        assertEquals(Chip.Minutes(10), chip(critical = "  ", whenMs = now + 600_000))
    }

    @Test
    fun countdownMinutes() {
        assertEquals(Chip.Minutes(2), chip(whenMs = now + 90_000))
        assertEquals(Chip.Minutes(5), chip(whenMs = now + 5 * 60_000))
        assertEquals(Chip.Minutes(1), chip(whenMs = now + 20_000))
        assertEquals(Chip.Minutes(1), chip(whenMs = now + 89_999 - 30_000))
        assertEquals(Chip.Minutes(1), chip(whenMs = now + 1))
    }

    @Test
    fun pastOrNowWhenGivesNoMinutes() {
        assertNull(LiveUpdateRules.minutesUntil(now - 1, now))
        assertNull(LiveUpdateRules.minutesUntil(now, now))
        assertNull(LiveUpdateRules.minutesUntil(0L, now))
        assertNull(chip(whenMs = now - 60_000))
    }

    @Test
    fun pastWhenFallsThroughToProgress() {
        assertEquals(Chip.Percent(40), chip(whenMs = now - 60_000, progress = 40, max = 100))
    }

    @Test
    fun countdownIsSkippedWithoutShowWhenOrWithAChronometer_andWhenFarAway() {
        assertNull(chip(whenMs = now + 600_000, showWhen = false))
        assertNull(chip(whenMs = now + 600_000, chrono = true))
        assertNull(chip(whenMs = now + 48L * 60 * 60_000))
        assertEquals(Chip.Minutes(24 * 60), chip(whenMs = now + 24L * 60 * 60_000))
    }

    @Test
    fun progressPercent() {
        assertEquals(Chip.Percent(40), chip(progress = 40, max = 100))
        assertEquals(Chip.Percent(33), chip(progress = 1, max = 3))
        assertEquals(Chip.Percent(100), chip(progress = 150, max = 100))
        assertNull(chip(progress = 40, max = 100, indeterminate = true))
        assertNull(chip(progress = 40, max = 0))
        assertNull(chip(progress = -1, max = 100))
        assertNull(chip())
    }

    @Test
    fun signatureIgnoresEtaDigitsInAnyScript() {
        val a = LiveUpdateRules.statusSignature("Driver arriving", "Arriving in 5 min")
        val b = LiveUpdateRules.statusSignature("Driver arriving", "Arriving in 4 min")
        assertEquals(a, b)
        assertEquals(
            LiveUpdateRules.statusSignature("طلبك في الطريق", "سيصل خلال 15 دقيقة"),
            LiveUpdateRules.statusSignature("طلبك في الطريق", "سيصل خلال ٩ دقيقة"),
        )
        assertEquals(
            LiveUpdateRules.statusSignature("a", "10:45"),
            LiveUpdateRules.statusSignature("a", "٢٣:٠٥"),
        )
    }

    @Test
    fun signatureChangesWithTheWords() {
        assertNotEquals(
            LiveUpdateRules.statusSignature("Driver arriving", "5 min"),
            LiveUpdateRules.statusSignature("Driver arrived", "5 min"),
        )
    }

    @Test
    fun signatureSkipsBlankPartsAndKeepsShape() {
        assertEquals("Driver arriving|Arriving in #", LiveUpdateRules.statusSignature("Driver arriving", null, "  ", "Arriving   in 5"))
        assertEquals("", LiveUpdateRules.statusSignature(null, ""))
    }
}
