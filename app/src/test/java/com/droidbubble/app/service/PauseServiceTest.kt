package com.droidbubble.app.service

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.island.IslandStateManager
import com.droidbubble.app.model.IslandSettings
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

/** C4.1 and C4.2: the notification's Pause and Resume actions pause the island and change the notification. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class PauseServiceTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val settings = MutableSharedFlow<IslandSettings>(replay = 1)
    private var stored = IslandSettings()

    @Before
    fun setUp() {
        IslandStateManager.resetForTest()
        IslandOverlayService.settingsFlowForTest = settings
        // The DataStore is a process singleton; the pause writes into the test flow instead
        IslandPause.writerForTest = { update ->
            stored = update(stored)
            settings.tryEmit(stored)
        }
        ShadowSettings.setCanDrawOverlays(true)
    }

    @After
    fun tearDown() {
        IslandOverlayService.settingsFlowForTest = null
        IslandPause.writerForTest = null
        IslandStateManager.resetForTest()
    }

    private fun idle() = repeat(3) { shadowOf(Looper.getMainLooper()).idle() }

    private fun actionTitles(): List<String> {
        val nm = context.getSystemService(NotificationManager::class.java)
        val n = shadowOf(nm).getNotification(IslandOverlayService.NOTIFICATION_ID)
        assertNotNull("the service notification is posted", n)
        return n.actions.orEmpty().map { it.title.toString() }
    }

    @Test
    fun pauseAction_pausesForAnHour_andTheNotificationOffersResume() {
        val controller = Robolectric.buildService(IslandOverlayService::class.java, Intent(IslandOverlayService.ACTION_START))
            .create().startCommand(0, 1)
        settings.tryEmit(stored)
        idle()
        val service = controller.get()
        assertNotNull(service.overlayViewForTest)
        assertEquals(listOf("Pause for 1 hour"), actionTitles())

        val before = System.currentTimeMillis()
        service.onStartCommand(Intent(IslandOverlayService.ACTION_PAUSE), 0, 2)
        idle()
        val after = System.currentTimeMillis()

        val until = stored.pausedUntilEpochMs
        assertTrue("paused for about an hour", until in (before + 3_600_000L)..(after + 3_600_000L))
        assertNull("the overlay is gone while paused", service.overlayViewForTest)
        assertEquals(listOf("Resume"), actionTitles())

        service.onStartCommand(Intent(IslandOverlayService.ACTION_RESUME), 0, 3)
        idle()
        assertEquals(0L, stored.pausedUntilEpochMs)
        assertNotNull("the overlay is back after Resume", service.overlayViewForTest)
        assertEquals(listOf("Pause for 1 hour"), actionTitles())
        controller.destroy()
        idle()
    }
}
