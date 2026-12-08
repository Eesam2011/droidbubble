package com.droidbubble.app.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.droidbubble.app.MainActivity
import com.droidbubble.app.data.SettingsRepository
import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.ui.main.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** What a tap on the tile does (C4.3). */
enum class TileAction { OPEN_APP, ENABLE, RESUME, PAUSE }

/** What the tile shows and does for one state of the island. */
data class TileModel(
    val state: Int,
    val subtitle: String,
    val stateDescription: String,
    val action: TileAction,
)

/**
 * C4.3: the tile's four states. [timeText] formats a time of day the way the user's clock does
 * ("15:40" or "3:40 PM"). Pure, so every row can be tested.
 */
fun tileModel(
    settings: IslandSettings,
    overlayGranted: Boolean,
    now: Long,
    timeText: (Long) -> String,
): TileModel = when {
    !overlayGranted -> TileModel(Tile.STATE_UNAVAILABLE, "Setup needed", "Setup needed", TileAction.OPEN_APP)
    !settings.isEnabled -> TileModel(Tile.STATE_INACTIVE, "Off", "Off", TileAction.ENABLE)
    settings.isPaused(now) -> {
        val text = "Paused until ${timeText(settings.pausedUntilEpochMs)}"
        TileModel(Tile.STATE_INACTIVE, text, text, TileAction.RESUME)
    }
    else -> TileModel(Tile.STATE_ACTIVE, "On", "On", TileAction.PAUSE)
}

/** The "Island" Quick Settings tile: turn on, pause for an hour, resume. */
class IslandTileService : TileService() {

    private var scope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        val s = CoroutineScope(Dispatchers.Main + SupervisorJob())
        scope?.cancel()
        scope = s
        s.launch { refresh() }
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val s = scope ?: CoroutineScope(Dispatchers.Main + SupervisorJob()).also { scope = it }
        s.launch {
            val settings = readSettings()
            val model = tileModel(settings, PermissionHelper.isOverlayGranted(this@IslandTileService), System.currentTimeMillis(), ::timeText)
            when (model.action) {
                TileAction.OPEN_APP -> openApp()
                TileAction.ENABLE -> {
                    SettingsRepository(applicationContext).updateSettings { it.copy(isEnabled = true) }
                    // Same start rule as MainActivity: only with the overlay permission
                    if (PermissionHelper.isOverlayGranted(this@IslandTileService)) {
                        IslandOverlayService.start(this@IslandTileService)
                    }
                }
                TileAction.RESUME -> IslandPause.resume(this@IslandTileService)
                TileAction.PAUSE -> IslandPause.pauseFor(this@IslandTileService)
            }
            refresh()
        }
    }

    private suspend fun readSettings(): IslandSettings =
        SettingsRepository(applicationContext).settingsFlow.first()

    private fun timeText(epochMs: Long) = IslandPause.timeText(this, epochMs)

    private suspend fun refresh() {
        val settings = readSettings()
        val tile = qsTile ?: return
        val model = tileModel(settings, PermissionHelper.isOverlayGranted(this), System.currentTimeMillis(), ::timeText)
        tile.label = "Island"
        tile.state = model.state
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = model.subtitle
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) tile.stateDescription = model.stateDescription
        tile.updateTile()
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
