package com.droidbubble.app.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidbubble.app.icons.AppIcons
import kotlin.math.roundToInt

/** C5.3: the main screen's quiet "App updates" row. */
object UpdateRowTestTags {
    const val ROW = "update_row"
}

/** C5.3: the row's supporting text for each state. */
fun updateRowText(state: MainScreenViewModel.UpdateState, currentVersion: String): String = when (state) {
    is MainScreenViewModel.UpdateState.Checking -> "Checking…"
    is MainScreenViewModel.UpdateState.UpToDate -> "Version $currentVersion · Up to date"
    is MainScreenViewModel.UpdateState.Available -> "Update available · ${state.release.version}"
    is MainScreenViewModel.UpdateState.Downloading -> "Downloading · ${(state.progress * 100).roundToInt()}%"
    is MainScreenViewModel.UpdateState.Error -> "Couldn't check. Tap to try again"
    else -> "Version $currentVersion · Tap to check"
}

/**
 * C5.3: a standard settings row instead of the old always-primary banner. Tonal
 * (secondaryContainer) only while an update is available; it then opens the update sheet.
 */
@Composable
fun UpdateRow(
    state: MainScreenViewModel.UpdateState,
    currentVersion: String,
    onCheck: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val available = state is MainScreenViewModel.UpdateState.Available
    val busy = state is MainScreenViewModel.UpdateState.Checking || state is MainScreenViewModel.UpdateState.Downloading
    val tonal = available || state is MainScreenViewModel.UpdateState.Downloading
    val rowModifier = modifier
        .testTag(UpdateRowTestTags.ROW)
        .clickable(enabled = !busy || state is MainScreenViewModel.UpdateState.Downloading) {
            if (tonal) onOpen() else onCheck()
        }
    val content: @Composable () -> Unit = {
        ListItem(
            modifier = rowModifier,
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text("App updates", fontWeight = FontWeight.SemiBold) },
            supportingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        updateRowText(state, currentVersion),
                        // C5.4: a steady percentage while downloading
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                    )
                    if (state is MainScreenViewModel.UpdateState.Available && state.release.isBeta) {
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)) {
                            Text(
                                text = "BETA",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            },
            leadingContent = {
                when (state) {
                    is MainScreenViewModel.UpdateState.Checking ->
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    is MainScreenViewModel.UpdateState.Available, is MainScreenViewModel.UpdateState.Downloading ->
                        Icon(AppIcons.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    is MainScreenViewModel.UpdateState.UpToDate ->
                        Icon(AppIcons.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    else ->
                        Icon(AppIcons.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            trailingContent = if (tonal) {
                { Icon(AppIcons.KeyboardArrowRight, contentDescription = null) }
            } else null
        )
    }
    if (tonal) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = getGroupedShape(GroupPosition.SINGLE),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ) { content() }
    } else {
        SettingsCardItem(position = GroupPosition.SINGLE) { content() }
    }
}
