package com.droidbubble.app.sources

import com.droidbubble.app.island.IslandStateManager
import com.droidbubble.app.island.activity.ActivityKind
import com.droidbubble.app.island.activity.Tier
import com.droidbubble.app.model.NotificationInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** A7.1: glances as T4 store entries, one per kind, never over a ringing call or alarm. */
@OptIn(ExperimentalCoroutinesApi::class)
class SystemActivitySourceTest {

    private val scheduler = TestCoroutineScheduler()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher(scheduler))
        IslandStateManager.resetForTest()
    }

    @After
    fun tearDown() {
        IslandStateManager.resetForTest()
        Dispatchers.resetMain()
    }

    private val glances get() = IslandStateManager.store.activities.value.values.filter { it.kind == ActivityKind.GLANCE }

    @Test
    fun aGlanceIsAT4EntryThatExpires() {
        val now = 1_000L
        val spec = SystemActivitySource.spec(SystemActivitySource.Glance.CHARGING, now, ttlMs = 4_000L, text = "40")
        assertEquals(Tier.T4_GLANCE, spec.tier)
        assertEquals(now + 4_000L, spec.expiresAt)
        assertEquals("sys:charging", spec.id.value)
    }

    @Test
    fun theSameKindReplaces() {
        IslandStateManager.triggerChargingEvent(40)
        IslandStateManager.triggerChargingEvent(41)
        assertEquals(1, glances.size)
        IslandStateManager.triggerBluetoothEvent()
        assertEquals(2, glances.size)
    }

    @Test
    fun noGlanceOverARingingCallOrAlarm() {
        IslandStateManager.updateNotification(
            NotificationInfo(key = "a", packageName = "com.google.android.deskclock", appName = "Clock", title = "Wake up",
                text = "7:00 AM", isAlert = true, isOngoing = true)
        )
        IslandStateManager.triggerChargingEvent(40)
        assertNull(IslandStateManager.activeCharging.value)
        assertTrue(glances.isEmpty())
    }
}
