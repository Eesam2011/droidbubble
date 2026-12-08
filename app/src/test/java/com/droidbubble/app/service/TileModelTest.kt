package com.droidbubble.app.service

import android.service.quicksettings.Tile
import com.droidbubble.app.model.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Test

/** C4.3: the four rows of the tile's state table. */
class TileModelTest {

    private val now = 1_000_000L
    private val time: (Long) -> String = { "T$it" }

    @Test
    fun overlayNotGranted_isUnavailableAndOpensTheApp() {
        val m = tileModel(IslandSettings(), overlayGranted = false, now = now, timeText = time)
        assertEquals(TileModel(Tile.STATE_UNAVAILABLE, "Setup needed", "Setup needed", TileAction.OPEN_APP), m)
    }

    @Test
    fun disabled_isInactiveAndEnables() {
        val m = tileModel(IslandSettings(isEnabled = false), overlayGranted = true, now = now, timeText = time)
        assertEquals(TileModel(Tile.STATE_INACTIVE, "Off", "Off", TileAction.ENABLE), m)
    }

    @Test
    fun paused_isInactiveAndResumes() {
        val until = now + 3_600_000L
        val m = tileModel(IslandSettings(pausedUntilEpochMs = until), overlayGranted = true, now = now, timeText = time)
        assertEquals(TileModel(Tile.STATE_INACTIVE, "Paused until T$until", "Paused until T$until", TileAction.RESUME), m)
    }

    @Test
    fun running_isActiveAndPauses() {
        val m = tileModel(IslandSettings(), overlayGranted = true, now = now, timeText = time)
        assertEquals(TileModel(Tile.STATE_ACTIVE, "On", "On", TileAction.PAUSE), m)
    }

    @Test
    fun expiredPause_countsAsRunning() {
        val m = tileModel(IslandSettings(pausedUntilEpochMs = now - 1), overlayGranted = true, now = now, timeText = time)
        assertEquals(TileAction.PAUSE, m.action)
    }

    @Test
    fun missingPermission_winsOverDisabledAndPaused() {
        val s = IslandSettings(isEnabled = false, pausedUntilEpochMs = now + 1)
        assertEquals(TileAction.OPEN_APP, tileModel(s, overlayGranted = false, now = now, timeText = time).action)
    }
}
