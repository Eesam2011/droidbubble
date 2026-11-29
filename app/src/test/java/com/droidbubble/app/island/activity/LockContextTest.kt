package com.droidbubble.app.island.activity

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.fixtures.NotificationFixtures
import com.droidbubble.app.island.activity.adapters.AdapterContext
import com.droidbubble.app.island.activity.adapters.AdapterOutcome
import com.droidbubble.app.island.activity.adapters.AdapterRegistry
import com.droidbubble.app.island.activity.adapters.SnapshotDetails
import com.droidbubble.app.island.activity.adapters.SnapshotReader
import com.droidbubble.app.island.activity.privacy.LockScreenPolicy
import com.droidbubble.app.island.activity.privacy.LockScreenPolicyHolder
import com.droidbubble.app.island.activity.privacy.LockStateMachine
import com.droidbubble.app.island.activity.privacy.LockStateMachine.Event
import com.droidbubble.app.island.activity.privacy.effectiveVisibility
import com.droidbubble.app.model.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A5.1: the lock state, the lock-screen policy and each notification's visibility. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class LockContextTest {

    @Test
    fun stateMachine_offOnUnlock() {
        var locked = false
        locked = LockStateMachine.next(locked, Event.SCREEN_OFF, keyguardLocked = true)
        assertTrue("screen off with a lock", locked)
        locked = LockStateMachine.next(locked, Event.SCREEN_ON, keyguardLocked = true)
        assertTrue("screen on, still on the keyguard", locked)
        locked = LockStateMachine.next(locked, Event.USER_PRESENT, keyguardLocked = null)
        assertFalse("unlocked", locked)
        // No lock set: screen off then on never locks
        assertFalse(LockStateMachine.next(false, Event.SCREEN_ON, keyguardLocked = false))
        // The keyguard can't be read at screen off: assume locked; at screen on: keep the state
        assertTrue(LockStateMachine.next(false, Event.SCREEN_OFF, keyguardLocked = null))
        assertTrue(LockStateMachine.next(true, Event.SCREEN_ON, keyguardLocked = null))
    }

    @Test
    fun policy_readsTheHiddenKeys_withAndroidDefaults() {
        assertEquals(LockScreenPolicy(true, true), LockScreenPolicyHolder.read { null })
        assertEquals(LockScreenPolicy(showNotifications = false, allowPrivate = true),
            LockScreenPolicyHolder.read { if (it == LockScreenPolicyHolder.KEY_SHOW) 0 else null })
        assertEquals(LockScreenPolicy(showNotifications = true, allowPrivate = false),
            LockScreenPolicyHolder.read { if (it == LockScreenPolicyHolder.KEY_PRIVATE) 0 else 1 })
        assertEquals(LockScreenPolicy(), LockScreenPolicyHolder.read { error("SecurityException") })
    }

    @Test
    fun effectiveVisibility_isTheStrictest() {
        assertEquals(1, effectiveVisibility(1, null, null))
        assertEquals(0, effectiveVisibility(1, 0, -1000))
        assertEquals(-1, effectiveVisibility(0, -1000, -1))
        assertEquals(0, effectiveVisibility(0, -1000, -1000))
    }

    @Test
    fun gmailPrivateFixture_isPrivateWithPublicText() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val f = NotificationFixtures.load(context, "message/gmail_private_en")
        val snapshot = SnapshotReader.read(f.sbn, lowImportance = false, iconName = { null })
        assertEquals(0, snapshot.visibility)
        assertEquals("1 new message", snapshot.publicText)
        val ctx = AdapterContext(
            IslandSettings(showNotifications = true), null, { null },
            { SnapshotDetails("Gmail", null, null, null, null) }, { _, raw, _ -> raw },
        )
        val spec = (AdapterRegistry.adapt(snapshot, ctx) as AdapterOutcome.Post).spec
        assertEquals(PrivacySpec(PrivacySpec.VISIBILITY_PRIVATE, "Gmail", "1 new message"), spec.privacy)
        // A user's per-app "hide on the lock screen" (ranking override) makes it secret
        val secret = SnapshotReader.read(f.sbn, false, { null }, lockscreenOverride = -1)
        assertEquals(PrivacySpec.VISIBILITY_SECRET, (AdapterRegistry.adapt(secret, ctx) as AdapterOutcome.Post).spec.privacy.visibility)
    }

    @Test
    fun aDownloadCarriesItsVisibilityToo() {
        val n = com.droidbubble.app.model.NotificationInfo(
            key = "d", packageName = "p", appName = "P", title = "Downloading", text = "", progress = 1, maxProgress = 10, visibility = 0,
        )
        assertEquals(PrivacySpec.VISIBILITY_PRIVATE, LegacySpecMapper.fromNotification(n).privacy.visibility)
    }
}
