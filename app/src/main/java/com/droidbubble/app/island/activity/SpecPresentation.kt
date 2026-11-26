package com.droidbubble.app.island.activity

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.droidbubble.app.island.ExpandedFlashlightView
import com.droidbubble.app.island.ExpandedMediaView
import com.droidbubble.app.island.ExpandedNotificationView
import com.droidbubble.app.island.ExpandedProgressView
import com.droidbubble.app.island.ExpandedRecordingView
import com.droidbubble.app.island.IslandStateManager
import com.droidbubble.app.island.cardHeightFor
import com.droidbubble.app.island.openTarget
import com.droidbubble.app.model.IslandPriority

/**
 * A1.8: the bucket name the scene, the window maths and the shell still key on. A2.2 moves the
 * scene to the arbiter; A1.9 removes what is left of IslandPriority in presentation.
 */
val LiveActivitySpec.legacyPriority: IslandPriority
    get() = when (kind) {
        ActivityKind.MEDIA -> IslandPriority.MEDIA
        ActivityKind.PROGRESS -> IslandPriority.PROGRESS
        ActivityKind.FLASHLIGHT -> IslandPriority.FLASHLIGHT
        ActivityKind.SCREEN_RECORDING -> IslandPriority.SCREEN_RECORDING
        else -> IslandPriority.POP_NOTIFICATION
    }

/**
 * A1.8: opens what the activity says it opens (B6: its own intent first, the app's launcher as
 * the fallback). A notification card then counts as opened, so an auto-cancel one clears.
 */
fun openSpec(context: Context, spec: LiveActivitySpec?) {
    if (spec == null) return
    if (spec.open == OpenTarget.None) return
    openTarget(context, spec.open.contentIntent, spec.open.packageName)
    if (spec.source == ActivitySource.NOTIFICATION && spec.kind != ActivityKind.PROGRESS) {
        IslandStateManager.onNotificationOpened()
    }
}

/**
 * A1.8: the expanded card's height for [spec]. It delegates to today's measured heights and
 * table (cardHeightFor), chosen by the presentation; V4 swaps in measured heights later.
 */
fun heightFor(
    spec: LiveActivitySpec?,
    scale: Float,
    notifHeight: Dp,
    progressHeight: Dp? = null,
    fontScale: Float = 1f,
    mediaHeight: Dp? = null,
): Dp = cardHeightFor(spec?.legacyPriority, scale, notifHeight, progressHeight, fontScale, mediaHeight)

/**
 * A1.8: the expanded card for [spec], picked by its [ExpandedPresentation]. Every presentation
 * draws an existing composable:
 * - call, alert, timer / recording / tracking / score rows and the plain card: the notification
 *   card, which hands the live kinds to their native rows (LiveCallView, LiveAlertView,
 *   LiveTimerRow, LiveRecordingRow, LiveTrackingRow, LiveScoreRow);
 * - the screen recorder's row, the download card, the media card and the flashlight card.
 */
@Composable
fun ExpandedSpecContent(
    spec: LiveActivitySpec,
    onCollapse: () -> Unit,
    scale: Float,
    onSetFlashlightLevel: (Int) -> Unit = { IslandStateManager.setFlashlightBrightness(it) },
    onTurnOffFlashlight: () -> Unit = { IslandStateManager.turnOffFlashlight() },
) {
    when (val payload = spec.payload) {
        is ActivityPayload.Notification -> when (spec.expanded.presentation) {
            ExpandedPresentation.PROGRESS_CARD -> ExpandedProgressView(payload.info, onCollapse, scale)
            else -> ExpandedNotificationView(payload.info, onCollapse, scale)
        }
        is ActivityPayload.Media -> ExpandedMediaView(payload.info, onCollapse, scale)
        is ActivityPayload.ScreenRecording -> ExpandedRecordingView(payload.state, onCollapse, scale)
        is ActivityPayload.Torch -> ExpandedFlashlightView(
            level = payload.level,
            onSetLevel = onSetFlashlightLevel,
            onTurnOff = onTurnOffFlashlight,
            onCollapse = onCollapse,
            scale = scale,
        )
        is ActivityPayload.System -> Unit
    }
}
