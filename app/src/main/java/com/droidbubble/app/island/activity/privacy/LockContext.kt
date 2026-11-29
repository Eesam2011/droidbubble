package com.droidbubble.app.island.activity.privacy

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A5.1: the phone's lock-screen notification settings (Settings.Secure
 * `lock_screen_show_notifications` and `lock_screen_allow_private_notifications` [M], hidden key
 * names read with runCatching; unreadable means the Android default, show everything).
 */
data class LockScreenPolicy(
    /** "Show notifications on the lock screen" (off = hide all). */
    val showNotifications: Boolean = true,
    /** "Show sensitive content" (off = only public versions while locked). */
    val allowPrivate: Boolean = true,
)

/** A5.1: what the arbiter and the redaction (A5.2) need to know about the lock screen. */
data class LockContext(val locked: Boolean, val policy: LockScreenPolicy = LockScreenPolicy()) {
    companion object {
        val Unlocked = LockContext(locked = false)
        val Locked = LockContext(locked = true)
    }
}

/**
 * A5.1: the keyguard state, from the screen and unlock broadcasts. `KeyguardManager` is polled on
 * each event (addKeyguardLockedStateListener needs a permission we can't hold):
 * - screen off: locked if the keyguard is up (it can take a moment; [keyguardLocked] says),
 * - screen on: whatever the keyguard says (a phone without a lock goes straight to unlocked),
 * - user present: unlocked.
 */
object LockStateMachine {
    enum class Event { SCREEN_OFF, SCREEN_ON, USER_PRESENT }

    fun next(current: Boolean, event: Event, keyguardLocked: Boolean?): Boolean = when (event) {
        Event.USER_PRESENT -> false
        Event.SCREEN_OFF -> keyguardLocked ?: true
        Event.SCREEN_ON -> keyguardLocked ?: current
    }
}

/** A5.1: the lock-screen policy, kept current by the overlay service's settings observer. Main thread. */
object LockScreenPolicyHolder {
    private val _policy = MutableStateFlow(LockScreenPolicy())
    val policy: StateFlow<LockScreenPolicy> = _policy.asStateFlow()

    fun set(policy: LockScreenPolicy) {
        _policy.value = policy
    }

    /** Reads the two hidden keys (1 = on); a missing or unreadable key keeps Android's default. */
    fun read(secureInt: (String) -> Int?): LockScreenPolicy = LockScreenPolicy(
        showNotifications = runCatching { secureInt(KEY_SHOW) }.getOrNull()?.let { it != 0 } ?: true,
        allowPrivate = runCatching { secureInt(KEY_PRIVATE) }.getOrNull()?.let { it != 0 } ?: true,
    )

    const val KEY_SHOW = "lock_screen_show_notifications"
    const val KEY_PRIVATE = "lock_screen_allow_private_notifications"
}

/**
 * A5.1: the visibility that applies on the lock screen: the strictest of the notification's own,
 * its channel's lock-screen visibility and the ranking's override (the user's per-app choice).
 * Notification.VISIBILITY_*: PUBLIC 1, PRIVATE 0, SECRET -1; NO_OVERRIDE is -1000.
 */
fun effectiveVisibility(notification: Int, channel: Int?, rankingOverride: Int?): Int {
    val noOverride = -1000
    return listOfNotNull(
        notification,
        channel?.takeIf { it != noOverride },
        rankingOverride?.takeIf { it != noOverride },
    ).min()
}
