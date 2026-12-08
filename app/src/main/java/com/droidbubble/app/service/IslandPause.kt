package com.droidbubble.app.service

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService
import com.droidbubble.app.data.SettingsRepository
import com.droidbubble.app.model.IslandSettings
import java.util.Date

/**
 * C4.1: the timed pause. It's a persisted setting ([IslandSettings.pausedUntilEpochMs]), so a new
 * notification can't undo it and a process restart keeps it. The overlay service watches the setting
 * (removes the overlay, re-posts its notification, schedules the resume); the tile is asked to refresh.
 */
object IslandPause {

    const val DEFAULT_DURATION_MS = 3_600_000L

    /** Tests only: replaces the DataStore write (a process singleton that service tests can't use). */
    @androidx.annotation.VisibleForTesting
    @JvmField
    var writerForTest: (((IslandSettings) -> IslandSettings) -> Unit)? = null

    /** Pauses the island for [durationMs] from [now]. */
    suspend fun pauseFor(
        context: Context,
        durationMs: Long = DEFAULT_DURATION_MS,
        now: Long = System.currentTimeMillis(),
    ) = write(context) { it.copy(pausedUntilEpochMs = now + durationMs) }

    /** Ends a pause now. */
    suspend fun resume(context: Context) = write(context) { it.copy(pausedUntilEpochMs = 0L) }

    private suspend fun write(context: Context, update: (IslandSettings) -> IslandSettings) {
        val app = context.applicationContext
        val test = writerForTest
        if (test != null) test(update) else SettingsRepository(app).updateSettings(update)
        // The service re-posts its notification when it sees the setting change
        requestTileRefresh(app)
    }

    /** Asks the system to re-read the tile now (a no-op while the tile isn't added). */
    fun requestTileRefresh(context: Context) {
        runCatching {
            TileService.requestListeningState(
                context.applicationContext,
                ComponentName(context.applicationContext, IslandTileService::class.java)
            )
        }
    }

    /** "15:40" or "3:40 PM", in the user's 12/24 hour setting. For "Paused until <time>". */
    fun timeText(context: Context, epochMs: Long): String =
        android.text.format.DateFormat.getTimeFormat(context).format(Date(epochMs))
}
