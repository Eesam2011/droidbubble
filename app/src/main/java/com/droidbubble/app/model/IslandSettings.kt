package com.droidbubble.app.model

val DEFAULT_FEATURE_PRIORITIES = listOf(
    "CALL",
    "MEDIA",
    "PROGRESS",
    "RECORDING",
    "NOTIFICATION",
    "FLASHLIGHT"
)

/** Feature keys that older versions stored but the app no longer has. Dropped when settings load. */
val REMOVED_FEATURE_KEYS = setOf("TIMER", "FPS", "WEATHER", "NETWORK_SPEED")

/**
 * Reads the stored comma-separated activity order. Removed features are dropped, and features
 * added since the value was stored are appended in their default order.
 */
fun parseFeaturePriorities(stored: String?): List<String> {
    if (stored == null) return DEFAULT_FEATURE_PRIORITIES
    val list = stored.split(",").map { it.trim() }.filter { it.isNotBlank() && it !in REMOVED_FEATURE_KEYS }.distinct()
    val set = list.toSet()
    return list + DEFAULT_FEATURE_PRIORITIES.filter { it !in set }
}

data class IslandSettings(
    val isEnabled: Boolean = true,
    val widthDp: Int = 180,
    val heightDp: Int = 36,
    val topOffsetDp: Int = 12,
    val horizontalOffsetDp: Int = 0,
    // V1.2: "Fit to camera". With a usable cutout the pill centres on the lens and these deltas
    // fine-tune it (fractional: a migrated pill must not move by a rounding); the three absolute
    // fields above stay as the manual mode and the rollback path.
    val autoCalibrate: Boolean = true,
    val topOffsetDeltaDp: Float = 0f,
    val horizontalOffsetDeltaDp: Float = 0f,
    val heightDeltaDp: Float = 0f,
    val calibrationMigrated: Boolean = false,
    // Expanded cards fade from black to clear over a blur of what's behind them
    val liquidGlassCards: Boolean = false,
    val isLeftCutout: Boolean = false,
    /**
     * V6.1: the thin line around the island. OFF by default, so the borderless black island stays
     * the look; AUTO draws it on dark wallpapers and in night mode; high contrast always draws it.
     */
    val keylineMode: KeylineMode = KeylineMode.OFF,
    val outlineColorArgb: Long = 0x33FFFFFF, // Sleek translucent silver
    val outlineThicknessDp: Float = 1.5f,
    val expandedScale: Float = 1.1f,
    val hapticsEnabled: Boolean = true,
    val showCalls: Boolean = true,
    val showMedia: Boolean = true,
    val showNotifications: Boolean = false,
    /** Calls aside, live activities (timers, alarms, recorders, rides, scores): on by default (B3.1, D5). */
    val showLiveActivities: Boolean = true,
    val showLiveProgress: Boolean = true,
    val showScreenRecording: Boolean = true,
    val showFlashlight: Boolean = true,
    val showBluetooth: Boolean = true,
    val showWifi: Boolean = true,
    val showCharging: Boolean = true,
    val showRingerMode: Boolean = true,
    val showInLandscape: Boolean = false,
    // Accessibility: brighter secondary text, stronger controls and an outline around the island
    val highContrast: Boolean = false,
    // Accessibility: read "Time's up", alarms and the caller's name aloud
    val spokenAlerts: Boolean = false,
    // A2.4: the "+N" counter beside the bubble when more activities are waiting
    val showOverflowCounter: Boolean = true,
    // Mute mode: the island shows calls and alarms only
    val muteMode: Boolean = false,
    // Accessibility: no bounces, stretches or shakes; shapes move without overshoot and content fades (M5)
    val reduceMotion: Boolean = false,
    val animationSpeed: Float = 0.7f,
    val blockedPackages: Set<String> = emptySet(),
    // Apps whose notifications take over the main pill (e.g. WhatsApp while music plays)
    val priorityApps: Set<String> = emptySet(),
    /** A8.1: ongoing notification channels shown as live activities, as `packageName|channelId`. */
    val pinnedChannels: Set<String> = emptySet(),
    val restartOnBoot: Boolean = true,
    val bubbleEffectEnabled: Boolean = true,
    val dismissMediaOnPause: Boolean = false,
    val alwaysShowPill: Boolean = false,
    val autoDismissNotifications: Boolean = false,
    /** D2.2: a new message opens its card for a moment, then shrinks back to the pill. */
    val peekNewMessages: Boolean = true,
    val blurredAlbumArtBackground: Boolean = false,
    val hideOnLockScreen: Boolean = false,
    // D5.1: the user's motion curves by feel (seconds at speed 1, bounce); see CurveMigration
    val expandDuration: Float = CurveMigration.DROID.expand.duration,
    val expandBounce: Float = CurveMigration.DROID.expand.bounce,
    val collapseDuration: Float = CurveMigration.DROID.collapse.duration,
    val collapseBounce: Float = CurveMigration.DROID.collapse.bounce,
    val appearDuration: Float = CurveMigration.DROID.appear.duration,
    val appearBounce: Float = CurveMigration.DROID.appear.bounce,
    val splitDuration: Float = CurveMigration.DROID.split.duration,
    val splitBounce: Float = CurveMigration.DROID.split.bounce,
    val featurePriorities: List<String> = DEFAULT_FEATURE_PRIORITIES,
    // "PILL": floating capsule around the camera. "NOTCH": attached to the top edge of the screen.
    val islandStyle: String = STYLE_PILL,
    /**
     * F5.4 (decision D7): a hidden trial. On, the open card's window is an envelope around the
     * cards instead of the whole screen, and a tap outside it collapses through ACTION_OUTSIDE.
     * Off by default; only a debug build shows the switch.
     */
    val envelopeWindowTrial: Boolean = false,
    /**
     * Cards that shouldn't be swiped away by accident (screen recording, and a download in the
     * second card) move a fraction of the finger. Off: every card follows the finger 1:1.
     */
    val swipeResistance: Boolean = true,
    /** C1.2: optional setup items the user chose "Not now" for. Required items are never in here. */
    val skippedPermissions: Set<String> = emptySet(),
    /**
     * A6.2: what shows while a game, the camera or a fullscreen video is up: FULLSCREEN_ALWAYS
     * (as before), FULLSCREEN_CALLS_ALARMS (ringing calls, alarms and ongoing calls only) or
     * FULLSCREEN_HIDE. The plan's default is calls and alarms; it stays ALWAYS until the owner
     * approves the change and its settings row.
     */
    val fullscreenPolicy: String = FULLSCREEN_ALWAYS,
) {
    val isNotch: Boolean get() = islandStyle == STYLE_NOTCH

    /** The window the open card gets (F5.4). [ExpandWindowStrategy.MATCH_PARENT] unless the trial is on. */
    val expandWindowStrategy: ExpandWindowStrategy
        get() = if (envelopeWindowTrial) ExpandWindowStrategy.ENVELOPE else ExpandWindowStrategy.MATCH_PARENT

    companion object {
        const val STYLE_PILL = "PILL"
        const val STYLE_NOTCH = "NOTCH"

        /** Unknown / missing stored values fall back to the pill. */
        fun normalizeStyle(value: String?): String = if (value == STYLE_NOTCH) STYLE_NOTCH else STYLE_PILL

        const val FULLSCREEN_ALWAYS = "ALWAYS"
        const val FULLSCREEN_CALLS_ALARMS = "CALLS_ALARMS"
        const val FULLSCREEN_HIDE = "HIDE"

        /** A6.2: unknown or missing stored values keep the island as before. */
        fun normalizeFullscreen(value: String?): String = when (value) {
            FULLSCREEN_CALLS_ALARMS, FULLSCREEN_HIDE -> value
            else -> FULLSCREEN_ALWAYS
        }
    }
}

/** V6.1: when the island draws its keyline. Stored by name; [KeylineMode.OFF] for unknown values. */
enum class KeylineMode {
    OFF, AUTO, ALWAYS;

    companion object {
        /** A stored name, or before V6.1 the old on/off switch (true → ALWAYS, so nobody's look changes). */
        fun read(stored: String?, legacyShowOutline: Boolean?): KeylineMode =
            entries.firstOrNull { it.name == stored } ?: if (legacyShowOutline == true) ALWAYS else OFF
    }
}

/** F5.4: the overlay window while a card is open. MATCH_PARENT is the default (decision D7). */
enum class ExpandWindowStrategy { MATCH_PARENT, ENVELOPE }
