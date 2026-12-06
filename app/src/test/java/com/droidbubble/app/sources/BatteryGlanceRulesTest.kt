package com.droidbubble.app.sources

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A7.2 */
class BatteryGlanceRulesTest {
    private val discharging = 3
    private val charging = 2
    private val full = 5

    private fun BatteryGlanceRules.drain(level: Int) = onReading(level, plugged = false, status = discharging)

    @Test fun `21 percent is silent and 20 percent fires once`() {
        val r = BatteryGlanceRules()
        assertNull(r.drain(21))
        assertEquals(BatteryGlance.Low(20, 20), r.drain(20))
        assertNull(r.drain(20))
        assertNull(r.drain(19))
    }

    @Test fun `10 percent fires once after the 20 step`() {
        val r = BatteryGlanceRules()
        assertEquals(BatteryGlance.Low(20, 20), r.drain(20))
        assertNull(r.drain(11))
        assertEquals(BatteryGlance.Low(10, 10), r.drain(10))
        assertNull(r.drain(9))
        assertNull(r.drain(10))
    }

    @Test fun `jumping from 30 to 8 gives one 10 glance and no 20 glance later`() {
        val r = BatteryGlanceRules()
        assertEquals(BatteryGlance.Low(8, 10), r.drain(8))
        assertNull(r.drain(8))
    }

    @Test fun `noise around the threshold does not repeat it`() {
        val r = BatteryGlanceRules()
        assertEquals(BatteryGlance.Low(20, 20), r.drain(20))
        assertNull(r.drain(21))
        assertNull(r.drain(20))
        assertNull(r.drain(21))
        assertNull(r.drain(19))
    }

    @Test fun `okay broadcast re-arms both steps`() {
        val r = BatteryGlanceRules()
        r.drain(20)
        r.drain(10)
        r.onOkayBroadcast()
        assertEquals(BatteryGlance.Low(20, 20), r.drain(20))
        assertEquals(BatteryGlance.Low(10, 10), r.drain(10))
    }

    @Test fun `plugging in re-arms both steps`() {
        val r = BatteryGlanceRules()
        r.drain(20)
        r.drain(10)
        assertNull(r.onReading(12, plugged = true, status = charging))
        r.onPowerDisconnected()
        assertEquals(BatteryGlance.Low(19, 20), r.drain(19))
    }

    @Test fun `no low glance while plugged`() {
        val r = BatteryGlanceRules()
        assertNull(r.onReading(5, plugged = true, status = charging))
        assertNull(r.onLowBroadcast(5))
    }

    @Test fun `unknown level is ignored`() {
        val r = BatteryGlanceRules()
        assertNull(r.drain(-1))
        assertEquals(BatteryGlance.Low(15, 20), r.drain(15))
    }

    @Test fun `low broadcast at 15 counts as the 20 step once`() {
        val r = BatteryGlanceRules()
        assertEquals(BatteryGlance.Low(15, 20), r.onLowBroadcast(15))
        assertNull(r.onLowBroadcast(15))
        assertNull(r.drain(18))
    }

    @Test fun `low broadcast after a 20 glance does not repeat`() {
        val r = BatteryGlanceRules()
        r.drain(20)
        assertNull(r.onLowBroadcast(15))
    }

    @Test fun `low broadcast at 9 gives the 10 step`() {
        val r = BatteryGlanceRules()
        assertEquals(BatteryGlance.Low(9, 10), r.onLowBroadcast(9))
    }

    @Test fun `charged fires once per plug session`() {
        val r = BatteryGlanceRules()
        assertNull(r.onReading(90, plugged = true, status = charging))
        assertEquals(BatteryGlance.Charged, r.onReading(100, plugged = true, status = full))
        assertNull(r.onReading(100, plugged = true, status = full))
        assertNull(r.onReading(100, plugged = true, status = full))
    }

    @Test fun `charged fires again in the next plug session`() {
        val r = BatteryGlanceRules()
        assertEquals(BatteryGlance.Charged, r.onReading(100, plugged = true, status = full))
        r.onPowerDisconnected()
        assertNull(r.onReading(99, plugged = false, status = discharging))
        assertEquals(BatteryGlance.Charged, r.onReading(100, plugged = true, status = full))
    }

    @Test fun `charged is not repeated if the unplug event was missed`() {
        val r = BatteryGlanceRules()
        assertEquals(BatteryGlance.Charged, r.onReading(100, plugged = true, status = full))
        // an unplugged reading (even without the broadcast) ends the session
        r.onReading(98, plugged = false, status = discharging)
        assertEquals(BatteryGlance.Charged, r.onReading(100, plugged = true, status = full))
    }

    @Test fun `full while unplugged is not charged`() {
        val r = BatteryGlanceRules()
        assertNull(r.onReading(100, plugged = false, status = full))
    }

    @Test fun `eta rounds to the nearest minute`() {
        assertEquals(ChargeEta(1, 20), BatteryGlanceRules.chargeEta(80 * 60_000L))
        assertEquals(ChargeEta(0, 0), BatteryGlanceRules.chargeEta(0))
        assertEquals(ChargeEta(0, 0), BatteryGlanceRules.chargeEta(29_999))
        assertEquals(ChargeEta(0, 1), BatteryGlanceRules.chargeEta(30_000))
        assertEquals(ChargeEta(1, 0), BatteryGlanceRules.chargeEta(59 * 60_000L + 40_000L))
        assertEquals(ChargeEta(2, 5), BatteryGlanceRules.chargeEta(125 * 60_000L))
    }

    @Test fun `negative eta is null`() {
        assertNull(BatteryGlanceRules.chargeEta(-1))
        assertNull(BatteryGlanceRules.chargeEta(Long.MIN_VALUE))
    }

    @Test fun `huge eta does not overflow`() {
        val eta = BatteryGlanceRules.chargeEta(Long.MAX_VALUE)!!
        assertEquals(true, eta.hours > 0 && eta.minutes in 0..59)
    }
}
