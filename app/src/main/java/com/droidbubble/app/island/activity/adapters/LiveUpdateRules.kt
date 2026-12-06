package com.droidbubble.app.island.activity.adapters

import com.droidbubble.app.island.activity.text.Digits

/**
 * A3.3: the pure rules behind Live Updates: whether a notification counts as promoted, which chip
 * its trailing slot shows, and a status signature that ignores ETA digits. No text is formatted
 * here: [Chip] carries numbers, and the presentation formats them for the user's locale.
 */
object LiveUpdateRules {

    /** `Notification.FLAG_PROMOTED_ONGOING` (API 36); the system sets it. */
    const val FLAG_PROMOTED_ONGOING = 0x40000

    /** A countdown further away than this is not an ETA chip (a stale or junk `when`). */
    const val MAX_COUNTDOWN_MINUTES = 24 * 60

    data class PromotionInput(
        val sdk: Int,
        val flags: Int,
        /** Below API 36: the ongoing + tracking-package heuristic (B4), worked out by the caller. */
        val ongoingTrackingHeuristic: Boolean,
        val isColorized: Boolean,
        val hasCustomView: Boolean,
        val isGroupSummary: Boolean,
        /** The channel's importance is IMPORTANCE_MIN. */
        val importanceMin: Boolean,
    )

    /**
     * Colorized, custom-view, group-summary and IMPORTANCE_MIN notifications are never promoted
     * (the platform's own rules). From API 36 the platform flag decides; below it, only the
     * heuristic passed in.
     */
    fun isPromoted(i: PromotionInput): Boolean {
        if (i.isColorized || i.hasCustomView || i.isGroupSummary || i.importanceMin) return false
        return if (i.sdk >= 36) (i.flags and FLAG_PROMOTED_ONGOING) != 0 else i.ongoingTrackingHeuristic
    }

    /** What the compact trailing slot shows. Numbers and the app's own text only. */
    sealed interface Chip {
        /** `android.shortCriticalText`, as the app wrote it (trimmed). */
        data class Text(val text: String) : Chip
        /** A `when` countdown, in whole minutes (at least 1). */
        data class Minutes(val minutes: Int) : Chip
        /** Progress as a percentage, 0 to 100. */
        data class Percent(val percent: Int) : Chip
    }

    /**
     * In order: [shortCriticalText] if not blank; a future `when` as minutes; the progress
     * percentage. Null if none applies.
     *
     * Minutes rule: milliseconds / 60000, rounded half up, never below 1 for a future time. So
     * 90 s is 2 min, 5 min is 5, 20 s is 1. A `when` that is now or in the past gives no chip
     * (null from [minutesUntil]), as does one beyond [MAX_COUNTDOWN_MINUTES]. A chronometer
     * notification ([showsChronometer]) draws its own timer, so its `when` is not read as an ETA.
     */
    fun chooseChip(
        shortCriticalText: String?,
        whenMs: Long,
        showWhen: Boolean,
        showsChronometer: Boolean,
        nowMs: Long,
        progress: Int,
        progressMax: Int,
        indeterminate: Boolean,
    ): Chip? {
        shortCriticalText?.trim()?.takeIf { it.isNotEmpty() }?.let { return Chip.Text(it) }
        if (showWhen && !showsChronometer) {
            minutesUntil(whenMs, nowMs)?.let { return Chip.Minutes(it) }
        }
        percent(progress, progressMax, indeterminate)?.let { return Chip.Percent(it) }
        return null
    }

    /** See [chooseChip] for the rounding. Null for the past, for "now", for no `when`, or too far. */
    fun minutesUntil(whenMs: Long, nowMs: Long): Int? {
        if (whenMs <= 0L || whenMs <= nowMs) return null
        val ms = whenMs - nowMs
        val minutes = ((ms + 30_000L) / 60_000L).coerceAtLeast(1L)
        return if (minutes > MAX_COUNTDOWN_MINUTES) null else minutes.toInt()
    }

    /** Whole percent, rounded down; null when indeterminate or without a usable max. */
    fun percent(progress: Int, progressMax: Int, indeterminate: Boolean): Int? {
        if (indeterminate || progressMax <= 0 || progress < 0) return null
        return (progress.toLong() * 100 / progressMax).toInt().coerceIn(0, 100)
    }

    private val DIGIT_RUN = Regex("""\p{Nd}+""")
    private val SPACES = Regex("""\s+""")

    /**
     * A signature of the status text with every number masked, so a ride that was dismissed on
     * "Driver arriving" stays dismissed when the ETA ticks from 5 to 4 min, and comes back on
     * "Driver arrived". Digit runs in any script become one "#". Words are kept exactly as the app
     * wrote them. Pass the status lines, not the chip text.
     */
    fun statusSignature(vararg parts: String?): String =
        parts.mapNotNull { it?.takeIf { s -> s.isNotBlank() } }
            .joinToString("|") { masked(it) }

    private fun masked(s: String): String =
        SPACES.replace(DIGIT_RUN.replace(Digits.normalizeDigits(s), "#"), " ").trim()
}
