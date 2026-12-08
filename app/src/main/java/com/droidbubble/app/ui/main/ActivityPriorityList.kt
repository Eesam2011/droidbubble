package com.droidbubble.app.ui.main

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.droidbubble.app.icons.AppIcons

/** C5.6: [list] with the item at [from] moved to [to]; out-of-range or equal indices return [list] unchanged. */
fun movedTo(list: List<String>, from: Int, to: Int): List<String> {
    if (from == to || from !in list.indices || to !in list.indices) return list
    val m = list.toMutableList()
    m.add(to, m.removeAt(from))
    return m
}

internal fun activityTitle(key: String): String = when (key) {
    "CALL" -> "Phone Calls"
    "MEDIA" -> "Media Player"
    "NOTIFICATION" -> "Message Notifications"
    "PROGRESS" -> "Live Progress & Activities"
    "RECORDING" -> "Screen Recording Indicator"
    "FLASHLIGHT" -> "Flashlight Indicator"
    else -> key
}

internal fun activityIcon(key: String): ImageVector = when (key) {
    "CALL" -> AppIcons.Call
    "MEDIA" -> AppIcons.MusicNote
    "NOTIFICATION" -> AppIcons.Notifications
    "PROGRESS" -> AppIcons.Animation
    "RECORDING" -> AppIcons.Videocam
    "FLASHLIGHT" -> AppIcons.FlashlightOn
    else -> AppIcons.Apps
}

/**
 * C5.6: the draggable island-activity priority list. Rows reorder by dragging the handle, or with the
 * "Move up / Move to top / Move down" accessibility actions. [onMove] fires once per completed
 * reorder (drag end or action); the caller persists it. [trailingRow] is drawn last in the same column.
 */
@Composable
fun ActivityPriorityList(
    keys: List<String>,
    checked: (String) -> Boolean,
    onMove: (from: Int, to: Int) -> Unit,
    onToggle: (key: String, on: Boolean) -> Unit,
    hapticsEnabled: Boolean,
    onDraggingChange: (Boolean) -> Unit = {},
    trailingRow: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val local = remember { keys.toMutableStateList() }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragStartIndex by remember { mutableStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var itemHeightPx by remember { mutableFloatStateOf(0f) }

    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnDragging by rememberUpdatedState(onDraggingChange)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)

    LaunchedEffect(keys) {
        if (draggingKey == null && local.toList() != keys) {
            local.clear()
            local.addAll(keys)
        }
    }

    val cardGapPx = with(density) { 4.dp.toPx() }
    val effectiveCardHeight = if (itemHeightPx > 0f) itemHeightPx else with(density) { 64.dp.toPx() }
    val confirmHaptic =
        if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CLOCK_TICK

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        local.forEachIndexed { index, featureKey ->
            key(featureKey) {
                val currentKey = featureKey
                val isBeingDragged = draggingKey == currentKey
                val zIdx = if (isBeingDragged) 10f else 1f
                // The trailing row below closes the group
                val itemPosition = if (index == 0) GroupPosition.TOP else GroupPosition.MIDDLE
                val isFeatureChecked = checked(currentKey)
                val count = local.size

                val cardModifier = Modifier
                    .fillMaxWidth()
                    .testTag("activity_row_$currentKey")
                    .semantics {
                        stateDescription = "Position ${index + 1} of $count"
                        val actions = mutableListOf<CustomAccessibilityAction>()
                        if (index > 0) {
                            actions += CustomAccessibilityAction("Move up") { onMove(index, index - 1); true }
                            actions += CustomAccessibilityAction("Move to top") { onMove(index, 0); true }
                        }
                        if (index < count - 1) {
                            actions += CustomAccessibilityAction("Move down") { onMove(index, index + 1); true }
                        }
                        customActions = actions
                    }
                    .zIndex(zIdx)
                    .onGloballyPositioned { coords ->
                        if (!isBeingDragged && coords.size.height > 0) {
                            itemHeightPx = coords.size.height.toFloat() + cardGapPx
                        }
                    }
                    .graphicsLayer {
                        if (isBeingDragged) {
                            translationY = dragOffset
                            scaleX = 1.02f
                            scaleY = 1.02f
                            shadowElevation = 14.dp.toPx()
                        }
                    }

                SettingsCardItem(
                    position = if (isBeingDragged) GroupPosition.SINGLE else itemPosition,
                    modifier = cardModifier,
                    isActive = isFeatureChecked
                ) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text(activityTitle(currentKey), fontWeight = FontWeight.SemiBold) },
                        leadingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .testTag("activity_handle_$currentKey")
                                        .size(48.dp)
                                        .pointerInput(currentKey) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    currentOnDragging(true)
                                                    draggingKey = currentKey
                                                    dragStartIndex = local.indexOf(currentKey)
                                                    dragOffset = 0f
                                                    if (currentHaptics) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                },
                                                onDragEnd = {
                                                    if (draggingKey == currentKey) {
                                                        val from = dragStartIndex
                                                        val to = local.indexOf(currentKey)
                                                        if (from >= 0 && to >= 0 && from != to) currentOnMove(from, to)
                                                        if (currentHaptics) view.performHapticFeedback(confirmHaptic)
                                                    }
                                                    draggingKey = null
                                                    dragStartIndex = -1
                                                    currentOnDragging(false)
                                                    dragOffset = 0f
                                                },
                                                onDragCancel = {
                                                    // Drop the live preview; the caller's order is unchanged
                                                    if (draggingKey == currentKey && dragStartIndex >= 0) {
                                                        val to = local.indexOf(currentKey)
                                                        if (to >= 0 && to != dragStartIndex) {
                                                            local.add(dragStartIndex, local.removeAt(to))
                                                        }
                                                    }
                                                    draggingKey = null
                                                    dragStartIndex = -1
                                                    currentOnDragging(false)
                                                    dragOffset = 0f
                                                },
                                                onVerticalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    if (draggingKey != currentKey) return@detectVerticalDragGestures
                                                    dragOffset += dragAmount
                                                    val currentIndex = local.indexOf(currentKey)
                                                    if (currentIndex == -1) return@detectVerticalDragGestures
                                                    val step = if (itemHeightPx > 0f) itemHeightPx else effectiveCardHeight
                                                    val threshold = step * 0.5f
                                                    if (dragOffset > threshold && currentIndex < local.lastIndex) {
                                                        local.add(currentIndex + 1, local.removeAt(currentIndex))
                                                        dragOffset -= step
                                                        if (currentHaptics) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    } else if (dragOffset < -threshold && currentIndex > 0) {
                                                        local.add(currentIndex - 1, local.removeAt(currentIndex))
                                                        dragOffset += step
                                                        if (currentHaptics) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    }
                                                }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Menu,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Icon(
                                    imageVector = activityIcon(currentKey),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        trailingContent = {
                            Switch(
                                checked = isFeatureChecked,
                                onCheckedChange = { on -> onToggle(currentKey, on) }
                            )
                        }
                    )
                }
            }
        }

        trailingRow()
    }
}
