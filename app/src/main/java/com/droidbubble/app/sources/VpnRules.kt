package com.droidbubble.app.sources

/** A VPN change worth a glance. */
enum class VpnGlance { On, Off }

/**
 * A7.5: sequences `NetworkCallback` events for VPN networks. Several VPN networks can overlap (a
 * handover, or two profiles), so "off" is only reported when the last one is lost.
 *
 * A callback registered while a VPN is already up gets `onAvailable` straight away. Within
 * [guardMs] of registration that VPN is tracked as on but is not new, so there is no glance.
 * A registration time that was never set, or that is after "now" (clock went backwards), also
 * counts as inside the guard: quiet is the safe side.
 */
class VpnRules(private val guardMs: Long = GUARD_MS) {
    private val networks = HashSet<Long>()
    private var registeredAtMs: Long? = null

    /** True while at least one VPN network is up, for the "Keep VPN as an activity" setting. */
    val isOn: Boolean get() = networks.isNotEmpty()

    /** Call right before `registerNetworkCallback`. Forgets earlier state. */
    fun onRegistered(nowMs: Long) {
        networks.clear()
        registeredAtMs = nowMs
    }

    /** Call after `unregisterNetworkCallback`. */
    fun onUnregistered() {
        networks.clear()
        registeredAtMs = null
    }

    fun onAvailable(networkId: Long, nowMs: Long): VpnGlance? {
        val wasEmpty = networks.isEmpty()
        if (!networks.add(networkId) || !wasEmpty) return null // duplicate, or an overlap
        val reg = registeredAtMs
        val guarded = reg == null || nowMs - reg < guardMs
        return if (guarded) null else VpnGlance.On
    }

    fun onLost(networkId: Long): VpnGlance? {
        if (!networks.remove(networkId)) return null // never seen it, or a repeat
        return if (networks.isEmpty()) VpnGlance.Off else null
    }

    companion object {
        const val GUARD_MS = 2_000L
    }
}
