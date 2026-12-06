package com.droidbubble.app.island.activity

import com.droidbubble.app.island.activity.privacy.LockContext
import com.droidbubble.app.island.activity.privacy.LockScreenPolicy
import com.droidbubble.app.island.activity.privacy.Redaction
import com.droidbubble.app.model.NotificationAction
import com.droidbubble.app.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** A5.2: visibility x lock-screen setting x live or banner. Pure JUnit. */
class RedactionTest {

    private val reply = NotificationAction("Reply", null, remoteInputKey = "k")
    private val message = NotificationInfo(
        key = "m", packageName = "com.whatsapp", appName = "WhatsApp", title = "Sam", text = "See you at 6",
        actions = listOf(reply), visibility = PrivacySpec.VISIBILITY_PRIVATE,
    )
    private val timer = NotificationInfo(
        key = "t", packageName = "com.google.android.deskclock", appName = "Clock", title = "Timer", text = "",
        isOngoing = true, liveTimerBaseMs = 1L, liveTimerCountDown = true,
        actions = listOf(NotificationAction("Pause", null)), visibility = PrivacySpec.VISIBILITY_PUBLIC,
    )
    private val ringing = NotificationInfo(
        key = "c", packageName = "com.google.android.dialer", appName = "Phone", title = "Sam", text = "Incoming call",
        isCall = true, isIncomingCall = true, actions = listOf(NotificationAction("Answer", null)),
    )
    private val sensitiveHidden = LockContext(locked = true, policy = LockScreenPolicy(showNotifications = true, allowPrivate = false))
    private val allShown = LockContext(locked = true, policy = LockScreenPolicy())
    private val noneShown = LockContext(locked = true, policy = LockScreenPolicy(showNotifications = false))

    private fun r(n: NotificationInfo?, lock: LockContext) = Redaction.redact(n, lock, "New notification")

    @Test
    fun unlocked_isUntouched() {
        assertSame(message, r(message, LockContext.Unlocked))
        assertNull(r(null, sensitiveHidden))
    }

    @Test
    fun private_withSensitiveContentOff_showsTheAppAndNewNotification() {
        val shown = r(message, sensitiveHidden)!!
        assertEquals("WhatsApp", shown.title)
        assertEquals("New notification", shown.text)
        assertTrue("no reply while locked", shown.actions.isEmpty())
        assertNull(shown.avatarBitmap)
        // The app's own public version wins
        val withPublic = r(message.copy(publicTitle = "WhatsApp", publicText = "1 new message"), sensitiveHidden)!!
        assertEquals("1 new message", withPublic.text)
    }

    @Test
    fun private_withSensitiveContentAllowed_showsInFull_withoutButtons() {
        val shown = r(message, allShown)!!
        assertEquals("See you at 6", shown.text)
        assertTrue(shown.actions.isEmpty())
    }

    @Test
    fun secret_andHideAll() {
        assertNull(r(message.copy(visibility = PrivacySpec.VISIBILITY_SECRET), allShown))
        assertNull("no messages when the lock screen hides notifications", r(message, noneShown))
        // A timer still shows, but its buttons wait for the unlock
        val t = r(timer, noneShown)!!
        assertEquals("Timer", t.title)
        assertTrue(t.actions.isEmpty())
    }

    @Test
    fun callsAndAlarms_keepTheirButtons() {
        assertEquals(1, r(ringing, sensitiveHidden)!!.actions.size)
        assertEquals(1, r(ringing, noneShown)!!.actions.size)
    }
}
