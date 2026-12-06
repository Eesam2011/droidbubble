package com.droidbubble.app.island.activity.adapters

import android.app.Notification

/**
 * A8.1: "Pin as activity". An ongoing notification from a pinned channel (a Pomodoro, a workout, a
 * VPN timer, a build runner) is kept as a live activity instead of being dropped as "App is
 * running". Pins are stored per `packageName|channelId` (IslandSettings.pinnedChannels), so the
 * app's next session is pinned too.
 *
 * It reuses [LegacyAdapter] with its "persistent and silent" drops lifted, so the activity is drawn
 * by today's card and compact layouts (no new design). A channel that isn't pinned returns null and
 * the chain moves on, so with no pins nothing changes.
 */
object PinnedAdapter : NotificationAdapter {
    override val name = "pinned"

    /** The stored key for a channel. A notification without a channel pins its whole app. */
    fun channelKey(packageName: String, channelId: String?): String = "$packageName|${channelId.orEmpty()}"

    fun isPinned(pinned: Set<String>, packageName: String, channelId: String?): Boolean =
        pinned.isNotEmpty() && channelKey(packageName, channelId) in pinned

    override fun accepts(n: NotificationSnapshot): Boolean =
        (n.flags and Notification.FLAG_ONGOING_EVENT) != 0 || n.sbnOngoing ||
            (n.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0

    override fun adapt(n: NotificationSnapshot, ctx: AdapterContext): AdapterOutcome? {
        if (!isPinned(ctx.settings.pinnedChannels, n.packageName, n.channelId)) return null
        return LegacyAdapter.adaptWith(n, ctx, pinned = true)
    }
}
