package com.droidbubble.app.island

/**
 * Code-level switches for changes that may need a quick way back for one release. Not settings:
 * nothing in the app's UI shows them.
 */
object IslandFlags {
    /**
     * A2.2: the scene orders activities with the tiered arbiter (A2.1). False keeps the old walk
     * over the user's drag order (with calls and priority apps first).
     *
     * Off until the owner approves the new order with before/after screenshots: it changes which
     * activity leads the pill (a recorder or timer ahead of music, a message after the torch). When
     * turning it on, re-record the S1 goldens (media_recorder_download is the one state that
     * changes) and drop the flag after a release.
     */
    @Volatile
    @JvmField
    var tieredArbiter: Boolean = false

    /**
     * A5.2: while locked, the island follows the lock screen's privacy (Redaction): secret
     * notifications hidden, private ones as their public version when sensitive content is off,
     * no reply or buttons on messages. Off until the owner approves the redacted card.
     */
    @Volatile
    @JvmField
    var lockScreenRedaction: Boolean = false

    /** A3.2: verification / screening line and the app's mute button on the call card. */
    @Volatile
    @JvmField
    var callControls: Boolean = false

    /** A3.3: a Live Update's `when` countdown as "5 min" when it has no chip of its own. */
    @Volatile
    @JvmField
    var liveUpdateMinutes: Boolean = false

    /** A3.5: the ProgressStyle journey (segments, milestones) in the tracking row and download card. */
    @Volatile
    @JvmField
    var journeyBar: Boolean = false

    /**
     * A3.6: navigation shows as a live tracking row (turn arrow, instruction, ETA, distance chip)
     * instead of an indeterminate download card.
     */
    @Volatile
    @JvmField
    var navigationRow: Boolean = false
}
