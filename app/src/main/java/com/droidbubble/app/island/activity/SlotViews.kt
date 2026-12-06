package com.droidbubble.app.island.activity

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.droidbubble.app.island.BUBBLE_RING_STROKE
import com.droidbubble.app.island.FadingName
import com.droidbubble.app.island.IslandIcons
import com.droidbubble.app.island.IslandTokens
import com.droidbubble.app.island.IslandType
import com.droidbubble.app.island.LiveWaveform
import com.droidbubble.app.island.LocalIslandType
import com.droidbubble.app.island.NotificationAvatar
import com.droidbubble.app.island.PulsingRecordingDot
import com.droidbubble.app.island.RollingNumberText
import com.droidbubble.app.island.TimerClockIcon
import com.droidbubble.app.island.TimerRingIcon
import com.droidbubble.app.island.bubbleNumeralFits
import com.droidbubble.app.island.bubbleRingDiameter
import com.droidbubble.app.island.icon.iconEffect
import com.droidbubble.app.island.layout.CompactFit
import com.droidbubble.app.island.layout.CompactSlots
import com.droidbubble.app.island.layout.CompactText
import com.droidbubble.app.island.layout.rememberCompactFit
import com.droidbubble.app.island.layout.rememberProgressAnimatable
import com.droidbubble.app.island.motion.LocalIslandMotion
import com.droidbubble.app.island.motion.MotionTween
import com.droidbubble.app.island.rememberLiveTimerText
import kotlin.math.roundToInt

/** A1.5: where a slot is drawn. */
enum class SlotPlace { COMPACT_LEADING, COMPACT_TRAILING, MINIMAL }

/** The F2 / V5.1 colour of an accent role. MEDIA (the album accent) falls back to the control colour. */
fun AccentRole.color(): Color = when (this) {
    AccentRole.RECORDING -> IslandTokens.Recording
    AccentRole.TIMER -> IslandTokens.Timer
    AccentRole.STOPWATCH -> IslandTokens.Stopwatch
    AccentRole.SUCCESS -> IslandTokens.Success
    AccentRole.WARNING -> IslandTokens.Warning
    AccentRole.INFO -> IslandTokens.Info
    AccentRole.NEUTRAL -> IslandTokens.TextBody
    AccentRole.CONTROL, AccentRole.MEDIA -> IslandTokens.ControlLight
}

/** The V7 compact glyph for an [IslandIcon]. */
fun IslandIcon.vector(): ImageVector = when (this) {
    IslandIcon.NOTIFICATION, IslandIcon.RINGER_ON -> IslandIcons.Compact.Notification
    IslandIcon.CALL, IslandIcon.VIDEO_CALL -> IslandIcons.Compact.Call
    IslandIcon.FLASHLIGHT -> IslandIcons.Compact.Flashlight
    IslandIcon.DOWNLOAD -> IslandIcons.Compact.Download
    IslandIcon.MUSIC -> IslandIcons.Compact.MusicNote
    IslandIcon.MIC -> IslandIcons.Compact.Mic
    IslandIcon.TIMER -> IslandIcons.Compact.Timer
    IslandIcon.ALARM -> IslandIcons.Compact.Alarm
    IslandIcon.DELIVERY, IslandIcon.NAVIGATION -> IslandIcons.Compact.Delivery
    IslandIcon.SPORTS -> IslandIcons.Compact.Sports
    IslandIcon.CHARGING -> IslandIcons.Compact.Charging
    IslandIcon.BLUETOOTH -> IslandIcons.Compact.Bluetooth
    IslandIcon.WIFI -> IslandIcons.Compact.Wifi
    IslandIcon.UNLOCKED, IslandIcon.SHIELD -> IslandIcons.Compact.Unlocked
    IslandIcon.RINGER_SILENT -> IslandIcons.Compact.RingerSilent
    IslandIcon.RINGER_VIBRATE -> IslandIcons.Compact.RingerVibrate
    IslandIcon.CAMERA -> IslandIcons.Compact.Notification
}

private val SlotPlace.glyph: Dp get() = if (this == SlotPlace.MINIMAL) IslandTokens.Glyph.Bubble else IslandTokens.Glyph.Compact
private val SlotPlace.art: Dp get() = if (this == SlotPlace.MINIMAL) IslandTokens.Glyph.BubbleArt else IslandTokens.Glyph.CompactArt

