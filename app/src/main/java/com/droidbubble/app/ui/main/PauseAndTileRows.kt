package com.droidbubble.app.ui.main

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.droidbubble.app.R
import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.service.IslandPause
import com.droidbubble.app.service.IslandTileService

/** C4.2: the master switch row's supporting text while paused, or null. */
fun pausedLine(settings: IslandSettings, now: Long, timeText: (Long) -> String): String? =
    if (settings.isEnabled && settings.isPaused(now)) "Paused until ${timeText(settings.pausedUntilEpochMs)}" else null

/** C4.2: "Paused until 15:40" with Resume, under the Enable Island switch. */
@Composable
fun PausedRow(text: String, onResume: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onResume) { Text("Resume") }
    }
}

private const val PREFS = "droidbubble_ui"
private const val KEY_TILE_ADDED = "qs_tile_added"

/**
 * C4.3: "Add Quick Settings tile" (Android 13+), under the master switch. It asks the system to
 * add the Island tile, and hides for good once the tile is added or was already there.
 */
@Composable
fun AddTileButton(modifier: Modifier = Modifier) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var added by remember { mutableStateOf(prefs.getBoolean(KEY_TILE_ADDED, false)) }
    if (added) return
    TextButton(
        onClick = {
            val sbm = context.getSystemService(StatusBarManager::class.java) ?: return@TextButton
            runCatching {
                sbm.requestAddTileService(
                    ComponentName(context, IslandTileService::class.java),
                    context.getString(R.string.tile_label),
                    Icon.createWithResource(context, R.drawable.ic_notification_island),
                    ContextCompat.getMainExecutor(context)
                ) { result ->
                    if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                        result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                    ) {
                        prefs.edit().putBoolean(KEY_TILE_ADDED, true).apply()
                        added = true
                    }
                }
            }
        },
        modifier = modifier.padding(start = 4.dp)
    ) { Text("Add Quick Settings tile") }
}

/** C4.2: the current pause text for the row, using the phone's clock format. */
@Composable
fun rememberPausedLine(settings: IslandSettings): String? {
    val context = LocalContext.current
    return pausedLine(settings, System.currentTimeMillis()) { IslandPause.timeText(context, it) }
}
