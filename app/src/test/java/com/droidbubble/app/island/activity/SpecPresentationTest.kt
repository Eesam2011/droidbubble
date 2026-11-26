package com.droidbubble.app.island.activity

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.MainActivity
import com.droidbubble.app.island.IslandStateManager
import com.droidbubble.app.model.IslandPriority
import com.droidbubble.app.model.MediaInfo
import com.droidbubble.app.model.NotificationInfo
import com.droidbubble.app.model.ScreenRecordingState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A1.8: the open target and the legacy bucket come from the spec. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class SpecPresentationTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Before
    fun setUp() = IslandStateManager.resetForTest()

    @After
    fun tearDown() = IslandStateManager.resetForTest()

    private fun intent(action: String): PendingIntent = PendingIntent.getActivity(
        app, action.hashCode(), Intent(app, MainActivity::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE,
    )

    private fun nextStarted(): Intent? = shadowOf(app).nextStartedActivity

    @Test
    fun media_opensItsSessionActivityFirst() {
        val media = MediaInfo(packageName = app.packageName, title = "Song", artist = "A", isPlaying = true, sessionActivity = intent("PLAYER"))
        openSpec(app, LegacySpecMapper.fromMedia(media, 0L))
        assertEquals("PLAYER", nextStarted()?.action)
        assertNull("the launcher must not start as well", nextStarted())
    }

    @Test
    fun notification_opensItsIntent_andAnAutoCancelCardClears() {
        val n = NotificationInfo(
            key = "m", packageName = app.packageName, appName = "App", title = "Sam", text = "Hi",
            contentIntent = intent("CHAT"), isAutoCancel = true,
        )
        IslandStateManager.updateNotification(n)
        openSpec(app, LegacySpecMapper.fromNotification(n))
        assertEquals("CHAT", nextStarted()?.action)
        assertNull("an auto-cancel card goes once opened", IslandStateManager.activeNotification.value)
    }

    @Test
    fun screenRecording_opensNothing() {
        openSpec(app, LegacySpecMapper.fromRecording(ScreenRecordingState(isRecording = true), 0L))
        openSpec(app, null)
        assertNull(nextStarted())
    }

    @Test
    fun legacyPriority_perKind() {
        val download = NotificationInfo(key = "d", packageName = "p", appName = "P", title = "Downloading", text = "", progress = 1, maxProgress = 10)
        assertEquals(IslandPriority.PROGRESS, LegacySpecMapper.fromNotification(download).legacyPriority)
        assertEquals(IslandPriority.POP_NOTIFICATION, LegacySpecMapper.fromNotification(download.copy(progress = -1, maxProgress = 0)).legacyPriority)
        assertEquals(IslandPriority.MEDIA, LegacySpecMapper.fromMedia(MediaInfo(packageName = "p", title = "t", artist = "a"), 0L).legacyPriority)
        assertEquals(IslandPriority.FLASHLIGHT, LegacySpecMapper.fromTorch(2, 4, 0L).legacyPriority)
        assertEquals(IslandPriority.SCREEN_RECORDING, LegacySpecMapper.fromRecording(ScreenRecordingState(isRecording = true), 0L).legacyPriority)
    }
}
