package com.droidbubble.app.sources

/** One `AudioRecordingConfiguration`, reduced to what the rules need. */
data class MicConfig(val sessionId: Int, val silenced: Boolean)

/** A7.8: is another app using the microphone? */
object MicPrivacyRules {
    /**
     * True when at least one configuration is not silenced and not ours. [ownSessionIds] are the
     * `clientAudioSessionId`s of our own `AudioRecord` and `Visualizer`. Session 0 means
     * "unspecified" (`AUDIO_SESSION_ID_GENERATE`), so it can never be proven ours and is never
     * matched against [ownSessionIds].
     */
    fun micInUse(configs: Collection<MicConfig>, ownSessionIds: Set<Int>): Boolean =
        configs.any { c -> !c.silenced && (c.sessionId == 0 || c.sessionId !in ownSessionIds) }
}

/**
 * A7.8: camera in use, from `onCameraUnavailable` / `onCameraAvailable`.
 *
 * - A camera counts as in use only once it has been unavailable for [debounceMs]. This also covers
 *   the burst of initial callbacks at registration, and the brief open of a face unlock.
 * - Nothing is in use while the keyguard is locked. When it unlocks, every camera that is still
 *   unavailable starts its debounce again from the unlock moment, so a camera that went
 *   unavailable while locked only appears if it is still busy [debounceMs] after the unlock.
 *
 * No timers here: after each event call [nextCheckAtMs] and then [inUse] at that time.
 * A clock that goes backwards just delays the pill.
 */
class CameraPrivacyRules(
    private val debounceMs: Long = DEBOUNCE_MS,
    locked: Boolean = false,
) {
    private val sinceMs = HashMap<String, Long>()
    private var locked = locked

    fun onUnavailable(cameraId: String, nowMs: Long) {
        val since = sinceMs[cameraId]
        // Keep the earliest time, unless it is in the future (clock went backwards).
        if (since == null || since > nowMs) sinceMs[cameraId] = nowMs
    }

    fun onAvailable(cameraId: String) {
        sinceMs.remove(cameraId)
    }

    fun onKeyguardChanged(isLocked: Boolean, nowMs: Long) {
        if (locked && !isLocked) {
            for (id in sinceMs.keys.toList()) sinceMs[id] = nowMs
        }
        locked = isLocked
    }

    /** True when the camera pill should show at [nowMs]. */
    fun inUse(nowMs: Long): Boolean =
        !locked && sinceMs.values.any { nowMs - it >= debounceMs }

    /** When to call [inUse] next, or null if nothing is waiting on a debounce. */
    fun nextCheckAtMs(nowMs: Long): Long? {
        if (locked) return null
        return sinceMs.values.map { it + debounceMs }.filter { it > nowMs }.minOrNull()
    }

    companion object {
        const val DEBOUNCE_MS = 1_500L
    }
}
