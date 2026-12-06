package com.droidbubble.app.sources

/** A7.3: the icon family for a connect glance. */
enum class BtDeviceType { HEADPHONES, WATCH, SPEAKER, CAR, GAMEPAD, KEYBOARD, PHONE, OTHER }

/**
 * A7.3: maps `BluetoothClass` ints to a [BtDeviceType]. Pure; no Bluetooth calls here.
 */
object BluetoothClassMapping {
    // android.bluetooth.BluetoothClass.Device.Major.PHONE, checked against the API 36 jar
    private const val MAJOR_PHONE = 512

    // android.bluetooth.BluetoothClass.Device, checked against the API 36 jar
    private const val AV_WEARABLE_HEADSET = 1028
    private const val AV_HANDSFREE = 1032
    private const val AV_LOUDSPEAKER = 1044
    private const val AV_HEADPHONES = 1048
    private const val AV_PORTABLE_AUDIO = 1052
    private const val AV_CAR_AUDIO = 1056
    private const val AV_HIFI_AUDIO = 1064
    private const val WEARABLE_WRIST_WATCH = 1796
    private const val PERIPHERAL_KEYBOARD = 1344
    private const val PERIPHERAL_KEYBOARD_POINTING = 1472

    // Not in the SDK: the Bluetooth HID class-of-device encoding, major 0x500 | minor bits.
    // 0x04 is a joystick, 0x08 a gamepad.
    private const val PERIPHERAL_JOYSTICK = 0x500 or 0x04
    private const val PERIPHERAL_GAMEPAD = 0x500 or 0x08

    /**
     * [majorDeviceClass] and [deviceClass] come from `BluetoothClass`; pass 0 for either when it
     * is unavailable. The minor class wins; the major class is only a fallback for phones.
     */
    fun classify(majorDeviceClass: Int, deviceClass: Int): BtDeviceType = when (deviceClass) {
        AV_WEARABLE_HEADSET, AV_HANDSFREE, AV_HEADPHONES -> BtDeviceType.HEADPHONES
        AV_LOUDSPEAKER, AV_PORTABLE_AUDIO, AV_HIFI_AUDIO -> BtDeviceType.SPEAKER
        AV_CAR_AUDIO -> BtDeviceType.CAR
        WEARABLE_WRIST_WATCH -> BtDeviceType.WATCH
        PERIPHERAL_GAMEPAD, PERIPHERAL_JOYSTICK -> BtDeviceType.GAMEPAD
        PERIPHERAL_KEYBOARD, PERIPHERAL_KEYBOARD_POINTING -> BtDeviceType.KEYBOARD
        else -> if (majorDeviceClass == MAJOR_PHONE) BtDeviceType.PHONE else BtDeviceType.OTHER
    }
}

/**
 * A7.3: one glance per device per cooldown. ACL, A2DP and headset events for the same device
 * arrive within seconds of each other, so they collapse into the first one; a device that
 * reconnects inside [cooldownMs] of its last glance (a watch) stays silent.
 *
 * The cooldown runs from the last glance, not the last event, so a flapping watch still gets a
 * glance every [cooldownMs] at most. A clock that goes backwards re-bases the entry and stays
 * silent for that event.
 */
class BluetoothGlanceRules(private val cooldownMs: Long = COOLDOWN_MS) {
    private val lastGlanceMs = LinkedHashMap<String, Long>()

    /** True when this connect event deserves a glance. Any event kind (ACL, A2DP, headset) counts the same. */
    fun onConnectEvent(address: String?, nowMs: Long): Boolean {
        val key = address?.trim()?.uppercase().orEmpty()
        // No address means we cannot tell devices apart; the generic glance stays as before.
        if (key.isEmpty()) return true
        val last = lastGlanceMs[key]
        if (last != null) {
            val elapsed = nowMs - last
            if (elapsed < 0) {
                lastGlanceMs[key] = nowMs
                return false
            }
            if (elapsed < cooldownMs) return false
        }
        lastGlanceMs.remove(key)
        lastGlanceMs[key] = nowMs
        prune(nowMs)
        return true
    }

    private fun prune(nowMs: Long) {
        val it = lastGlanceMs.entries.iterator()
        while (it.hasNext()) {
            val age = nowMs - it.next().value
            if (age >= cooldownMs || lastGlanceMs.size > MAX_DEVICES) it.remove() else break
        }
    }

    companion object {
        const val COOLDOWN_MS = 10 * 60 * 1000L
        private const val MAX_DEVICES = 64
    }
}

/** A device battery threshold crossing: [threshold] is 20 or 10. */
data class BtLowBattery(val address: String, val level: Int, val threshold: Int)

/**
 * A7.4: low-battery warnings per Bluetooth device, once per discharge. Unknown levels (-1, or
 * anything outside 0..100) are ignored. A step re-arms only after the level climbs 5 points
 * above it (25 for the 20 step, 15 for the 10 step), so noise around a threshold never repeats it.
 */
class BtBatteryRules {
    private class State(var armed20: Boolean = true, var armed10: Boolean = true)

    private val states = HashMap<String, State>()

    /** True for a level worth showing in the connect glance. */
    fun isKnown(level: Int): Boolean = level in 0..100

    fun onBatteryLevel(address: String?, level: Int): BtLowBattery? {
        val key = address?.trim()?.uppercase().orEmpty()
        if (key.isEmpty() || !isKnown(level)) return null
        val s = states.getOrPut(key) { State() }
        if (level >= 20 + REARM_MARGIN) s.armed20 = true
        if (level >= 10 + REARM_MARGIN) s.armed10 = true
        return when {
            level <= 10 && s.armed10 -> {
                s.armed10 = false
                s.armed20 = false
                BtLowBattery(key, level, 10)
            }
            level in 11..20 && s.armed20 -> {
                s.armed20 = false
                BtLowBattery(key, level, 20)
            }
            else -> null
        }
    }

    /** Drops what we know about a device, for example when it is unpaired. */
    fun forget(address: String?) {
        states.remove(address?.trim()?.uppercase().orEmpty())
    }

    private companion object {
        const val REARM_MARGIN = 5
    }
}
