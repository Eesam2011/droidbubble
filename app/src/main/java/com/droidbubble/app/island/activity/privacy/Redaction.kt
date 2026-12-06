package com.droidbubble.app.island.activity.privacy

import com.droidbubble.app.island.activity.PrivacySpec
import com.droidbubble.app.model.NotificationInfo

/**
 * A5.2: what the island may show of a notification while the phone is locked. Pure.
 *
 * Android's own rules, as the lock screen applies them:
 * - SECRET: nothing.
 * - "Show notifications" off on the lock screen: no messages. Live activities (calls, timers,
 *   navigation, recorders) still show, following their own visibility.
 * - PRIVATE with "sensitive content" off: the app's public version, else "<app>" and
 *   [newNotificationText]; no sender picture. A PUBLIC notification, or a PRIVATE one while
 *   sensitive content is allowed (Android's default), shows in full.
 * - Messages and other banners lose their reply field and buttons while locked. Live activities
 *   keep their buttons only for calls and alarms (answer, decline, stop, snooze).
 * Unlocked, everything is as it is.
 */
object Redaction {

    fun redact(n: NotificationInfo?, lock: LockContext, newNotificationText: String): NotificationInfo? {
        if (n == null || !lock.locked) return n
        if (n.visibility == PrivacySpec.VISIBILITY_SECRET) return null
        val live = n.isLiveActivity
        if (!live && !lock.policy.showNotifications) return null
        val conceal = n.visibility == PrivacySpec.VISIBILITY_PRIVATE && !lock.policy.allowPrivate
        if (live) {
            val keepControls = n.isCall || n.isAlert
            return n.copy(
                title = if (conceal) n.publicTitle ?: n.title else n.title,
                text = if (conceal) n.publicText ?: n.text else n.text,
                actions = if (keepControls) n.actions else emptyList(),
            )
        }
        if (!conceal) return n.copy(actions = emptyList())
        return n.copy(
            title = n.publicTitle ?: n.appName,
            text = n.publicText ?: newNotificationText,
            actions = emptyList(),
            avatarBitmap = null,
            callerNumber = null,
        )
    }
}