/**
 * A1.5: draws one [Slot] of [spec] at [place] with today's components and sizes.
 *
 * - Text, timer, progress, recording dot and score slots are drawn here, exactly as the pill and
 *   bubble drew them before (so the S2 screenshots don't change when A1.6 routes through here).
 * - [Slot.Custom] calls [custom]: today's bespoke pieces (the album cover, the equalizer, the
 *   torch, the notification's leading picture with its I3 effects) stay where they are and are
 *   handed in by the caller.
 * - Icon, image, ring, clock face and waveform slots are drawn generically for adapters that
 *   produce them (A3.6 navigation, A7 glances, A8.1 pins); the legacy notifications use
 *   [CustomSlot.LEGACY] for their leading picture instead, which keeps their icon effects.
 *
 * [maxSide] and [trailingPad] are the pill's V3.2 limits for a name.
 */
@Composable
fun SlotView(
    slot: Slot,
    spec: LiveActivitySpec?,
    place: SlotPlace,
    modifier: Modifier = Modifier,
    maxSide: Dp = Dp.Infinity,
    trailingPad: Dp = 0.dp,
    custom: @Composable (CustomSlot) -> Unit = {},
) {
    val accent = spec?.accent ?: AccentRole.CONTROL
    when (slot) {
        Slot.Empty -> Unit
        is Slot.Custom -> custom(slot.key)
        is Slot.Text -> if (slot.numeric) {
            RollingNumberText(
                text = slot.text,
                color = (slot.tint ?: accent).color(),
                fontSize = IslandType.CompactValue,
                lineHeight = LocalIslandType.current.compactLabelLineHeight,
                fontWeight = FontWeight.SemiBold,
                countDown = slot.countDown,
                modifier = modifier,
            )
        } else {
            NameText(slot.text, maxSide, trailingPad, (slot.tint ?: AccentRole.CONTROL).color())
        }
        is Slot.Timer -> {
            val text = rememberLiveTimerText(slot.baseWallMs, slot.countDown) ?: slot.pausedText
            if (text != null) {
                RollingNumberText(
                    text = text,
                    color = (slot.tint ?: accent).color(),
                    fontSize = IslandType.CompactValue,
                    lineHeight = LocalIslandType.current.compactLabelLineHeight,
                    fontWeight = FontWeight.SemiBold,
                    countDown = slot.rollDown ?: slot.countDown,
                    modifier = modifier,
                )
            }
        }
        is Slot.Progress -> if (place == SlotPlace.MINIMAL) ProgressRing(slot) else ProgressValue(slot)
        Slot.RecordingDot -> PulsingRecordingDot(modifier)
        is Slot.Score -> RollingNumberText(
            text = "${slot.home}–${slot.away}",
            color = accent.color(),
            fontSize = IslandType.CompactValue,
            lineHeight = LocalIslandType.current.compactLabelLineHeight,
            fontWeight = FontWeight.SemiBold,
            modifier = modifier,
        )
        is Slot.Icon -> Icon(
            slot.icon.vector(),
            contentDescription = null,
            tint = accent.color(),
            modifier = modifier.size(place.glyph).let { m -> slot.effect?.let { m.iconEffect(it) } ?: m },
        )
        is Slot.Image -> {
            val info = (spec?.payload as? ActivityPayload.Notification)?.info
            val fallback = when (val ref = slot.ref) {
                is ImageRef.Avatar -> ref.fallback
                is ImageRef.AppIcon -> ref.fallback
            }
            NotificationAvatar(
                notification = info,
                size = place.art,
                modifier = modifier,
                showAppBadge = false,
                fallback = { Icon(fallback.vector(), contentDescription = null, tint = accent.color(), modifier = Modifier.size(place.glyph)) },
            )
        }
        is Slot.Ring -> {
            val info = (spec?.payload as? ActivityPayload.Notification)?.info
            if (info != null) TimerRingIcon(notification = info, size = place.glyph, color = accent.color())
            else TimerClockIcon(baseMs = slot.baseWallMs, countDown = true, size = place.glyph, color = accent.color(), modifier = modifier)
        }
        is Slot.ClockFace -> TimerClockIcon(baseMs = slot.baseWallMs, countDown = slot.countDown, size = place.glyph, color = accent.color(), modifier = modifier)
        Slot.Waveform -> LiveWaveform(color = accent.color(), active = true, bars = 7, modifier = modifier.width(26.dp).height(16.dp))
    }
}

