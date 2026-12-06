package com.droidbubble.app.island.activity.adapters

import android.app.Notification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
        if (isPinned(ctx.settings.pinnedChannels, n.packageName, n.channelId)) {
            return LegacyAdapter.adaptWith(n, ctx, pinned = true)
        }
        // Not pinned: today's rules decide. One they drop is offered in the Priority Apps sheet.
        val outcome = LegacyAdapter.adapt(n, ctx)
        if (outcome == AdapterOutcome.Drop && !n.title.isNullOrBlank()) {
            remember(Seen(channelKey(n.packageName, n.channelId), n.packageName, n.title.orEmpty()))
        }
        return outcome
    }

    /** An ongoing notification the island dropped, offered for pinning. */
    data class Seen(val key: String, val packageName: String, val title: String)

    private const val MAX_SEEN = 12
    private val _recent = MutableStateFlow<List<Seen>>(emptyList())

    /** The ongoing channels dropped lately, newest first (this process only). */
    val recent: StateFlow<List<Seen>> = _recent.asStateFlow()

    private fun remember(seen: Seen) {
        val now = _recent.value
        if (now.firstOrNull()?.key == seen.key && now.first().title == seen.title) return
        _recent.value = (listOf(seen) + now.filter { it.key != seen.key }).take(MAX_SEEN)
    }
}
