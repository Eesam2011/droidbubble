package com.droidbubble.app.sources

/** What the battery source should show, if anything. Never text: the UI picks the strings. */
sealed interface BatteryGlance {
    /** [threshold] is 20 or 10, [level] the real percentage that caused it. */
    data class Low(val level: Int, val threshold: Int) : BatteryGlance

    /** The battery reached full during this plug session. */
    data object Charged : BatteryGlance
}

/** Whole hours and the minutes left over (0..59), for "1h 20m". */
data class ChargeEta(val hours: Long, val minutes: Int)

/**
 * A7.2: turns battery events into at most one glance each. Pure; the caller feeds it the sticky
 * `ACTION_BATTERY_CHANGED` values on the events it listens to.
 *
 * - Low fires once at 20% and once at 10%. Both re-arm only on `ACTION_BATTERY_OKAY` or when
 *   the device is plugged in (hysteresis, so 20/21/20 noise never repeats it).
 * - "Charged" fires once per plug session, at status FULL while plugged.
 */
class BatteryGlanceRules {
    private var armed20 = true
    private var armed10 = true
    private var plugged = false
    private var chargedShown = false

    /** A reading: [level] in percent (negative = unknown), [plugged] any power source, [status] BatteryManager status. */
    fun onReading(level: Int, plugged: Boolean, status: Int): BatteryGlance? {
        if (plugged) {
            if (!this.plugged) chargedShown = false // a new plug session
            this.plugged = true
            armed20 = true
            armed10 = true
            if (status == STATUS_FULL && !chargedShown) {
                chargedShown = true
                return BatteryGlance.Charged
            }
            return null
        }
        this.plugged = false
        return lowFor(level, level)
    }

    /** `ACTION_BATTERY_LOW`: the system says low, whatever its own threshold is. */
    fun onLowBroadcast(level: Int): BatteryGlance? {
        if (plugged) return null
        // The system threshold is often 15%: report it as the 20% step unless it is already at 10.
        val effective = if (level in 0..LOW_10) level else LOW_20
        return lowFor(effective, level)
    }

    /** `ACTION_BATTERY_OKAY`: the battery recovered, so both steps may fire again. */
    fun onOkayBroadcast() {
        armed20 = true
        armed10 = true
    }

    /** `ACTION_POWER_DISCONNECTED`: the plug session is over; the caller should then call [onReading]. */
    fun onPowerDisconnected() {
        plugged = false
    }

    private fun lowFor(effectiveLevel: Int, realLevel: Int): BatteryGlance? {
        if (effectiveLevel < 0) return null
        return when {
            effectiveLevel <= LOW_10 && armed10 -> {
                // Jumping straight to 10 also spends the 20 step: one glance, not two.
                armed10 = false
                armed20 = false
                BatteryGlance.Low(realLevel, LOW_10)
            }
            effectiveLevel in (LOW_10 + 1)..LOW_20 && armed20 -> {
                armed20 = false
                BatteryGlance.Low(realLevel, LOW_20)
            }
            else -> null
        }
    }

    companion object {
        const val LOW_20 = 20
        const val LOW_10 = 10

        // android.os.BatteryManager.BATTERY_STATUS_FULL (checked against the API 36 jar)
        private const val STATUS_FULL = 5

        /**
         * `BatteryManager.computeChargeTimeRemaining()` millis to parts, rounded to the nearest
         * minute. Negative (the API's -1 for unknown) gives null. Numbers only, so any locale works.
         */
        fun chargeEta(millis: Long): ChargeEta? {
            if (millis < 0) return null
            val minutes = millis / 60_000L + if (millis % 60_000L >= 30_000L) 1 else 0
            return ChargeEta(hours = minutes / 60, minutes = (minutes % 60).toInt())
        }
    }
}
