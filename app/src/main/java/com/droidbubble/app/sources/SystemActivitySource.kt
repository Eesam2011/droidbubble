package com.droidbubble.app.sources

import com.droidbubble.app.island.activity.AccentRole
import com.droidbubble.app.island.activity.ActivityId
import com.droidbubble.app.island.activity.ActivityKind
import com.droidbubble.app.island.activity.ActivityPayload
import com.droidbubble.app.island.activity.ActivitySource
import com.droidbubble.app.island.activity.ExpandedPresentation
import com.droidbubble.app.island.activity.ExpandedSpec
import com.droidbubble.app.island.activity.GlanceInfo
import com.droidbubble.app.island.activity.LiveActivitySpec
import com.droidbubble.app.island.activity.OpenTarget
import com.droidbubble.app.island.activity.OrderBucket
import com.droidbubble.app.island.activity.Slot
import com.droidbubble.app.island.activity.Tier

/**
 * A7.1: system glances (charging, unlock, Bluetooth / Wi-Fi, ringer, and A7.2-A7.6's new ones) as
 * T4 store entries with an expiry. One id per kind ("sys:<kind>"), so a newer glance of the same
 * kind replaces the older one; the arbiter keeps any glance off a ringing call or alarm (T0).
 *
 * The glances still draw from IslandStateManager's own flows (their bespoke designs); the store
 * entries let the arbiter see them in one place.
 */
object SystemActivitySource {

    enum class Glance { CHARGING, UNLOCK, CONNECTION, RINGER, BATTERY_LOW, CHARGED, VPN, DND, PRIVACY }

    fun id(kind: Glance) = ActivityId("sys:" + kind.name.lowercase())

    fun spec(kind: Glance, nowMs: Long, ttlMs: Long, text: String? = null): LiveActivitySpec = LiveActivitySpec(
        id = id(kind),
        kind = ActivityKind.GLANCE,
        source = ActivitySource.SYSTEM,
        packageName = null,
        tier = Tier.T4_GLANCE,
        bucket = OrderBucket.SYSTEM,
        startedAt = nowMs,
        lastSignificantAt = nowMs,
        expiresAt = nowMs + ttlMs,
        accent = AccentRole.NEUTRAL,
        compactLeading = Slot.Custom(com.droidbubble.app.island.activity.CustomSlot.LEGACY),
        compactTrailing = Slot.Custom(com.droidbubble.app.island.activity.CustomSlot.LEGACY),
        minimal = Slot.Empty,
        expanded = ExpandedSpec(ExpandedPresentation.NONE),
        open = OpenTarget.None,
        stateSignature = (kind.name + (text ?: "")).hashCode(),
        payload = ActivityPayload.System(GlanceInfo(kind.name, text)),
    )
}
