package com.droidbubble.app.island.activity.adapters

import com.droidbubble.app.island.activity.controls.ActionSnapshot
import com.droidbubble.app.island.activity.controls.ControlRole

/** A3.2: where a call is, from CallStyle's `android.callType`. */
enum class CallState { RINGING, ONGOING, SCREENING, UNKNOWN }

/** A3.2: an action together with the role A4.1 resolved for it. */
data class ResolvedAction(val action: ActionSnapshot, val role: ControlRole)

/** A3.2: what the call card needs, as plain data. [extraControls] has at most 2 entries. */
data class CallInfo(
    val state: CallState,
    val isVideo: Boolean,
    /** `android.verificationText`, trimmed; null when absent or blank. Shown as the app wrote it. */
    val verificationText: String?,
    val extraControls: List<ResolvedAction>,
)

/**
 * A3.2: the pure part of the CallStyle adapter. Reads no Android classes; the adapter passes in
 * what SnapshotReader found. Nothing here produces user-visible text.
 */
object CallExtras {

    const val CALL_TYPE_INCOMING = 1
    const val CALL_TYPE_ONGOING = 2
    const val CALL_TYPE_SCREENING = 3
    const val MAX_EXTRA_CONTROLS = 2

    private const val CATEGORY_CALL = "call"

    fun read(
        callType: Int,
        isVideo: Boolean,
        verificationText: String?,
        hasAnswer: Boolean,
        hasDecline: Boolean,
        hasHangUp: Boolean,
        category: String?,
        actions: List<ResolvedAction>,
    ): CallInfo {
        val state = stateOf(callType, hasAnswer, hasDecline, hasHangUp, category)
        return CallInfo(
            state = state,
            isVideo = isVideo,
            verificationText = verificationText?.trim()?.takeIf { it.isNotEmpty() },
            extraControls = if (state == CallState.RINGING) emptyList() else extraControls(actions),
        )
    }

    /**
     * `callType` 1, 2 and 3 are taken as they are. For 0 or an unknown value, a notification in the
     * call category is guessed from its own buttons: answer and decline without hang-up is ringing,
     * hang-up without answer is ongoing. Anything else stays UNKNOWN.
     */
    fun stateOf(callType: Int, hasAnswer: Boolean, hasDecline: Boolean, hasHangUp: Boolean, category: String?): CallState =
        when (callType) {
            CALL_TYPE_INCOMING -> CallState.RINGING
            CALL_TYPE_ONGOING -> CallState.ONGOING
            CALL_TYPE_SCREENING -> CallState.SCREENING
            else -> when {
                category != CATEGORY_CALL -> CallState.UNKNOWN
                hasAnswer && hasDecline && !hasHangUp -> CallState.RINGING
                hasHangUp && !hasAnswer -> CallState.ONGOING
                else -> CallState.UNKNOWN
            }
        }

    /**
     * Up to [MAX_EXTRA_CONTROLS] of the app's own buttons: the first MUTE or UNMUTE, then the first
     * SPEAKER. Answer, decline and hang-up never qualify. If the row is too narrow the caller drops
     * the last one, so speaker goes before mute.
     */
    fun extraControls(actions: List<ResolvedAction>): List<ResolvedAction> {
        val mute = actions.firstOrNull { it.role == ControlRole.MUTE || it.role == ControlRole.UNMUTE }
        val speaker = actions.firstOrNull { it.role == ControlRole.SPEAKER }
        return listOfNotNull(mute, speaker).take(MAX_EXTRA_CONTROLS)
    }

    /** The call just went from ringing (or screening) to ongoing: remember this moment as the base. */
    fun isAnswered(previous: CallState?, now: CallState): Boolean =
        now == CallState.ONGOING && (previous == CallState.RINGING || previous == CallState.SCREENING)

    /**
     * The base of the ongoing-call duration, in wall-clock ms: `when` when the notification runs a
     * chronometer and `when` is set, else the time the call went from ringing to ongoing
     * ([transitionMs], null if we never saw it). Null means unknown: show no duration.
     */
    fun durationBase(showChronometer: Boolean, whenMs: Long, transitionMs: Long?): Long? =
        if (showChronometer && whenMs > 0L) whenMs else transitionMs
}
