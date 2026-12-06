package com.droidbubble.app.island.activity

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.fixtures.NotificationFixtures
import com.droidbubble.app.island.IslandFlags
import com.droidbubble.app.island.LiveActivityKind
import com.droidbubble.app.island.activity.adapters.AdapterContext
import com.droidbubble.app.island.activity.adapters.AdapterOutcome
import com.droidbubble.app.island.activity.adapters.AdapterRegistry
import com.droidbubble.app.island.activity.adapters.SnapshotDetails
import com.droidbubble.app.island.activity.adapters.SnapshotReader
import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.model.NotificationInfo
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A3.2, A3.3, A3.6: what the structured adapters add on top of the legacy rules. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class StructuredAdaptersTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @After
    fun tearDown() {
        IslandFlags.navigationRow = true
    }

    private fun post(name: String): NotificationInfo {
        val f = NotificationFixtures.load(context, name)
        val snapshot = SnapshotReader.read(f.sbn, lowImportance = false, iconName = { null })
        val ctx = AdapterContext(
            IslandSettings(showNotifications = true), null, { null },
            { SnapshotDetails("App", null, null, null, null) }, { _, raw, _ -> raw },
            nowMs = NotificationFixtures.NOW_MS,
        )
        return (AdapterRegistry.adapt(snapshot, ctx) as AdapterOutcome.Post).info
    }

    @Test
    fun screeningCall_isMarked() {
        assertEquals(true, post("call/gphone_screening_en").callScreening)
        assertEquals(false, post("call/gphone_incoming_en").callScreening)
    }

    @Test
    fun navigation_isParsed_andStaysADownloadCardWhileItsSwitchIsOff() {
        IslandFlags.navigationRow = false
        val info = post("nav/gmaps_turn_en")
        assertNotNull(info.navigation)
        assertEquals("200 m", info.navigation?.distanceText)
        assertEquals(LiveActivityKind.NONE, info.kind)
    }

    @Test
    fun navigationRow_switchOn_makesItALiveTrackingRow() {
        IslandFlags.navigationRow = true
        val info = post("nav/gmaps_turn_en")
        assertEquals(LiveActivityKind.TRACKING, info.kind)
        assertEquals("200 m", info.shortCriticalText)
        // Arabic: the distance exactly as the app wrote it
        assertEquals("200 م", post("nav/gmaps_turn_ar").shortCriticalText)
    }

    @Test
    fun aPlainMessage_isUntouched() {
        val info = post("message/telegram_en")
        assertNull(info.navigation)
        assertNull(info.chipMinutes)
    }
}
