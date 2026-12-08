package com.droidbubble.app.island

import android.app.NotificationManager.Policy

/** C4.4: what the island may do with one notification while Do Not Disturb is on. */
data class DndDecision(
    /** The notification may show in the compact pill. */
    val showCompact: Boolean,
    val allowPopIn: Boolean,
    val allowAutoExpand: Boolean,
    /** Haptics and spoken alerts for it. */
    val allowSoundAndSpeech: Boolean,
) {
    companion object {
        val AllowAll = DndDecision(showCompact = true, allowPopIn = true, allowAutoExpand = true, allowSoundAndSpeech = true)
    }
}

/**
 * C4.4: the island follows the user's Do Not Disturb settings. Pure.
 *
 * With DND off, or a notification the filter lets through, everything is allowed. Otherwise the
 * system's suppressed visual effects say what to hide: PEEK (no pop-in, no auto-expand, no haptic
 * or speech) and STATUS_BAR (not even in the compact pill). Some OEMs report no effects at all
 * (0): then `matches` alone decides, and a non-matching one is treated like PEEK suppressed. Ongoing live
 * activities (timer, navigation, recorder, media, a call in progress) always keep their compact pill.
 */
object DndPolicy {
    @Suppress("DEPRECATION")
    fun decide(dndActive: Boolean, matches: Boolean, suppressedEffects: Int, isOngoingLive: Boolean): DndDecision {
        if (!dndActive || matches) return DndDecision.AllowAll
        val peekSuppressed = suppressedEffects == 0 || suppressedEffects and Policy.SUPPRESSED_EFFECT_PEEK != 0
        val statusBarSuppressed = suppressedEffects and Policy.SUPPRESSED_EFFECT_STATUS_BAR != 0
        return DndDecision(
            showCompact = isOngoingLive || !statusBarSuppressed,
            allowPopIn = !peekSuppressed,
            allowAutoExpand = !peekSuppressed,
            allowSoundAndSpeech = !peekSuppressed,
        )
    }
}
