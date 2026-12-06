package com.droidbubble.app.sources

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A7.5 */
class VpnRulesTest {
    private fun registered(at: Long = 10_000): VpnRules = VpnRules().also { it.onRegistered(at) }

    @Test fun `existing vpn at registration is tracked but silent`() {
        val r = registered()
        assertNull(r.onAvailable(1, 10_050))
        assertTrue(r.isOn)
    }

    @Test fun `guard boundary is two seconds`() {
        val r = registered()
        assertNull(r.onAvailable(1, 11_999))
        r.onLost(1)
        assertEquals(VpnGlance.On, r.onAvailable(2, 12_000))
    }

    @Test fun `new vpn after the guard is on then off`() {
        val r = registered()
        assertEquals(VpnGlance.On, r.onAvailable(7, 60_000))
        assertTrue(r.isOn)
        assertEquals(VpnGlance.Off, r.onLost(7))
        assertFalse(r.isOn)
    }

    @Test fun `existing vpn that later drops still reports off`() {
        val r = registered()
        r.onAvailable(1, 10_010)
        assertEquals(VpnGlance.Off, r.onLost(1))
    }

    @Test fun `overlapping networks emit off only for the last one`() {
        val r = registered()
        assertEquals(VpnGlance.On, r.onAvailable(1, 50_000))
        assertNull(r.onAvailable(2, 50_500))
        assertNull(r.onLost(1))
        assertTrue(r.isOn)
        assertEquals(VpnGlance.Off, r.onLost(2))
    }

    @Test fun `handover where the new network arrives before the old is lost`() {
        val r = registered()
        r.onAvailable(1, 50_000)
        assertNull(r.onAvailable(2, 60_000))
        assertNull(r.onLost(1))
        assertTrue(r.isOn)
    }

    @Test fun `duplicate available and repeated lost are ignored`() {
        val r = registered()
        assertEquals(VpnGlance.On, r.onAvailable(1, 50_000))
        assertNull(r.onAvailable(1, 50_100))
        assertEquals(VpnGlance.Off, r.onLost(1))
        assertNull(r.onLost(1))
        assertNull(r.onLost(99))
    }

    @Test fun `lost for an unknown network does not turn anything off`() {
        val r = registered()
        r.onAvailable(1, 50_000)
        assertNull(r.onLost(2))
        assertTrue(r.isOn)
    }

    @Test fun `available before registration is guarded`() {
        val r = VpnRules()
        assertNull(r.onAvailable(1, 5))
        assertTrue(r.isOn)
    }

    @Test fun `clock going backwards counts as guarded`() {
        val r = registered(at = 100_000)
        assertNull(r.onAvailable(1, 50_000))
    }

    @Test fun `re-registering forgets old networks and guards again`() {
        val r = registered()
        r.onAvailable(1, 50_000)
        r.onRegistered(100_000)
        assertFalse(r.isOn)
        assertNull(r.onAvailable(1, 100_100))
        assertTrue(r.isOn)
    }

    @Test fun `unregistering clears state`() {
        val r = registered()
        r.onAvailable(1, 50_000)
        r.onUnregistered()
        assertFalse(r.isOn)
        assertNull(r.onLost(1))
    }
}
