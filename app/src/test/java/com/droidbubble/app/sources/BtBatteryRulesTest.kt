package com.droidbubble.app.sources

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A7.4 */
class BtBatteryRulesTest {
    private val a = "AA:BB:CC:DD:EE:01"
    private val b = "AA:BB:CC:DD:EE:02"

    @Test fun `unknown levels are ignored`() {
        val r = BtBatteryRules()
        assertNull(r.onBatteryLevel(a, -1))
        assertNull(r.onBatteryLevel(a, -50))
        assertNull(r.onBatteryLevel(a, 101))
        assertFalse(r.isKnown(-1))
        assertTrue(r.isKnown(0))
        assertTrue(r.isKnown(100))
        assertFalse(r.isKnown(101))
        // ignoring unknown did not spend a step
        assertEquals(BtLowBattery(a, 20, 20), r.onBatteryLevel(a, 20))
    }

    @Test fun `boundaries 21 20 11 10`() {
        val r = BtBatteryRules()
        assertNull(r.onBatteryLevel(a, 21))
        assertEquals(BtLowBattery(a, 20, 20), r.onBatteryLevel(a, 20))
        assertNull(r.onBatteryLevel(a, 19))
        assertNull(r.onBatteryLevel(a, 11))
        assertEquals(BtLowBattery(a, 10, 10), r.onBatteryLevel(a, 10))
        assertNull(r.onBatteryLevel(a, 9))
        assertNull(r.onBatteryLevel(a, 0))
    }

    @Test fun `once per discharge`() {
        val r = BtBatteryRules()
        assertEquals(20, r.onBatteryLevel(a, 18)!!.threshold)
        assertNull(r.onBatteryLevel(a, 18))
        assertNull(r.onBatteryLevel(a, 21))
        assertNull(r.onBatteryLevel(a, 19))
    }

    @Test fun `jump straight to 8 is one 10 glance`() {
        val r = BtBatteryRules()
        assertEquals(BtLowBattery(a, 8, 10), r.onBatteryLevel(a, 8))
        assertNull(r.onBatteryLevel(a, 8))
    }

    @Test fun `charging above the margin re-arms`() {
        val r = BtBatteryRules()
        r.onBatteryLevel(a, 20)
        r.onBatteryLevel(a, 10)
        assertNull(r.onBatteryLevel(a, 24))
        assertNull(r.onBatteryLevel(a, 20)) // 24 was not far enough
        assertNull(r.onBatteryLevel(a, 80))
        assertEquals(20, r.onBatteryLevel(a, 20)!!.threshold)
        assertEquals(10, r.onBatteryLevel(a, 10)!!.threshold)
    }

    @Test fun `10 step re-arms at 15 on its own`() {
        val r = BtBatteryRules()
        assertEquals(20, r.onBatteryLevel(a, 20)!!.threshold)
        assertEquals(10, r.onBatteryLevel(a, 10)!!.threshold)
        assertNull(r.onBatteryLevel(a, 15)) // re-arms 10, 15 is not in a step band
        assertEquals(10, r.onBatteryLevel(a, 9)!!.threshold)
    }

    @Test fun `devices are independent and address is normalised`() {
        val r = BtBatteryRules()
        assertEquals(20, r.onBatteryLevel(a, 20)!!.threshold)
        assertEquals(20, r.onBatteryLevel(b, 20)!!.threshold)
        assertNull(r.onBatteryLevel(a.lowercase(), 19))
    }

    @Test fun `missing address is ignored`() {
        val r = BtBatteryRules()
        assertNull(r.onBatteryLevel(null, 5))
        assertNull(r.onBatteryLevel("", 5))
    }

    @Test fun `forget resets a device`() {
        val r = BtBatteryRules()
        r.onBatteryLevel(a, 20)
        r.forget(a)
        assertEquals(20, r.onBatteryLevel(a, 20)!!.threshold)
    }
}
