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

    /**
     * A7.2-A7.8: the new system sources (low battery, "Charged", charge time left, a Bluetooth
     * device's name, type and battery, VPN, the mic and camera in use). Off: their receivers and
     * callbacks aren't registered, because nothing draws them until the owner approves the looks.
     * The Bluetooth de-duplication and cooldown (A7.3) apply either way.
     */
    @Volatile
    @JvmField
    var systemSources: Boolean = false

    /**
     * A7.9: on Android 15+, a screen recording is also detected by the platform callback (within a
     * second, in any language); the recorder's notification stays the fallback and owns the stop
     * button. Off until it has been checked on a phone.
     */
    @Volatile
    @JvmField
    var screenRecordingCallback: Boolean = false

    /**
     * A9.1: the recorder waveform stops opening the microphone and moves with the existing wobble
     * while another app records (the A7.8 callback when systemSources is on, else the card's own
     * state). Off: today's real mic level. A motion change, so it waits for the owner.
     */
    @Volatile
    @JvmField
    var waveformWithoutMic: Boolean = false
}
