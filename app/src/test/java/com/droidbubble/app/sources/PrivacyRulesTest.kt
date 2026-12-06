package com.droidbubble.app.sources

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A7.8 */
class PrivacyRulesTest {
    private fun mic(configs: List<MicConfig>, own: Set<Int> = emptySet()) =
        MicPrivacyRules.micInUse(configs, own)

    @Test fun `no configurations means no mic`() {
        assertFalse(mic(emptyList()))
    }

    @Test fun `another app recording is mic in use`() {
        assertTrue(mic(listOf(MicConfig(101, false))))
    }

    @Test fun `silenced recording is not shown`() {
        assertFalse(mic(listOf(MicConfig(101, true))))
    }

    @Test fun `our own sessions are excluded`() {
        assertFalse(mic(listOf(MicConfig(7, false), MicConfig(8, false)), own = setOf(7, 8)))
    }

    @Test fun `own plus other app is still in use`() {
        assertTrue(mic(listOf(MicConfig(7, false), MicConfig(101, false)), own = setOf(7)))
    }

    @Test fun `own session plus a silenced other is not in use`() {
        assertFalse(mic(listOf(MicConfig(7, false), MicConfig(101, true)), own = setOf(7)))
    }

    @Test fun `session id 0 is never ours`() {
        assertTrue(mic(listOf(MicConfig(0, false)), own = setOf(0)))
    }

    // camera

    private val debounce = 1_500L

    @Test fun `camera needs the debounce`() {
        val r = CameraPrivacyRules()
        r.onUnavailable("0", 1_000)
        assertFalse(r.inUse(1_000))
        assertFalse(r.inUse(2_499))
        assertTrue(r.inUse(2_500))
        assertEquals(2_500L, r.nextCheckAtMs(1_000))
        assertNull(r.nextCheckAtMs(2_500))
    }

    @Test fun `a blip shorter than the debounce never shows`() {
        val r = CameraPrivacyRules()
        r.onUnavailable("0", 1_000)
        r.onAvailable("0")
        assertFalse(r.inUse(5_000))
        assertNull(r.nextCheckAtMs(1_100))
    }

    @Test fun `camera is used until it is available again`() {
        val r = CameraPrivacyRules()
        r.onUnavailable("0", 0)
        assertTrue(r.inUse(10_000))
        r.onAvailable("0")
        assertFalse(r.inUse(10_001))
    }

    @Test fun `two cameras, one released, still in use`() {
        val r = CameraPrivacyRules()
        r.onUnavailable("0", 0)
        r.onUnavailable("1", 0)
        r.onAvailable("0")
        assertTrue(r.inUse(5_000))
        r.onAvailable("1")
        assertFalse(r.inUse(5_000))
    }

    @Test fun `duplicate unavailable keeps the earliest time`() {
        val r = CameraPrivacyRules()
        r.onUnavailable("0", 0)
        r.onUnavailable("0", 1_000)
        assertTrue(r.inUse(1_500))
    }

    @Test fun `nothing shows while locked`() {
        val r = CameraPrivacyRules(locked = true)
        r.onUnavailable("1", 0)
        assertFalse(r.inUse(60_000))
        assertNull(r.nextCheckAtMs(0))
    }

    @Test fun `face unlock camera does not appear on unlock when released`() {
        val r = CameraPrivacyRules(locked = true)
        r.onUnavailable("1", 0)
        r.onAvailable("1") // released before or right at unlock
        r.onKeyguardChanged(false, 900)
        assertFalse(r.inUse(900))
        assertFalse(r.inUse(5_000))
    }

    @Test fun `camera unavailable while locked needs a fresh debounce after unlock`() {
        val r = CameraPrivacyRules(locked = true)
        r.onUnavailable("1", 0)
        r.onKeyguardChanged(false, 10_000)
        assertFalse(r.inUse(10_000))
        assertFalse(r.inUse(11_499))
        assertEquals(11_500L, r.nextCheckAtMs(10_000))
        assertTrue(r.inUse(11_500))
    }

    @Test fun `released during the post unlock debounce never shows`() {
        val r = CameraPrivacyRules(locked = true)
        r.onUnavailable("1", 0)
        r.onKeyguardChanged(false, 10_000)
        r.onAvailable("1")
        assertFalse(r.inUse(20_000))
    }

    @Test fun `locking hides an active camera and unlocking re-debounces it`() {
        val r = CameraPrivacyRules()
        r.onUnavailable("0", 0)
        assertTrue(r.inUse(5_000))
        r.onKeyguardChanged(true, 5_000)
        assertFalse(r.inUse(6_000))
        r.onKeyguardChanged(false, 7_000)
        assertFalse(r.inUse(7_000))
        assertTrue(r.inUse(7_000 + debounce))
    }

    @Test fun `repeated keyguard events do not restart the debounce`() {
        val r = CameraPrivacyRules()
        r.onUnavailable("0", 0)
        r.onKeyguardChanged(false, 5_000) // already unlocked
        assertTrue(r.inUse(5_000))
    }

    @Test fun `clock going backwards delays instead of showing early`() {
        val r = CameraPrivacyRules()
        r.onUnavailable("0", 100_000)
        assertFalse(r.inUse(50_000))
        r.onUnavailable("0", 50_000) // a repeat event re-bases to the earlier now
        assertFalse(r.inUse(50_000))
        assertTrue(r.inUse(51_500))
    }

    @Test fun `available for an unknown camera is harmless`() {
        val r = CameraPrivacyRules()
        r.onAvailable("9")
        assertFalse(r.inUse(1_000))
    }
}
