package com.droidbubble.app.sources

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A7.3 */
class BluetoothCooldownTest {
    private val min = 60_000L
    private val watch = "AA:BB:CC:DD:EE:01"
    private val buds = "AA:BB:CC:DD:EE:02"

    @Test fun `first event shows`() {
        assertTrue(BluetoothGlanceRules().onConnectEvent(watch, 1_000))
    }

    @Test fun `acl then a2dp then headset within seconds is one glance`() {
        val r = BluetoothGlanceRules()
        assertTrue(r.onConnectEvent(buds, 0))
        assertFalse(r.onConnectEvent(buds, 800))
        assertFalse(r.onConnectEvent(buds, 2_500))
    }

    @Test fun `five reconnects in ten minutes is one glance`() {
        val r = BluetoothGlanceRules()
        val shown = (0 until 5).count { r.onConnectEvent(watch, it * 2 * min) }
        assertTrue(shown == 1)
    }

    @Test fun `cooldown boundary is exactly ten minutes`() {
        val r = BluetoothGlanceRules()
        assertTrue(r.onConnectEvent(watch, 0))
        assertFalse(r.onConnectEvent(watch, 10 * min - 1))
        assertTrue(r.onConnectEvent(watch, 10 * min))
    }

    @Test fun `cooldown runs from the last glance not the last event`() {
        val r = BluetoothGlanceRules()
        assertTrue(r.onConnectEvent(watch, 0))
        assertFalse(r.onConnectEvent(watch, 6 * min))
        assertTrue(r.onConnectEvent(watch, 10 * min))
    }

    @Test fun `devices are independent`() {
        val r = BluetoothGlanceRules()
        assertTrue(r.onConnectEvent(watch, 0))
        assertTrue(r.onConnectEvent(buds, 1_000))
        assertFalse(r.onConnectEvent(watch, 2_000))
    }

    @Test fun `address case and spaces do not matter`() {
        val r = BluetoothGlanceRules()
        assertTrue(r.onConnectEvent("aa:bb:cc:dd:ee:01", 0))
        assertFalse(r.onConnectEvent(" AA:BB:CC:DD:EE:01 ", 1_000))
    }

    @Test fun `missing address always shows`() {
        val r = BluetoothGlanceRules()
        assertTrue(r.onConnectEvent(null, 0))
        assertTrue(r.onConnectEvent(null, 1))
        assertTrue(r.onConnectEvent("  ", 2))
    }

    @Test fun `clock going backwards stays silent and re-bases`() {
        val r = BluetoothGlanceRules()
        assertTrue(r.onConnectEvent(watch, 100 * min))
        assertFalse(r.onConnectEvent(watch, 50 * min))
        assertFalse(r.onConnectEvent(watch, 55 * min))
        assertTrue(r.onConnectEvent(watch, 60 * min))
    }

    @Test fun `many devices do not grow without bound and still work`() {
        val r = BluetoothGlanceRules()
        for (i in 0 until 500) assertTrue(r.onConnectEvent("DEV$i", i * 1_000L))
        assertFalse(r.onConnectEvent("DEV499", 500_000))
        assertTrue(r.onConnectEvent("DEV0", 500_001))
    }

    @Test fun `custom cooldown`() {
        val r = BluetoothGlanceRules(cooldownMs = 1_000)
        assertTrue(r.onConnectEvent(watch, 0))
        assertFalse(r.onConnectEvent(watch, 999))
        assertTrue(r.onConnectEvent(watch, 1_000))
    }
}