/** The pill's name: the first name, squeezed a little if that's enough, else faded (never "…"). */
@Composable
private fun NameText(name: String, maxSide: Dp, trailingPad: Dp, color: Color) {
    val compactType = LocalIslandType.current
    val nameRoom = minOf(maxSide - trailingPad, CompactSlots.NAME_MAX)
    val nameStyle = CompactText.label(compactType)
    val fit = rememberCompactFit(name, nameRoom, nameStyle)
    if (fit.text != null) {
        Text(
            text = fit.text,
            color = color,
            style = CompactFit.squeezed(nameStyle, fit),
            maxLines = 1,
            softWrap = false,
        )
    } else if (nameRoom > 0.dp) {
        FadingName(name, nameRoom, nameStyle, color)
    }
}

/** The download pill's trailing side: a spinner, or "42%" rolling in a "100%" slot (D3.1, D3.3). */
@Composable
private fun ProgressValue(slot: Slot.Progress) {
    val compactType = LocalIslandType.current
    Crossfade(
        targetState = slot.fraction == null,
        animationSpec = LocalIslandMotion.current.tween(MotionTween.PROGRESS_MODE_FADE),
        label = "compactProgressMode",
    ) { isIndet ->
        if (isIndet) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = IslandTokens.ControlLight,
                trackColor = IslandTokens.ControlTrack,
            )
        } else {
            RollingNumberText(
                text = "${((slot.fraction ?: 0f) * 100).roundToInt()}%",
                color = IslandTokens.ControlLight,
                fontSize = IslandType.CompactSmall,
                lineHeight = compactType.compactLabelLineHeight,
                fontWeight = FontWeight.SemiBold,
                slotTemplate = "100%",
            )
        }
    }
}

/**
 * The split bubble's download: a ring that springs to each value (D3.3) with a readable numeral
 * (B9.2), or a spinner; the two cross-fade when the mode changes.
 */
@Composable
private fun ProgressRing(slot: Slot.Progress) {
    val pct = slot.fraction ?: 0f
    val ringProgress = rememberProgressAnimatable(pct)
    Crossfade(
        targetState = slot.fraction == null,
        animationSpec = LocalIslandMotion.current.tween(MotionTween.PROGRESS_MODE_FADE),
        modifier = Modifier.fillMaxSize(),
        label = "bubbleProgressMode",
    ) { isIndet ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (isIndet) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = IslandTokens.ControlLight,
                    trackColor = IslandTokens.ControlTrack,
                )
            } else {
                BoxWithConstraints(contentAlignment = Alignment.Center) {
                    val ring = bubbleRingDiameter(minOf(maxWidth, maxHeight))
                    val label = "${(pct * 100).roundToInt()}"
                    val numeralStyle = LocalTextStyle.current.merge(LocalIslandType.current.bubbleNumeral.copy(color = Color.White))
                    val measurer = rememberTextMeasurer()
                    val density = LocalDensity.current
                    val labelWidth = with(density) { measurer.measure(label, numeralStyle).size.width.toDp() }
                    // Digits are about 0.72 em tall: the box that must sit inside the circle
                    val digitHeight = with(density) { IslandType.BubbleValue.toDp() } * 0.72f
                    CircularProgressIndicator(
                        progress = { ringProgress.value },
                        modifier = Modifier.size(ring),
                        strokeWidth = BUBBLE_RING_STROKE,
                        color = IslandTokens.ControlLight,
                        trackColor = IslandTokens.ControlTrack,
                    )
                    if (bubbleNumeralFits(labelWidth, digitHeight, ring)) {
                        RollingNumberText(
                            text = label,
                            color = Color.White,
                            fontSize = numeralStyle.fontSize,
                            fontWeight = numeralStyle.fontWeight ?: FontWeight.Bold,
                            lineHeight = numeralStyle.lineHeight,
                            slotTemplate = "100",
                            slotAlign = Alignment.CenterHorizontally,
                        )
                    }
                }
            }
        }
    }
}
