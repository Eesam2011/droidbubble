package com.droidbubble.app.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.droidbubble.app.icons.AppIcons
import com.droidbubble.app.island.IslandStateManager
import com.droidbubble.app.island.LiveActivityTester
import com.droidbubble.app.model.IslandPriority
import com.droidbubble.app.model.IslandSettings

/** C2.2: true when the island is on screen to preview: switched on, allowed to draw, not paused. */
fun islandPreviewable(settings: IslandSettings, overlayGranted: Boolean, now: Long): Boolean =
    settings.isEnabled && overlayGranted && !settings.isPaused(now)

/** C2.2: the page's one-line hint, or null when the preview shows. */
fun islandPreviewHint(settings: IslandSettings, overlayGranted: Boolean, now: Long): String? = when {
    !islandPreviewable(settings, overlayGranted, now) -> "Turn on the island to see your changes live."
    !settings.showLiveProgress -> "Turn on Live Progress & Activities to preview."
    else -> null
}

/**
 * C2.2: while the page is in the foreground, the real island shows the "Preview" sample, unless
 * something real is already on it (then that is the preview). It is cleared on ON_STOP (Home,
 * another app) and when the page leaves.
 */
@Composable
fun IslandPreviewEffect(
    running: Boolean,
    show: () -> Unit = LiveActivityTester::showPreview,
    clear: () -> Unit = LiveActivityTester::clearPreview,
    occupied: () -> Boolean = { IslandStateManager.isOccupied },
) {
    val owner = LocalLifecycleOwner.current
    val isRunning by rememberUpdatedState(running)
    val doShow by rememberUpdatedState(show)
    val doClear by rememberUpdatedState(clear)
    val isOccupied by rememberUpdatedState(occupied)
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (isRunning && !isOccupied()) doShow()
                Lifecycle.Event.ON_STOP -> doClear()
                else -> Unit
            }
        }
        // A page opened inside a started activity still gets ON_START: addObserver replays it
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            doClear()
        }
    }
}

/** C2.2: the hint card at the top of the page when there's nothing to preview on. */
@Composable
fun IslandPreviewHint(text: String, modifier: Modifier = Modifier) {
    SettingsCardItem(position = GroupPosition.SINGLE, modifier = modifier) {
        Row(
            // The same keylines as a ListItem row: 16 dp padding, 16 dp between icon and text
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(AppIcons.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * C2.2: opens the island's card for a short look; the usual auto-collapse, or a tap outside,
 * folds it back. Opens the progress card (the sample) when there is one, else whatever shows.
 */
@Composable
fun PreviewExpandedButton(modifier: Modifier = Modifier, enabled: Boolean = true) {
    FilledTonalButton(
        onClick = {
            val priority = if (IslandStateManager.activeProgress.value != null) IslandPriority.PROGRESS else null
            IslandStateManager.expand(priority)
        },
        enabled = enabled,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = "Preview expanded island" }
    ) {
        Text("Preview expanded")
    }
}

/** C2.2: [islandPreviewable] for the current context. */
@Composable
fun rememberIslandPreviewable(settings: IslandSettings): Boolean {
    val context = LocalContext.current
    return islandPreviewable(settings, PermissionHelper.isOverlayGranted(context), System.currentTimeMillis())
}
