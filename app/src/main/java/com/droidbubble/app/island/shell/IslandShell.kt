package com.droidbubble.app.island.shell

import com.droidbubble.app.island.icon.LayeredIcon
import androidx.compose.ui.geometry.Size
import com.droidbubble.app.island.icon.DynamicIconVisibility
import com.droidbubble.app.island.icon.IconEffect
import com.droidbubble.app.island.icon.iconEffect
import com.droidbubble.app.island.icon.DrawOnIcon
import com.droidbubble.app.island.icon.DynamicIconSwitch
import com.droidbubble.app.island.icon.IconStrokes
import com.droidbubble.app.island.icon.SlashOverlay
import com.droidbubble.app.island.IslandIcons
import com.droidbubble.app.island.IslandShapeCache
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidbubble.app.island.*
import com.droidbubble.app.island.IslandStateManager.RingerMode
import com.droidbubble.app.island.motion.IslandMotion
import com.droidbubble.app.island.motion.LocalIslandMotion
import com.droidbubble.app.island.motion.MotionTween
import com.droidbubble.app.island.scene.IslandEnv
import com.droidbubble.app.island.scene.IslandInputs
import com.droidbubble.app.island.scene.IslandMode
import com.droidbubble.app.island.scene.MeasuredHeights
import com.droidbubble.app.island.scene.ContentKey
import com.droidbubble.app.island.scene.Slot
import com.droidbubble.app.island.scene.contentKeyFor
import com.droidbubble.app.island.scene.deriveIslandScene
import com.droidbubble.app.island.motion.MotionTier
import com.droidbubble.app.island.scene.deriveIslandTargets
import com.droidbubble.app.island.shell.Follow
import com.droidbubble.app.island.shell.rememberIslandShellState
import com.droidbubble.app.island.shell.rememberWindowReady
import com.droidbubble.app.model.IslandPriority
import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.island.layout.islandKeyline
import com.droidbubble.app.island.motion.AlertBump
import com.droidbubble.app.island.motion.CrossingLatch
import com.droidbubble.app.island.motion.NeckMoment
import com.droidbubble.app.island.layout.IslandOutline
import com.droidbubble.app.island.layout.OutlineSurface
import com.droidbubble.app.model.MediaInfo
import com.droidbubble.app.model.NotificationInfo
import com.droidbubble.app.model.ScreenRecordingState
import com.droidbubble.app.model.allows
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/*
* The island's shell: the card stack, the pill body, the bubble, the liquid neck, the notch
* bridge and the parentheses (M2.1, moved out of IslandView.kt unchanged). The presentations
* (CompactContent, ExpandedCardContent...) stay in IslandView.kt.
 */

/** What the island's shapes are heading to, for the settled signal (F5.3). */
private data class SettleTargets(val mode: IslandMode, val compactWidth: Dp, val bubbleX: Dp, val card2Height: Dp)

@OptIn(ExperimentalAnimationApi::class)
@Composable
internal fun IslandShell(
    settings: IslandSettings
) {
    com.droidbubble.app.util.IslandTraceCounters.rootComposed()
    RecompositionProbe.onRoot?.invoke()
    val isExpanded by IslandStateManager.isExpanded.collectAsState()
    val isPopIn by IslandStateManager.isPopInActive.collectAsState()
    val media by IslandStateManager.activeMedia.collectAsState()
    val rawNotification by IslandStateManager.activeNotification.collectAsState()
    // A5.2: what may show while locked (unchanged while IslandFlags.lockScreenRedaction is off)
    val deviceLocked by IslandStateManager.isDeviceLocked.collectAsState()
    val lockPolicy by com.droidbubble.app.island.activity.privacy.LockScreenPolicyHolder.policy.collectAsState()
    val notification = remember(rawNotification, deviceLocked, lockPolicy) { IslandStateManager.displayed(rawNotification) }
    val progressNotification by IslandStateManager.activeProgress.collectAsState()
    val recording by IslandStateManager.screenRecordingState.collectAsState()
    val charging by IslandStateManager.activeCharging.collectAsState()
    val isUnlocked by IslandStateManager.isUnlocked.collectAsState()
    val isBluetoothConnected by IslandStateManager.isBluetoothConnected.collectAsState()
    val activeRingerMode by IslandStateManager.activeRingerMode.collectAsState()
    val isFlashlightOn by IslandStateManager.isFlashlightOn.collectAsState()
    val flashlightLevel by IslandStateManager.flashlightLevel.collectAsState()
    val maxFlashlightLevel by IslandStateManager.maxFlashlightLevel.collectAsState()
    val isKeyboardFocused by IslandStateManager.isKeyboardFocused.collectAsState()
    val connectionAlert by IslandStateManager.connectionAlert.collectAsState()
    val foregroundPackage by IslandStateManager.foregroundPackage.collectAsState()
    val userHidden by IslandStateManager.userHidden.collectAsState()
    val userMinimized by IslandStateManager.userMinimized.collectAsState()
    val expandedPriority by IslandStateManager.expandedPriority.collectAsState()
    val isDeviceLocked by IslandStateManager.isDeviceLocked.collectAsState()

    // Tapping the flashlight expands only the flashlight card (latched in the state manager, F1.5)
    val flashlightSolo by IslandStateManager.flashlightSolo.collectAsState()
    // A2.4: taps on the "+N" counter
    val secondaryRotation by IslandStateManager.secondaryRotation.collectAsState()
    val overflowExpanded by IslandStateManager.overflowExpanded.collectAsState()

    val view = LocalView.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptics = LocalIslandHaptics.current
    var lastRingerMode by remember { mutableStateOf(RingerMode.RING) }
    LaunchedEffect(activeRingerMode) {
        if (activeRingerMode != null) {
            lastRingerMode = activeRingerMode!!
        }
    }
    val displayRingerMode = activeRingerMode ?: lastRingerMode

    val idleBounceY = remember { Animatable(0f) }
    val idleBounceScale = remember { Animatable(1f) }

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val allowInOrientation = settings.isEnabled && (settings.showInLandscape || !isLandscape)

    if (!allowInOrientation || !settings.isEnabled) {
        return
    }

    val currentMedia = media
    val currentNotif = notification
    val currentProgress = progressNotification
    val mediaArt = currentMedia?.albumArt ?: currentMedia?.appIcon
    val mediaAccentColor = remember(mediaArt) { extractMediaAccentColor(mediaArt) }
    val blurredMediaArt = remember(mediaArt, settings.blurredAlbumArtBackground) {
        if (settings.blurredAlbumArtBackground && mediaArt != null) {
            // Stronger one-time blur: replaces the per-frame RenderEffect blur that used to sit on top
            createBlurredBitmap(mediaArt, blurRadius = 20)
        } else {
            null
        }
    }
    // F1.2: one arbitration source. The local names below are aliases of the scene, so the rest of
    // this function reads the same values it always did.
    val sceneInputs = IslandInputs(
        isExpanded = isExpanded,
        expandedPriority = expandedPriority,
        isPopIn = isPopIn,
        media = currentMedia,
        notification = currentNotif,
        progress = currentProgress,
        recording = recording,
        charging = charging,
        isUnlocked = isUnlocked,
        isBluetoothConnected = isBluetoothConnected,
        connectionAlert = connectionAlert,
        ringerMode = activeRingerMode,
        isFlashlightOn = isFlashlightOn,
        foregroundPackage = foregroundPackage,
        userHidden = userHidden,
        userMinimized = userMinimized,
        isDeviceLocked = isDeviceLocked,
        flashlightSolo = flashlightSolo,
        secondaryRotation = secondaryRotation,
        overflowExpanded = overflowExpanded,
    )
    val fullscreen by com.droidbubble.app.island.activity.privacy.FullscreenState.isFullscreen.collectAsState()
    val sceneEnv = IslandEnv(
        isLandscape = isLandscape,
        screenWidthDp = configuration.screenWidthDp,
        fontScale = LocalDensity.current.fontScale,
        fullscreen = fullscreen,
    )
    val scene = remember(sceneInputs, settings, sceneEnv) { deriveIslandScene(sceneInputs, settings, sceneEnv) }
    // Locked with "hide on lock screen": the window is gone too (F1.4)
    if (scene.mode == IslandMode.OFF) return
    val primaryKey = contentKeyFor(scene, sceneInputs, Slot.PRIMARY)
    val isRecording = scene.visible.isRecording
    val isProgress = scene.visible.isProgress
    val isNotification = scene.visible.isNotification
    val isMedia = scene.visible.isMedia
    val isFlashlight = scene.visible.isFlashlight
    val isCharging = scene.visible.isCharging
    val isUnlock = scene.visible.isUnlock
    val isBluetooth = scene.visible.isBluetooth
    val isRingerMode = scene.visible.isRingerMode
    val isOccupied = scene.isOccupied
    val activeCount = scene.activeCount
    val isDual = scene.isDual
    val primaryPriority: IslandPriority = scene.primary
    val secondaryPriority: IslandPriority? = scene.secondary

    // C3.4: what TalkBack reads on the pill and the bubble. Rebuilt when what they show changes
    // (and, only while a screen reader is on, once a second for ticking values), never per frame.
    val speechClock = rememberSpeechClock()
    val islandSpeech = remember(context.resources, configuration) { IslandSpeech(context.resources) }
    val flashlightPercent = (flashlightLevel * 100 / maxFlashlightLevel.coerceAtLeast(1)).coerceIn(0, 100)
    val primaryAppName = rememberAppLabel(currentMedia?.packageName.takeIf { primaryPriority == IslandPriority.MEDIA })
        ?: (if (primaryPriority == IslandPriority.PROGRESS) currentProgress?.appName else currentNotif?.appName)
    val secondaryAppName = rememberAppLabel(currentMedia?.packageName.takeIf { secondaryPriority == IslandPriority.MEDIA })
        ?: (if (secondaryPriority == IslandPriority.PROGRESS) currentProgress?.appName else currentNotif?.appName)
    val pillSpeech = remember(
        primaryPriority, currentMedia, currentNotif, currentProgress, recording, flashlightPercent, userMinimized,
        isCharging, charging?.percentage, isUnlock, isBluetooth, connectionAlert, isRingerMode, displayRingerMode,
        primaryAppName, islandSpeech, speechClock,
    ) {
        val now = if (speechClock > 0L) speechClock else IslandClock.wallMs()
        val activity = if (isOccupied) activitySubject(primaryPriority, currentMedia, currentNotif, currentProgress, recording, flashlightPercent, now) else null
        val glance = glanceSubject(
            isCharging, charging?.percentage, isUnlock, isBluetooth, connectionAlert, isRingerMode, displayRingerMode,
        ) { if (it == IslandStateManager.ConnectionAlert.WIFI) "Wi-Fi" else "Bluetooth" }
        nodeSpeech(
            islandSpeech, activity, glance, userMinimized, primaryAppName,
            longClickTarget(primaryPriority, activity, currentNotif),
        )
    }
    val bubbleSpeech = remember(
        secondaryPriority, currentMedia, currentNotif, currentProgress, recording, flashlightPercent,
        secondaryAppName, islandSpeech, speechClock,
    ) {
        val now = if (speechClock > 0L) speechClock else IslandClock.wallMs()
        val activity = activitySubject(secondaryPriority, currentMedia, currentNotif, currentProgress, recording, flashlightPercent, now)
        nodeSpeech(islandSpeech, activity, null, false, secondaryAppName, longClickTarget(secondaryPriority, activity, currentNotif))
    }
    // C3.7: the pill announces a real event once (polite), never its ticking value
    val pillAnnouncement = remember(pillSpeech?.subject, islandSpeech) { pillSpeech?.subject?.let { islandSpeech.announcement(it) } }
    // C3.5: the swipe-only actions, in TalkBack's Actions menu. The card acts on what card 1 shows.
    val cardPriority = if (isExpanded) primaryPriority else null
    val cardSpeech = remember(cardPriority, currentMedia, currentNotif, currentProgress, recording, flashlightPercent, islandSpeech) {
        val activity = activitySubject(cardPriority, currentMedia, currentNotif, currentProgress, recording, flashlightPercent, IslandClock.wallMs())
        nodeSpeech(islandSpeech, activity, null, false, null, null)
    }
    val cardActions = remember(cardSpeech, cardPriority, currentNotif) {
        islandCustomActions(islandSpeech, SpeechNode.CARD, cardSpeech, cardPriority, currentNotif)
    }
    val pillActions = remember(pillSpeech, primaryPriority, currentNotif) {
        islandCustomActions(islandSpeech, SpeechNode.PILL, pillSpeech, primaryPriority, currentNotif)
    }
    val bubbleActions = remember(bubbleSpeech, secondaryPriority, currentNotif) {
        islandCustomActions(islandSpeech, SpeechNode.BUBBLE, bubbleSpeech, secondaryPriority, currentNotif)
    }

    // V6.2: one rule for every outline (pill or notch, bubble, both cards): IslandOutline.
    // AUTO and high contrast are resolved by the overlay service; null means no line.
    fun outlineFor(surface: OutlineSurface, priority: IslandPriority?) = IslandOutline.resolve(
        surface, priority, isCharging, mediaAccentColor, settings.keylineMode,
        IslandTokens.highContrast, settings.outlineThicknessDp.dp,
    )
    val pillOutline = outlineFor(if (settings.isNotch) OutlineSurface.NOTCH else OutlineSurface.PILL, primaryPriority)
    val card1Outline = outlineFor(OutlineSurface.CARD1, primaryPriority)
    val bubbleOutline = outlineFor(OutlineSurface.BUBBLE, secondaryPriority)
    val card2Outline = outlineFor(OutlineSurface.CARD2, secondaryPriority)

    // F3.2: every animation spec comes from IslandMotion (the user's curves and speed included)
    val motion = LocalIslandMotion.current
    val speed = motion.speed

    // D2.1: when the pill switches to a different activity it takes a breath: a kick on its
    // width spring (AlertBump, peak +6 % on the user's split curve), applied where the width
    // animates below. The shape
    // widens in layout, so the text isn't stretched, and a second kick adds to the first.
    // Reduce motion: no bump, the content cross-fade only.
    var bumpRequest by remember { mutableStateOf(BumpRequest(0, 0f)) }
    var lastCompactPriority by remember { mutableStateOf(primaryPriority) }
    // Battery Saver turns morph blurs off (steppedBlurEffect); start listening for it
    LaunchedEffect(Unit) { AudioPowerPolicy.ensure(context) }
    LaunchedEffect(primaryPriority) {
        if (primaryPriority == lastCompactPriority) return@LaunchedEffect
        lastCompactPriority = primaryPriority
        if (isExpanded || motion.tier == MotionTier.REDUCED) return@LaunchedEffect
        bumpRequest = BumpRequest(bumpRequest.id + 1, AlertBump.FRACTION)
    }

    // Press feedback: the pill and bubble sink slightly under the finger and spring back
    val pillInteraction = remember { MutableInteractionSource() }
    val pillPressed by pillInteraction.collectIsPressedAsState()
    val pillPressScale by animateFloatAsState(
        targetValue = if (pillPressed) 0.95f else 1f,
        animationSpec = motion.spring(motion.press),
        label = "pillPress"
    )
    val bubbleInteraction = remember { MutableInteractionSource() }
    val bubblePressed by bubbleInteraction.collectIsPressedAsState()
    val bubblePressScale by animateFloatAsState(
        targetValue = if (bubblePressed) 0.9f else 1f,
        animationSpec = motion.spring(motion.press),
        label = "bubblePress"
    )

    // Shell specs. A glance (charging, unlock, connection, ringer) moves on the user's Appear
    // curve, the card opening on Expand, and everything closing on the critically damped
    // collapse, so an interrupted expand keeps its velocity and lands without overshoot.
    val glanceShowing = isCharging || isUnlock || isBluetooth || isRingerMode
    val shellToken = when {
        glanceShowing -> motion.appear
        isExpanded -> motion.expand
        else -> motion.collapse
    }
    val shellClosing = !glanceShowing && !isExpanded
    val sizeAnimSpecDp = motion.spring<Dp>(shellToken, if (shellClosing) Dp.VisibilityThreshold else null)
    val sizeAnimSpecFloat = motion.spring<Float>(shellToken, if (shellClosing) 0.002f else null)

    // One spring drives the card's width, height, corner radius and drop position together,
    // so the pill-to-card morph moves as a single shape instead of four separate animations.
    val cardMorphAnimSpec: AnimationSpec<IslandGeometry> = motion.spring(shellToken, IslandGeometry.VisibilityThreshold)

    // The island's horizontal position (dp as Float, with Dp's 0.1 visibility threshold)
    val positionAnimSpec = if (isExpanded) {
        motion.spring<Float>(motion.expand)
    } else {
        motion.spring<Float>(motion.collapse, Dp.VisibilityThreshold.value)
    }

    // The pill: shrinks away without overshoot while the card opens, and comes back (or appears,
    // hides, minimises) on the user's Split curve, with its small bounce
    val compactPillWidthAnimSpec = if (isExpanded) {
        motion.spring<Float>(motion.pillShrinkOnExpand)
    } else {
        motion.spring<Float>(motion.split)
    }

    val expandProgress by animateFloatAsState(
        targetValue = if (isExpanded && !isCharging && !isUnlock && !isBluetooth && !isRingerMode) 1f else 0f,
        animationSpec = sizeAnimSpecFloat,
        label = "expandProgress"
    )

    val chargingContentAlpha by animateFloatAsState(
        targetValue = if (isCharging) 1f else 0f,
        animationSpec = motion.effects(),
        label = "chargingContentAlpha"
    )

    val unlockContentAlpha by animateFloatAsState(
        targetValue = if (isUnlock) 1f else 0f,
        animationSpec = motion.effects(),
        label = "unlockContentAlpha"
    )


    val bluetoothContentAlpha by animateFloatAsState(
        targetValue = if (isBluetooth) 1f else 0f,
        animationSpec = motion.effects(),
        label = "bluetoothContentAlpha"
    )


    // Ringer Mode (Silent, Vibrate, Ring) animations:
    val ringerContentAlpha by animateFloatAsState(
        targetValue = if (isRingerMode) 1f else 0f,
        animationSpec = motion.effects(),
        label = "ringerContentAlpha"
    )

    var ringerSecondaryVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isRingerMode) {
        if (isRingerMode) {
            ringerSecondaryVisible = false
            kotlinx.coroutines.delay((110L / speed).toLong())
            ringerSecondaryVisible = true
        } else {
            ringerSecondaryVisible = false
        }
    }

    // I2.2: read in the label's layer only, so its pop doesn't recompose the shell every frame
    val ringerSecondaryAlpha = animateFloatAsState(
        targetValue = if (ringerSecondaryVisible && isRingerMode) 1f else 0f,
        animationSpec = motion.tween(MotionTween.CHECKMARK_FADE),
        label = "ringerSecondaryAlpha"
    )

    val ringerSecondaryScale = animateFloatAsState(
        targetValue = if (ringerSecondaryVisible && isRingerMode) 1f else 0.4f,
        animationSpec = motion.spring(motion.checkmarkPop),
        label = "ringerSecondaryScale"
    )

    // I3.2: arriving in Ring swings the bell, arriving in Vibrate shakes it sideways. Spring
    // wiggles from the icon engine replace the old keyframe shakes; each counter is one arrival
    var ringArrival by remember { mutableIntStateOf(0) }
    var vibrateArrival by remember { mutableIntStateOf(0) }
    LaunchedEffect(isRingerMode, activeRingerMode) {
        if (!isRingerMode) return@LaunchedEffect
        when (activeRingerMode) {
            RingerMode.RING -> {
                haptics.perform(IslandHapticEvent.SYSTEM_ALERT_RINGER)
                ringArrival++
            }
            RingerMode.VIBRATE -> vibrateArrival++
            else -> {}
        }
    }

    // I3.2: a light tick with the same-app bounce; D2.3: and the pill pulses, half an alert bump
    val sameAppNudge = IslandStateManager.iconSignals.collectAsState().value.sameAppNudge
    val firstNudge = remember { sameAppNudge }
    LaunchedEffect(sameAppNudge) {
        if (sameAppNudge == firstNudge) return@LaunchedEffect
        haptics.perform(IslandHapticEvent.NUDGE)
        if (!isExpanded && motion.tier != MotionTier.REDUCED) {
            bumpRequest = BumpRequest(bumpRequest.id + 1, AlertBump.PULSE_FRACTION)
        }
    }

    val chargingPct = charging?.percentage ?: 0
    val targetChargingFraction = if (isCharging) (chargingPct.toFloat() / 100f).coerceIn(0f, 1f) else 0f
    // I3.3: read in the fill's draw phase only, so its 750 ms rise doesn't recompose the shell
    val animatedChargingProgress = animateFloatAsState(
        targetValue = targetChargingFraction,
        animationSpec = motion.tween(if (isCharging) MotionTween.CHARGING_FILL else MotionTween.CHARGING_DRAIN),
        label = "chargingProgress"
    )

    val expandedCardWidth = com.droidbubble.app.island.scene.expandedCardWidth(settings, sceneEnv)

    // Notification card height is measured from its real content (title, wrapped body, actions)
    val notifTextMeasurer = rememberTextMeasurer()
    val notifBaseTextStyle = LocalTextStyle.current
    val notifDensity = LocalDensity.current
    val notifBaseHeight = remember(currentNotif, isKeyboardFocused, settings.expandedScale, expandedCardWidth, notifBaseTextStyle, notifDensity) {
        measureNotificationCardHeight(
            notification = currentNotif,
            title = notificationDisplayTitle(currentNotif, null),
            scale = settings.expandedScale,
            cardWidth = expandedCardWidth,
            isReplying = isKeyboardFocused,
            textMeasurer = notifTextMeasurer,
            baseStyle = notifBaseTextStyle,
            density = notifDensity
        )
    }

    // Single height table shared by Card 1 and Card 2 (see cardHeightFor).
    // Content is laid out once at this final size and revealed by the growing card,
    // so it doesn't re-measure / reflow on every frame of the morph.
    val progressBaseHeight = remember(currentProgress, settings.expandedScale, notifBaseTextStyle, notifDensity) {
        measureProgressCardHeight(currentProgress, settings.expandedScale, notifTextMeasurer, notifBaseTextStyle, notifDensity)
    }
    // F5.4: the envelope window trial sizes itself around these heights (only while it is on)
    if (settings.envelopeWindowTrial) {
        LaunchedEffect(notifBaseHeight, progressBaseHeight) {
            IslandStateManager.publishMeasuredCardHeights(MeasuredHeights(notifBaseHeight, progressBaseHeight))
        }
    }
    // Card 2 starts a beat after card 1: once card 1 is 10% open (M3.2, set below the shell)
    var card2Expanded by remember { mutableStateOf(false) }

    val showSecondaryCard = scene.showSecondaryCard
    val targetCard2Alpha = if (card2Expanded && showSecondaryCard) 1f else 0f
    val targetCard2OffsetY = if (card2Expanded && showSecondaryCard) 0.dp else -IslandTokens.Shell.Card2Rise

    val bubbleSize = settings.heightDp.dp
    // V3.1: the pill hugs its content; measured here (once per activity, not per tick)
    val cameraZone = com.droidbubble.app.island.layout.LocalCameraZone.current
    // The pill is the Width setting; a pill with text grows just enough for it (measured once
    // per activity, not per tick). Icon-only pills (media) keep exactly the setting.
    val compactNotification = if (primaryPriority == IslandPriority.PROGRESS) currentProgress else currentNotif
    // C3.10: the pill and bubble cap the phone's font size at 1.3x; the cards use the island's own (up to 2.0x)
    val rootDensity = LocalDensity.current
    val compactDensity = remember(rootDensity) { IslandFontScale.compactDensity(rootDensity) }
    val compactSlots = remember(primaryPriority, currentMedia, compactNotification, recording.durationSeconds / 60, settings.heightDp) {
        com.droidbubble.app.island.layout.CompactSlots.sides(primaryPriority, currentMedia, compactNotification, recording, settings.heightDp.dp)
    }
    val measuredCompactSide = com.droidbubble.app.island.layout.rememberCompactSide(
        primaryPriority, currentMedia, compactNotification, recording, settings.heightDp.dp,
        com.droidbubble.app.island.layout.CompactSlots.TEXT_SIDE_MAX,
        density = compactDensity,
    )
    val compactSide: Dp? = measuredCompactSide.takeIf { com.droidbubble.app.island.layout.CompactSlots.hasText(compactSlots) }
    // V3.5: the glance pills fit their widest content
    val alertSides = com.droidbubble.app.island.layout.rememberAlertSides(compactDensity)
    // V4.1: the media card is as tall as its rows
    val mediaBaseHeight = remember(settings.expandedScale, notifBaseTextStyle, notifDensity) {
        com.droidbubble.app.island.measureMediaCardHeight(settings.expandedScale, notifTextMeasurer, notifBaseTextStyle, notifDensity)
    }
    val compactMeasured = MeasuredHeights(notifBaseHeight, progressBaseHeight, compactSide, cameraZone, alertSides, mediaBaseHeight)
    val compactMainHalf = com.droidbubble.app.island.scene.mainPillWidth(settings, compactMeasured) / 2f
    // V3.2: the most a side can hold: half the pill (as grown for its text) beside the camera
    val compactMaxSide = (compactMainHalf - cameraZone / 2f - com.droidbubble.app.island.layout.CompactSlots.inset(settings.heightDp.dp)).coerceAtLeast(0.dp)

    val shouldEmergeSecondary = scene.emergesBubble
    // The bubble emerges once the main pill has established itself (M3.2, set below the pill)
    var secondaryBubbleEmerged by remember { mutableStateOf(false) }

    // Out on the user's Split curve (a slight overshoot); back into the punch hole smoothly
    val bubbleOffsetAnimSpec = if (secondaryBubbleEmerged && shouldEmergeSecondary) {
        motion.spring<Dp>(motion.split)
    } else {
        motion.spring<Dp>(motion.bubbleRetract)
    }

    // F1.3: every target size comes from one pure function, shared with the window (F1.4)
    // The overlay window's size (state: it updates when the window is resized), known even while
    // nothing is drawn
    val rootSize = LocalWindowInfo.current.containerSize
    val targets = deriveIslandTargets(
        scene = scene,
        settings = settings,
        env = sceneEnv,
        measured = compactMeasured,
        card2Expanded = card2Expanded,
        bubbleEmerged = secondaryBubbleEmerged,
    )
    // F5.2: grow the window first. A bigger shape (the card opening, the pill appearing from
    // nothing) waits until the overlay window has really grown to hold it, at most 100 ms, so its
    // first frames are never clipped.
    val windowDensity = LocalDensity.current
    fun fitsWindow(widthDp: Dp, bottomDp: Dp): Boolean = with(windowDensity) {
        rootSize.width >= widthDp.roundToPx() && rootSize.height >= bottomDp.roundToPx()
    }
    val cardWanted = targets.card1.width > 0.dp
    val cardReady = rememberWindowReady(
        want = cardWanted,
        fits = fitsWindow(targets.card1.width, targets.card1.top + targets.card1.height),
    )
    val pillReady = rememberWindowReady(
        want = targets.compactWidth > 0.dp,
        fits = fitsWindow(targets.compactWidth, settings.topOffsetDp.dp + settings.heightDp.dp),
    )
    // Until then the shape holds where it is: the card docked at the pill, the pill at zero width
    val heldTargets = if (cardReady) targets else deriveIslandTargets(
        scene = scene.copy(isExpanded = false),
        settings = settings,
        env = sceneEnv,
        measured = compactMeasured,
        card2Expanded = card2Expanded,
        bubbleEmerged = secondaryBubbleEmerged,
    )
    val shellTargetCard1 = if (cardReady) targets.card1 else heldTargets.card1
    val shellTargetX = if (cardReady) targets.horizontalOffset else heldTargets.horizontalOffset
    val targetCompactWidth = if (pillReady) targets.compactWidth else 0.dp
    val targetCard1Width = shellTargetCard1.width
    val targetCard1Height = shellTargetCard1.height
    val card1ContentHeight = targets.card1ContentHeight
    val targetCard2Height = targets.card2Height
    val targetBubbleOffsetX = targets.bubbleRestX
    val targetHorizontalOffset = targets.horizontalOffset
    val targetCardSpacing = targets.cardSpacing

    // M2.4: the pill's width on an Animatable (dp as Float), so its velocity drives the blur
    val pillWidth = remember { Animatable(targetCompactWidth.value) }
    // D2.1: the kick of the last bump, so the leaving content's blur can follow it
    var bumpVelocity by remember { mutableFloatStateOf(0f) }
    var appliedBump by remember { mutableIntStateOf(0) }
    LaunchedEffect(targetCompactWidth, bumpRequest) {
        val target = targetCompactWidth.value
        val bump = bumpRequest.id != appliedBump
        appliedBump = bumpRequest.id
        // Not on an appear (the pill growing out of the camera is its own motion), and the kick
        // rides the pill's own width spring, so a width change moves exactly as before
        if (bump && target > 0f && pillWidth.value >= target * BUMP_MIN_SHOWN) {
            val spec = compactPillWidthAnimSpec
            val kick = AlertBump.velocity(target, spec.dampingRatio, spec.stiffness, bumpRequest.fraction)
            bumpVelocity = kick
            pillWidth.animateTo(target, spec, initialVelocity = pillWidth.velocity + kick)
        } else {
            // A width change mid-bump carries the bump's velocity on (animateTo keeps it)
            pillWidth.animateTo(target, compactPillWidthAnimSpec)
        }
    }
    val compactWidthState = remember { derivedStateOf { pillWidth.value.dp } }
    // M3.2: the bubble emerges when the pill is 95% of the way to its width, not after a fixed
    // 60 ms, so it waits for the pill at any speed and through interruptions
    val latestCompactTarget by rememberUpdatedState(targetCompactWidth.value)
    LaunchedEffect(shouldEmergeSecondary) {
        if (shouldEmergeSecondary) {
            snapshotFlow { latestCompactTarget > 0f && pillWidth.value >= latestCompactTarget * BUBBLE_EMERGE_AT }.first { it }
            secondaryBubbleEmerged = true
        } else {
            secondaryBubbleEmerged = false
        }
    }
    val animatedCompactWidthRaw by compactWidthState
    // The bouncy split spring overshoots below 0 when the pill shrinks away (swipe to hide, dual
    // pill retracting); a negative width throws in layout and crashed the island
    val animatedCompactWidth = animatedCompactWidthRaw.coerceAtLeast(0.dp)
    // M1.1: the body's shape and position live in one state holder (Animatables), so later
    // tasks can retarget with a velocity, snap, and read the velocity
    val shell = rememberIslandShellState(shellTargetCard1, shellTargetX)
    shell.Follow(shellTargetCard1, shellTargetX, cardMorphAnimSpec, positionAnimSpec)
    val animatedCardMorph = shell.geometry
    val animatedCard1Width = animatedCardMorph.width.coerceAtLeast(0.dp)
    val animatedCard1Height = animatedCardMorph.height.coerceAtLeast(0.dp)
    val animatedCornerRadius = animatedCardMorph.corner.coerceAtLeast(0.dp)
    val animatedCard2Height by animateDpAsState(targetValue = targetCard2Height, animationSpec = sizeAnimSpecDp, label = "card2Height")
    val animatedCard2Alpha by animateFloatAsState(targetValue = targetCard2Alpha, animationSpec = sizeAnimSpecFloat, label = "card2Alpha")
    val animatedCard2OffsetY by animateDpAsState(targetValue = targetCard2OffsetY, animationSpec = sizeAnimSpecDp, label = "card2OffsetY")
    val animatedBubbleOffsetX by animateDpAsState(targetValue = targetBubbleOffsetX, animationSpec = bubbleOffsetAnimSpec, label = "bubbleOffsetX")
    val animatedHorizontalOffset = shell.xDp

    // D2.4: a tick when the liquid neck snaps and when the bubble merges back, once each (a
    // spring wobbling around either line can't repeat it). The gap is read in a snapshotFlow,
    // so this never recomposes; nothing while a card is open or with Reduce motion.
    val neckLatch = remember { CrossingLatch(IslandTokens.Shell.NeckSnapGap.value) }
    LaunchedEffect(isExpanded, motion.tier, bubbleSize) {
        neckLatch.reset()
        if (isExpanded || motion.tier == MotionTier.REDUCED) return@LaunchedEffect
        snapshotFlow {
            // Same gap as the neck: from the pill's round end to the bubble's edge
            (animatedBubbleOffsetX - bubbleSize / 2f - compactWidthState.value.coerceAtLeast(0.dp) / 2f).value
        }.collect { gap ->
            when (neckLatch.update(gap, android.os.SystemClock.uptimeMillis())) {
                NeckMoment.SNAP -> haptics.perform(IslandHapticEvent.NECK_SNAP)
                NeckMoment.MERGE -> haptics.perform(IslandHapticEvent.MERGE)
                null -> {}
            }
        }
    }

    // M3.1: content follows the shape. p runs 0 → 1 from card 1's closed rect to its open rect,
    // read from the body's own geometry (draw phase), and every content fade is a pure function of
    // it: the same curve whichever way the card is moving, so an interrupted morph never jumps.
    val card1Closed = targets.card1Closed
    val card1Open = targets.card1Open
    fun contentP(): Float = contentProgress(shell.geometry, card1Closed, card1Open)
    val card1ContentShown by remember(card1Closed, card1Open) {
        derivedStateOf { IslandChoreography.incomingAlpha(contentProgress(shell.geometry, card1Closed, card1Open)) > 0.01f }
    }
    val compactContentShown by remember(card1Closed, card1Open) {
        derivedStateOf { IslandChoreography.compactAlpha(contentProgress(shell.geometry, card1Closed, card1Open)) > 0.01f }
    }
    // M3.2: card 2 follows card 1 once it is 10% open, instead of 45 ms later, so the stagger
    // holds at any speed and a collapse during the lead never starts card 2
    val latestContentP by rememberUpdatedState(::contentP)
    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            snapshotFlow { latestContentP() >= CARD2_STARTS_AT }.first { it }
            card2Expanded = true
        } else {
            card2Expanded = false
        }
    }

    // M2.2: coarse flags over the animated sizes. They change a handful of times per morph, not
    // every frame, so they don't recompose the shell on their own.
    val card1Shown by remember { derivedStateOf { shell.geometry.width > 1.dp } }
    val card1Filled by remember { derivedStateOf { shell.geometry.width > 2.dp } }
    val card1Outlined by remember { derivedStateOf { shell.geometry.width > 8.dp } }
    val pillShown by remember { derivedStateOf { compactWidthState.value.coerceAtLeast(0.dp) > 0.5.dp } }
    val pillFilled by remember { derivedStateOf { compactWidthState.value.coerceAtLeast(0.dp) > 2.dp } }
    val pillOutlined by remember { derivedStateOf { compactWidthState.value.coerceAtLeast(0.dp) > 8.dp } }
    val animatedCardSpacing by animateDpAsState(targetValue = targetCardSpacing, animationSpec = sizeAnimSpecDp, label = "cardSpacing")

    // F5.3: tell the window when every shape animation (card, pill, bubble, card 2) has come to
    // rest, and in which shape, so it shrinks only then and never clips a shape still drawn
    val settleTargets by rememberUpdatedState(SettleTargets(scene.mode, targetCompactWidth, targetBubbleOffsetX, targetCard2Height))
    LaunchedEffect(Unit) {
        snapshotFlow {
            val t = settleTargets
            val atRest = shell.isSettled &&
                abs((animatedCompactWidthRaw - t.compactWidth).value) < 0.5f &&
                abs((animatedBubbleOffsetX - t.bubbleX).value) < 0.5f &&
                abs((animatedCard2Height - t.card2Height).value) < 0.5f
            if (atRest) SettledShape(t.mode) else null
        }.collect { IslandStateManager.publishSettledShape(it) }
    }

    // M2.4: how fast the card and the pill are changing size comes from their springs' velocity,
    // read only inside graphicsLayer blocks. Leaving content blurs with it and the card stretches
    // with it, so both peak mid-morph and vanish as it settles.
    fun pillMorphSpeed() = morphSpeedOf(pillWidth.velocity)

    // On-screen rects of card 1 / card 2, for the liquid glass blur windows
    val glassCardBounds = remember { arrayOfNulls<androidx.compose.ui.geometry.Rect>(2) }

    LaunchedEffect(isExpanded) {
        if (!isExpanded) {
            snapshotFlow { shell.geometry.width <= 0.5.dp && animatedCard2Height <= 0.5.dp }.first { it }
            glassCardBounds[0] = null
            glassCardBounds[1] = null
            IslandStateManager.setGlassPanes(emptyList())
            IslandStateManager.notifyCollapseSettled()
        }
    }

    // Liquid glass: cards fade from black to clear and the overlay service blurs what's behind them
    val glassBlurAvailable by IslandStateManager.glassBlurAvailable.collectAsState()
    val cardBackgroundBrush: Brush = if (settings.liquidGlassCards) {
        // V5.3: never clearer than 0.55 behind text, so white text keeps 4.5:1 over a bright wallpaper
        val bottomAlpha = if (glassBlurAvailable) 0.55f else 0.72f
        Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 0.92f), Color.Black.copy(alpha = (bottomAlpha + 0.92f) / 2f), Color.Black.copy(alpha = bottomAlpha))
        )
    } else {
        SolidColor(Color.Black)
    }

    val cardContainerAlpha = if (isExpanded) 1f else ((expandProgress - 0.05f) / 0.95f).coerceIn(0f, 1f)

    var card1OffsetX by remember { mutableFloatStateOf(0f) }
    // Resisting cards (screen recording, a download in card 2) move this fraction of the finger;
    // the "Swipe Resistance" accessibility setting turns it off
    val swipeFraction = if (settings.swipeResistance) RESISTED_SWIPE_FRACTION else 1f
    var card2OffsetX by remember { mutableFloatStateOf(0f) }

    val animatedCard1OffsetX by animateFloatAsState(
        targetValue = card1OffsetX,
        animationSpec = motion.spring(motion.cardDrag),
        label = "card1OffsetX"
    )
    val animatedCard2OffsetX by animateFloatAsState(
        targetValue = card2OffsetX,
        animationSpec = motion.spring(motion.cardDrag),
        label = "card2OffsetX"
    )

    LaunchedEffect(isExpanded) {
        if (!isExpanded) {
            card1OffsetX = 0f
            card2OffsetX = 0f
        }
    }

    // Liquid glass blur (M2.5): the cards' on-screen rects go to the overlay service from their
    // layout callbacks, and again whenever the fade-in strengths or the corner change, so the
    // blur windows move, grow and fade in with the cards. Nothing here runs on recomposition.
    val glassDensity = LocalDensity.current
    val latestGlassEnabled by rememberUpdatedState(settings.liquidGlassCards)
    val latestGlassShowsCard2 by rememberUpdatedState(showSecondaryCard)
    // Read live (delegated animation states), not captured: these lambdas see every frame
    val glassStrengths: () -> FloatArray = remember {
        {
            val progress = expandProgress.coerceIn(0f, 1f)
            floatArrayOf(progress, ((if (latestGlassShowsCard2) animatedCard2Alpha else 0f) * progress).coerceIn(0f, 1f))
        }
    }
    val glassCornerPx: () -> Float = remember { { with(glassDensity) { shell.geometry.corner.coerceAtLeast(0.dp).toPx() } } }
    val glassMotionInsetPx = with(glassDensity) { 3.dp.toPx() }
    val publishGlass: () -> Unit = remember {
        {
            IslandStateManager.setGlassPanes(
                if (!latestGlassEnabled) emptyList()
                else glassPanes(glassCardBounds, glassStrengths(), glassCornerPx(), glassMotionInsetPx)
            )
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow {
            val strengths = glassStrengths()
            listOf(latestGlassEnabled, quantizeGlassStrength(strengths[0]), quantizeGlassStrength(strengths[1]), glassCornerPx())
        }.collect { publishGlass() }
    }
    LaunchedEffect(isExpanded, showSecondaryCard) {
        if (!isExpanded && !showSecondaryCard) glassCardBounds[1] = null
    }

    // Parentheses overshoot animation: curve shoots out with dynamic spring physics and settles
    val parenthesisExtraShoot = remember { Animatable(0f) }
    var wasExpanded by remember { mutableStateOf(isExpanded) }
    var wasOccupied by remember { mutableStateOf(isOccupied) }

    LaunchedEffect(isExpanded, isOccupied, settings.bubbleEffectEnabled) {
        val justMinimised = wasExpanded && !isExpanded
        val justAppeared = !wasOccupied && isOccupied && !isExpanded
        wasExpanded = isExpanded
        wasOccupied = isOccupied

        if (settings.bubbleEffectEnabled && (justMinimised || justAppeared)) {
            parenthesisExtraShoot.snapTo(0f)
            // M3.2: shoot once the pill is 60% of the way out of the punch hole, at any speed
            snapshotFlow { latestCompactTarget > 0f && pillWidth.value >= latestCompactTarget * PARENTHESES_SHOOT_AT }.first { it }
            // Shoot outward from the main island with spring bounce and settle back to 0
            parenthesisExtraShoot.animateTo(
                targetValue = 0f,
                initialVelocity = 240f * speed,
                animationSpec = motion.spring(motion.parenthesisShoot)
            )
        } else {
            parenthesisExtraShoot.snapTo(0f)
        }
    }

    LaunchedEffect(charging?.timestamp) {
        if (charging != null) haptics.perform(IslandHapticEvent.SYSTEM_ALERT_CHARGING)
    }

    LaunchedEffect(isExpanded, isOccupied, primaryPriority) {
        if (isExpanded) {
            if (!isOccupied || primaryPriority == IslandPriority.IDLE) {
                IslandStateManager.collapse()
            }
        }
    }

    // Auto-collapse: an expanded island folds back after a while without any touch on it
    // (F3.6: 6 s, media 8 s; never while a finger is down, while typing a reply, or while a call or
    // alarm rings).
    // B8.5: touches reach this loop through a channel (pressed / released, sent only when that
    // changes), so composition never reads touch state and a slider drag doesn't recompose the root.
    val touchPresses = remember { Channel<Boolean>(Channel.CONFLATED) }
    val isCallRinging = currentNotif?.isIncomingCall == true
    val isAlarmRinging = currentNotif?.isAlert == true
    // Read on each wait, so a card change doesn't restart the loop and lose a held finger
    val openCard = rememberUpdatedState(expandedPriority ?: primaryPriority)
    LaunchedEffect(isExpanded, isKeyboardFocused, isCallRinging, isAlarmRinging) {
        if (!isExpanded || isKeyboardFocused || isCallRinging || isAlarmRinging) return@LaunchedEffect
        var pressed = false
        while (true) {
            if (pressed) {
                pressed = touchPresses.receive()
            } else if (IslandStateManager.a11yFocusInside.value) {
                // C3.8: TalkBack is reading the card. Wait until its focus leaves, then the timeout
                // (already scaled by "Time to take action", F3.5) starts again from the full length
                IslandStateManager.a11yFocusInside.first { !it }
            } else {
                // D2.2: a peeking banner recedes sooner; read on each wait, so a touch that
                // turned it into a normal card gives it the normal time
                val timeout = if (IslandStateManager.isPeeking.value) IslandStateManager.timings.peek
                    else IslandStateManager.timings.autoCollapseFor(openCard.value, isAlarm = false) ?: return@LaunchedEffect
                // A touch, or TalkBack focus arriving inside the island (C3.8)
                val next = withTimeoutOrNull(timeout) {
                    select<Boolean?> {
                        touchPresses.onReceive { it }
                        async { IslandStateManager.a11yFocusInside.first { it } }.onAwait { null }
                    }.also { coroutineContext.cancelChildren() }
                }
                if (next == null) {
                    if (IslandStateManager.a11yFocusInside.value) continue
                    IslandStateManager.collapse()
                    return@LaunchedEffect
                }
                pressed = next
                if (next) IslandStateManager.cancelPeek()
            }
        }
    }

    // Completely idle and collapsed: nothing is visible on screen. Skip rendering the view hierarchy to preserve CPU & battery.
    if (!isOccupied && !settings.alwaysShowPill && animatedCompactWidth <= 0.1.dp && !isExpanded && expandProgress <= 0.001f) {
        return
    }

    // Outer container: full touch bounds when expanded to capture outside tap, or exact bounds when minimised
    Box(
        modifier = Modifier
            .fillMaxSize()
            // Observe (never consume) every touch: a press holds off the auto-collapse and a
            // release restarts its 3s. Only changes of the pressed state are sent (B8.5).
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var wasPressed = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.any { it.pressed }
                        if (pressed != wasPressed) {
                            wasPressed = pressed
                            touchPresses.trySend(pressed)
                        }
                    }
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        // Tap outside backdrop when expanded (active during whole expand and collapse animation)
        if (expandProgress > 0.05f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // C3.6: "Close island", read after the card
                    .semantics {
                        contentDescription = islandSpeech.closeIsland()
                        traversalIndex = 1f
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = islandSpeech.closeLabel(),
                    ) {
                        haptics.perform(IslandHapticEvent.COLLAPSE)
                        IslandStateManager.collapse()
                    }
            )
        }



        // Expanded Cards Container: Positioned at animated top and horizontal offset
        if (expandProgress > 0.001f || isExpanded) {
            Box(
                modifier = Modifier
                    .offset {
                        // Read here, in the layout phase (M2.2)
                        IntOffset(
                            x = shell.xDp.roundToPx(),
                            y = shell.geometry.top.roundToPx()
                        )
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                // Cards Stack (Card 1 + Card 2)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(animatedCardSpacing),
                    modifier = if (isExpanded && primaryPriority != IslandPriority.FLASHLIGHT) {
                        // Swipe up to collapse only from the pill zone at the top of the island
                        // (where the pill morphed from), never from card content such as the
                        // media slider, buttons or the second card
                        Modifier.pointerInput(settings.heightDp) {
                            val pillZonePx = (settings.heightDp.dp + IslandTokens.Shell.PillZoneExtra).toPx()
                            var fromPillZone = false
                            var collapsed = false
                            detectVerticalDragGestures(
                                onDragStart = { start ->
                                    fromPillZone = start.y <= pillZonePx
                                    collapsed = false
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    if (fromPillZone && !collapsed && dragAmount < -IslandTokens.Gesture.LegacySwipeUpPx) {
                                        change.consume()
                                        collapsed = true
                                        haptics.perform(IslandHapticEvent.COLLAPSE)
                                        IslandStateManager.collapse()
                                    }
                                }
                            )
                        }
                    } else Modifier
                ) {
                    // Card 1: Primary Expanded Card
                    if (card1Shown && (expandProgress > 0.001f || isExpanded)) {
                        Box(
                            modifier = Modifier
                                .testTag(IslandTestTags.CARD)
                                .semantics {
                                    // C3.6: "Island: Timer" is announced when the card opens; its content is read as one group
                                    cardSpeech?.let { paneTitle = islandSpeech.paneTitle(it.subject) }
                                    isTraversalGroup = true
                                    if (cardActions.isNotEmpty()) customActions = cardActions
                                }
                                .offset { IntOffset(animatedCard1OffsetX.roundToInt(), 0) }
                                .layoutSize(width = { shell.geometry.width }, height = { shell.geometry.height })
                                .onGloballyPositioned { glassCardBounds[0] = it.boundsInWindow(); publishGlass() }
                                .graphicsLayer {
                                    alpha = cardContainerAlpha
                                    // Liquid stretch: while the card grows it widens a touch and
                                    // flattens, and springs back as the morph slows. It hangs from
                                    // the top edge so it stays docked under the camera. Off for
                                    // glass cards, whose blur window behind follows the unscaled
                                    // bounds and would no longer line up.
                                    val speed = shell.morphSpeed()
                                    if (speed > 0f && shell.isGrowing(shellTargetCard1) && !settings.liquidGlassCards && motion.allowsStretch) {
                                        transformOrigin = TransformOrigin(0.5f, 0f)
                                        scaleX = 1f + 0.035f * speed
                                        scaleY = 1f - 0.02f * speed
                                    }
                                }
                                // M2.3: the corner is read in the draw phase; same as clip(islandShape(corner))
                                .graphicsLayer {
                                    shape = IslandShapeCache.get(shell.geometry.corner.coerceAtLeast(0.dp))
                                    clip = true
                                }
                                .background(if (card1Filled) cardBackgroundBrush else SolidColor(Color.Transparent))
                                .then(
                                    if (card1Outline != null && card1Outlined) {
                                        Modifier.islandKeyline({ card1Outline.color }, card1Outline.width) {
                                            IslandShapeCache.get(shell.geometry.corner.coerceAtLeast(0.dp))
                                        }
                                    } else Modifier
                                )
                                .then(
                                    if (isExpanded) {
                                        Modifier.pointerInput(primaryPriority, settings.swipeResistance) {
                                            detectHorizontalDragGestures(
                                                onDragEnd = {
                                                    val threshold = IslandTokens.Gesture.LegacySwipeDismissPx
                                                    when (primaryPriority) {
                                                        IslandPriority.MEDIA -> {
                                                            if (abs(card1OffsetX) > threshold) {
                                                                haptics.perform(IslandHapticEvent.DISMISS)
                                                                IslandStateManager.dismissMedia()
                                                            }
                                                        }
                                                        IslandPriority.POP_NOTIFICATION -> {
                                                            if (abs(card1OffsetX) > threshold) {
                                                                if (currentNotif?.isIncomingCall == true || currentNotif?.isAlert == true) {
                                                                    // B6.2: a ringing call or alarm tucks back to the pill instead
                                                                    // of losing its Answer / Stop buttons. Decline and Stop end it.
                                                                    haptics.perform(IslandHapticEvent.COLLAPSE)
                                                                    IslandStateManager.collapse()
                                                                } else {
                                                                    haptics.perform(IslandHapticEvent.DISMISS)
                                                                    IslandStateManager.clearCurrentNotification()
                                                                }
                                                            }
                                                        }
                                                        IslandPriority.PROGRESS -> {
                                                            if (abs(card1OffsetX) > threshold) {
                                                                haptics.perform(IslandHapticEvent.DISMISS)
                                                                IslandStateManager.dismissProgress()
                                                            }
                                                        }
                                                        else -> Unit
                                                    }
                                                    card1OffsetX = 0f
                                                },
                                                onDragCancel = {
                                                    card1OffsetX = 0f
                                                },
                                                onHorizontalDrag = { _, dragAmount ->
                                                    when (primaryPriority) {
                                                        IslandPriority.SCREEN_RECORDING -> {
                                                            card1OffsetX += dragAmount * swipeFraction
                                                        }
                                                        else -> {
                                                            card1OffsetX += dragAmount
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            // Subtle ambient gradient background or blurred album art for media player or flashlight
                            if (isExpanded) {
                                if (primaryPriority == IslandPriority.MEDIA && settings.blurredAlbumArtBackground && mediaArt != null) {
                                    MediaArtBackdrop(
                                        art = blurredMediaArt ?: mediaArt,
                                        needsBlur = blurredMediaArt == null,
                                        alpha = expandProgress,
                                        glass = settings.liquidGlassCards,
                                        shape = islandShape(animatedCornerRadius)
                                    )
                                } else {
                                    val ambientBrush = when {
                                        primaryPriority == IslandPriority.MEDIA && mediaAccentColor != Color.Transparent -> {
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    mediaAccentColor.copy(alpha = 0.35f * expandProgress),
                                                    mediaAccentColor.copy(alpha = 0.12f * expandProgress),
                                                    Color.Transparent
                                                )
                                            )
                                        }
                                        primaryPriority == IslandPriority.FLASHLIGHT -> {
                                            val blurpleTint = IslandTokens.FlashlightTint
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    blurpleTint.copy(alpha = 0.06f * expandProgress),
                                                    blurpleTint.copy(alpha = 0.20f * expandProgress)
                                                )
                                            )
                                        }
                                        primaryPriority == IslandPriority.SCREEN_RECORDING -> {
                                            val redTint = IslandTokens.RecordingRed
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    redTint.copy(alpha = 0.16f * expandProgress),
                                                    redTint.copy(alpha = 0.05f * expandProgress),
                                                    Color.Transparent
                                                )
                                            )
                                        }
                                        else -> null
                                    }
                                    if (ambientBrush != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(ambientBrush)
                                        )
                                    }
                                }
                            }

                            // Expanded Card 1 Content (e.g. Media Player or Primary Notification)
                            // M3.1: arriving content waits until the card is 45% of the way to its
                            // shape, so it never shows stretched while the card is still growing,
                            // and leaves on the same curve
                            if (!isCharging && card1ContentShown) {
                                Box(
                                    modifier = Modifier
                                        .testTag(IslandTestTags.content("card1", primaryPriority))
                                        .wrapContentSize(Alignment.TopCenter, unbounded = true)
                                        .requiredSize(expandedCardWidth, card1ContentHeight)
                                        // Inner padding lives in each view (cardInset, V2.2)
                                        .graphicsLayer {
                                            val p = contentP()
                                            alpha = IslandChoreography.incomingAlpha(p)
                                            scaleX = IslandChoreography.incomingScale(p)
                                            scaleY = scaleX
                                            transformOrigin = TransformOrigin(0.5f, 0f)
                                            // Only leaving content blurs: sharp on the way in, blurred
                                            // with the card's speed (or its fade) on the way out
                                            val contracting = !isExpanded
                                            renderEffect = if (!contracting || !motion.allowsBlur) null else steppedBlurEffect(
                                                maxOf(IslandChoreography.leavingBlurFraction(p, contracting), shell.morphSpeed()),
                                                IslandChoreography.LEAVING_BLUR_MAX_DP.dp.toPx()
                                            )
                                        }
                                ) {
                                    // M3.3: a different activity taking the card crossfades (the old one
                                    // blurs out) while the card springs to its new height; updates under
                                    // the same key (a tick, the media position) change in place
                                    val card1Payload = Card1Payload(
                                        key = primaryKey,
                                        media = currentMedia,
                                        notification = if (primaryPriority == IslandPriority.PROGRESS) currentProgress else currentNotif,
                                        height = card1ContentHeight
                                    )
                                    AnimatedContent(
                                        targetState = card1Payload,
                                        contentKey = { it.key },
                                        transitionSpec = {
                                            if (motion.tier == MotionTier.REDUCED) {
                                                fadeIn(motion.effects()) togetherWith fadeOut(motion.effects()) using null
                                            } else {
                                                (fadeIn(motion.effects()) + scaleIn(
                                                    initialScale = 1f - CARD_SWAP_SCALE_DROP,
                                                    transformOrigin = TransformOrigin(0.5f, 0f),
                                                    animationSpec = motion.effects()
                                                )) togetherWith fadeOut(motion.effects()) using null
                                            }
                                        },
                                        contentAlignment = Alignment.TopCenter,
                                        // Leaving content keeps its own (maybe taller) height; pin it
                                        // to the top instead of letting the overflow centre it
                                        modifier = Modifier.fillMaxSize().wrapContentHeight(Alignment.Top, unbounded = true),
                                        label = "card1ContentSwap"
                                    ) { shown ->
                                        val leavingBlur by transition.animateFloat(
                                            transitionSpec = { motion.effects() },
                                            label = "card1LeavingBlur"
                                        ) { if (it == EnterExitState.PostExit) 1f else 0f }
                                        Box(
                                            modifier = Modifier
                                                .testTag(IslandTestTags.swapContent("card1", shown.key.priority))
                                                .wrapContentSize(Alignment.TopCenter, unbounded = true)
                                                .requiredSize(expandedCardWidth, shown.height)
                                                .graphicsLayer {
                                                    renderEffect = if (leavingBlur > 0f && motion.allowsBlur) steppedBlurEffect(
                                                        leavingBlur, IslandChoreography.LEAVING_BLUR_MAX_DP.dp.toPx()
                                                    ) else null
                                                }
                                        ) {
                                    ExpandedCardContent(
                                        priority = shown.key.priority,
                                        media = shown.media,
                                        notification = shown.notification,
                                        recording = recording,
                                        flashlightLevel = flashlightLevel,
                                        maxFlashlightLevel = maxFlashlightLevel,
                                        scale = settings.expandedScale,
                                        onCollapse = {
                                            haptics.perform(IslandHapticEvent.COLLAPSE)
                                            IslandStateManager.collapse()
                                        }
                                    )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Card 2: Secondary Action Card (smoothly expands and collapses in dual mode!)
                    if (animatedCard2Height > 1.dp) {
                        Box(
                            modifier = Modifier
                                .testTag(IslandTestTags.CARD2)
                                .offset { IntOffset(animatedCard2OffsetX.roundToInt(), animatedCard2OffsetY.roundToPx()) }
                                .layoutSize(width = { shell.geometry.width })
                                .height(animatedCard2Height)
                                .onGloballyPositioned { glassCardBounds[1] = it.boundsInWindow(); publishGlass() }
                                .graphicsLayer {
                                    alpha = animatedCard2Alpha
                                    scaleX = 0.92f + (0.08f * animatedCard2Alpha.coerceIn(0f, 1f))
                                    scaleY = 0.92f + (0.08f * animatedCard2Alpha.coerceIn(0f, 1f))
                                }
                                // M2.3: the corner is read in the draw phase; same as clip(islandShape(corner))
                                .graphicsLayer {
                                    shape = IslandShapeCache.get(shell.geometry.corner.coerceAtLeast(0.dp))
                                    clip = true
                                }
                                .background(cardBackgroundBrush)
                                .then(
                                    if (card2Outline != null) {
                                        Modifier.islandKeyline({ card2Outline.color }, card2Outline.width) {
                                            IslandShapeCache.get(shell.geometry.corner.coerceAtLeast(0.dp))
                                        }
                                    } else Modifier
                                )
                                .then(
                                    if (isExpanded && secondaryPriority != null) {
                                        Modifier.pointerInput(secondaryPriority, settings.swipeResistance) {
                                            detectHorizontalDragGestures(
                                                onDragEnd = {
                                                    val threshold = IslandTokens.Gesture.LegacySwipeDismissPx
                                                    when (secondaryPriority) {
                                                        IslandPriority.MEDIA -> {
                                                            if (abs(card2OffsetX) > threshold) {
                                                                haptics.perform(IslandHapticEvent.DISMISS)
                                                                IslandStateManager.dismissMedia()
                                                            }
                                                        }
                                                        IslandPriority.POP_NOTIFICATION -> {
                                                            if (abs(card2OffsetX) > threshold) {
                                                                if (currentNotif?.isIncomingCall == true || currentNotif?.isAlert == true) {
                                                                    // B6.2: a ringing call or alarm tucks back to the pill instead
                                                                    // of losing its Answer / Stop buttons. Decline and Stop end it.
                                                                    haptics.perform(IslandHapticEvent.COLLAPSE)
                                                                    IslandStateManager.collapse()
                                                                } else {
                                                                    haptics.perform(IslandHapticEvent.DISMISS)
                                                                    IslandStateManager.clearCurrentNotification()
                                                                }
                                                            }
                                                        }
                                                        IslandPriority.PROGRESS -> {
                                                            if (abs(card2OffsetX) > threshold) {
                                                                haptics.perform(IslandHapticEvent.DISMISS)
                                                                IslandStateManager.dismissProgress()
                                                            }
                                                        }
                                                        else -> Unit
                                                    }
                                                    card2OffsetX = 0f
                                                },
                                                onDragCancel = {
                                                    card2OffsetX = 0f
                                                },
                                                onHorizontalDrag = { _, dragAmount ->
                                                    when (secondaryPriority) {
                                                        IslandPriority.PROGRESS,
                                                        IslandPriority.SCREEN_RECORDING -> {
                                                            card2OffsetX += dragAmount * swipeFraction
                                                        }
                                                        else -> {
                                                            card2OffsetX += dragAmount
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    } else Modifier
                                )
                        ) {
                            // Subtle ambient gradient background or blurred album art for secondary card if it's the media player or flashlight
                            if (isExpanded) {
                                if (secondaryPriority == IslandPriority.MEDIA && settings.blurredAlbumArtBackground && mediaArt != null) {
                                    MediaArtBackdrop(
                                        art = blurredMediaArt ?: mediaArt,
                                        needsBlur = blurredMediaArt == null,
                                        alpha = animatedCard2Alpha,
                                        glass = settings.liquidGlassCards,
                                        shape = islandShape(animatedCornerRadius)
                                    )
                                } else {
                                    val ambientBrush = when {
                                        secondaryPriority == IslandPriority.MEDIA && mediaAccentColor != Color.Transparent -> {
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    mediaAccentColor.copy(alpha = 0.35f * animatedCard2Alpha),
                                                    mediaAccentColor.copy(alpha = 0.12f * animatedCard2Alpha),
                                                    Color.Transparent
                                                )
                                            )
                                        }
                                        secondaryPriority == IslandPriority.FLASHLIGHT -> {
                                            val blurpleTint = IslandTokens.FlashlightTint
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    blurpleTint.copy(alpha = 0.06f * animatedCard2Alpha),
                                                    blurpleTint.copy(alpha = 0.20f * animatedCard2Alpha)
                                                )
                                            )
                                        }
                                        secondaryPriority == IslandPriority.SCREEN_RECORDING -> {
                                            val redTint = IslandTokens.RecordingRed
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    redTint.copy(alpha = 0.16f * animatedCard2Alpha),
                                                    redTint.copy(alpha = 0.05f * animatedCard2Alpha),
                                                    Color.Transparent
                                                )
                                            )
                                        }
                                        else -> null
                                    }
                                    if (ambientBrush != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(ambientBrush)
                                        )
                                    }
                                }
                            }

                            if (animatedCard2Alpha > 0.15f && secondaryPriority != null) {
                                Box(
                                    modifier = Modifier
                                        .testTag(IslandTestTags.content("card2", secondaryPriority))
                                        .wrapContentSize(Alignment.TopCenter, unbounded = true)
                                        .requiredSize(
                                            expandedCardWidth,
                                            cardHeightFor(secondaryPriority, settings.expandedScale, notifBaseHeight, progressBaseHeight, notifDensity.fontScale)
                                        )
                                        .graphicsLayer {
                                            renderEffect = if (card2Expanded) null else steppedBlurEffect(
                                                maxOf(1f - animatedCard2Alpha, shell.morphSpeed()), 10.dp.toPx()
                                            )
                                        }
                                        // Inner padding lives in each view (cardInset, V2.2)
                                ) {
                                    ExpandedCardContent(
                                        priority = secondaryPriority,
                                        media = currentMedia,
                                        notification = if (secondaryPriority == IslandPriority.PROGRESS) currentProgress else currentNotif,
                                        recording = recording,
                                        flashlightLevel = flashlightLevel,
                                        maxFlashlightLevel = maxFlashlightLevel,
                                        scale = settings.expandedScale,
                                        onCollapse = {
                                            haptics.perform(IslandHapticEvent.COLLAPSE)
                                            IslandStateManager.collapse()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Minimised Island Container: Positioned strictly at camera cutout level (settings.topOffsetDp.dp)
        // Shrinks horizontally to 0 width while the card expands downwards, and blossoms from 0 width when minimising!
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = shell.xDp.roundToPx(),
                        y = settings.topOffsetDp.dp.roundToPx()
                    )
                },
            contentAlignment = Alignment.TopCenter
        ) {
            // C3.10: everything around the camera (bubble, neck, notch ears, pill, parentheses)
            // draws text at the compact font scale
            CompositionLocalProvider(LocalDensity provides compactDensity) {
            // Smoothly fade in over the first frames where it is barely a circle emerging from the punch hole,
            // and smoothly fade out when shrinking back into the punch hole.
            // Applies to both single and dual activities!
            val circleThreshold = (settings.heightDp.dp * 0.95f).coerceAtLeast(10.dp)
            val emergenceProgress = (animatedCompactWidth / circleThreshold).coerceIn(0f, 1f)
            val compactPillAlpha = emergenceProgress * emergenceProgress * (3f - 2f * emergenceProgress)

            // 1. Auxiliary Circular Island Bubble: Placed on the LAYER BELOW (rendered first so main pill covers it!)
            // Fixed circular shape & size; emerges and retracts purely along the X axis from the middle of the punch hole (x = 0)
            if (isDual || animatedBubbleOffsetX > 1.dp) {
                val bubbleOffsetXPx = with(LocalDensity.current) { animatedBubbleOffsetX.roundToPx() }
                val baseBubbleAlpha = if (isExpanded) {
                    ((1f - expandProgress * 4f).coerceIn(0f, 1f))
                } else if (!isOccupied) {
                    0f
                } else {
                    1f
                }
                // When emerging from the punch hole, the secondary bubble also fades in with the main island
                // so no opaque circle sits exposed at the punch hole during the initial frames!
                val bubbleAlpha = baseBubbleAlpha * compactPillAlpha

                if (bubbleAlpha > 0.01f) {
                    val emergedDistance = animatedBubbleOffsetX - (compactMainHalf - bubbleSize / 2f)
                    val contentAlpha = ((emergedDistance - bubbleSize * 0.35f) / (bubbleSize * 0.55f)).coerceIn(0f, 1f) * bubbleAlpha

                    Box(
                        modifier = Modifier
                            .testTag(IslandTestTags.BUBBLE)
                            .islandNodeSemantics(bubbleSpeech, bubbleActions)
                            .offset { IntOffset(x = bubbleOffsetXPx, y = 0) }
                            .size(bubbleSize)
                            .graphicsLayer {
                                alpha = bubbleAlpha
                                scaleX = bubblePressScale
                                scaleY = bubblePressScale
                            }
                            // V3.3: the pill's squircle family (a capsule, drawn by outline: identical to a circle)
                            .clip(IslandShapeCache.get(bubbleSize / 2))
                            .background(Color.Black)
                            .then(
                                if (bubbleOutline != null) {
                                    // Fades in as the neck snaps, so no second edge while it still touches the pill
                                    val gap = animatedBubbleOffsetX - bubbleSize / 2f - animatedCompactWidth / 2f
                                    val emergence = IslandOutline.bubbleEmergence(gap)
                                    Modifier.islandKeyline({ bubbleOutline.colorAt(emergence) }, bubbleOutline.width) {
                                        IslandShapeCache.get(bubbleSize / 2)
                                    }
                                } else Modifier
                            )
                            .combinedClickable(
                                interactionSource = bubbleInteraction,
                                indication = null,
                                onClickLabel = bubbleSpeech?.clickLabel,
                                onLongClickLabel = bubbleSpeech?.longClickLabel,
                                onClick = {
                                    haptics.perform(IslandHapticEvent.TAP_EXPAND)
                                    IslandStateManager.expand(secondaryPriority)
                                },
                                onLongClick = {
                                    haptics.perform(IslandHapticEvent.LONG_PRESS)
                                    openAppForPriority(
                                        context = context,
                                        priority = secondaryPriority,
                                        media = currentMedia,
                                        notification = currentNotif,
                                        progress = currentProgress
                                    )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (contentAlpha > 0.05f) {
                            Box(
                                modifier = Modifier
                                    .testTag(IslandTestTags.content("bubble", secondaryPriority))
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = contentAlpha },
                                contentAlignment = Alignment.Center
                            ) {
                                CompositionLocalProvider(LocalNumbersSpoken provides false) {
                                    AuxiliaryBubbleContent(
                                        priority = secondaryPriority,
                                        media = currentMedia,
                                        notification = if (secondaryPriority == IslandPriority.PROGRESS) currentProgress else currentNotif,
                                        recording = recording,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // A2.4: "+N" mirrors the bubble on the pill's other side: the bubble's size, surface and
            // gap, and its slide and fades, so the two always move together (it slides back into the
            // camera and fades as a card opens, exactly like the bubble). A tap opens their cards.
            val shownOverflow = com.droidbubble.app.island.rememberLastNonNull(scene.overflowCount.takeIf { it > 0 }) ?: 0
            val overflowFade by animateFloatAsState(
                targetValue = if (scene.overflowCount > 0) 1f else 0f,
                animationSpec = sizeAnimSpecFloat,
                label = "overflowFade",
            )
            if (shownOverflow > 0 && (isDual || animatedBubbleOffsetX > 1.dp)) {
                // The bubble's own alpha rules
                val counterBase = if (isExpanded) {
                    ((1f - expandProgress * 4f).coerceIn(0f, 1f))
                } else if (!isOccupied) {
                    0f
                } else {
                    1f
                }
                val counterAlpha = counterBase * compactPillAlpha * overflowFade
                if (counterAlpha > 0.01f) {
                    val counterEmerged = animatedBubbleOffsetX - (compactMainHalf - bubbleSize / 2f)
                    val counterContentAlpha = ((counterEmerged - bubbleSize * 0.35f) / (bubbleSize * 0.55f)).coerceIn(0f, 1f) * counterAlpha
                    val counterX = with(LocalDensity.current) { -animatedBubbleOffsetX.roundToPx() }
                    val counterLabel = if (shownOverflow == 1) "1 more activity" else "$shownOverflow more activities"
                    Box(
                        modifier = Modifier
                            .testTag(IslandTestTags.OVERFLOW)
                            .offset { IntOffset(x = counterX, y = 0) }
                            .size(bubbleSize)
                            .graphicsLayer {
                                alpha = counterAlpha
                            }
                            .clip(IslandShapeCache.get(bubbleSize / 2))
                            .background(Color.Black)
                            .then(
                                if (bubbleOutline != null) {
                                    val gap = animatedBubbleOffsetX - bubbleSize / 2f - animatedCompactWidth / 2f
                                    val emergence = IslandOutline.bubbleEmergence(gap)
                                    Modifier.islandKeyline({ bubbleOutline.colorAt(emergence) }, bubbleOutline.width) {
                                        IslandShapeCache.get(bubbleSize / 2)
                                    }
                                } else Modifier
                            )
                            .semantics(mergeDescendants = true) {
                                contentDescription = counterLabel
                                customActions = listOf(
                                    androidx.compose.ui.semantics.CustomAccessibilityAction("Show other activities") {
                                        IslandStateManager.expandOverflow(); true
                                    }
                                )
                            }
                            .then(
                                if (scene.emergesBubble) Modifier.clickable {
                                    haptics.perform(IslandHapticEvent.TAP_EXPAND)
                                    IslandStateManager.expandOverflow()
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(modifier = Modifier.graphicsLayer { alpha = counterContentAlpha }) {
                            com.droidbubble.app.island.RollingNumberText(
                                text = "+$shownOverflow",
                                color = IslandTokens.ControlLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // Liquid split: while the secondary bubble separates from the pill, a black "neck" with
            // concave sides joins them and thins until it snaps, like two drops pulling apart.
            // Only drawn during the split itself, so it costs nothing at rest.
            if (isDual && !isExpanded && animatedBubbleOffsetX > 1.dp && animatedCompactWidth > settings.heightDp.dp) {
                val pillH = settings.heightDp.dp
                val pillRight = animatedCompactWidth / 2f
                val gap = (animatedBubbleOffsetX - bubbleSize / 2f) - pillRight
                val snapGap = IslandTokens.Shell.NeckSnapGap
                // 1 while the shapes overlap, 0 once the gap reaches snapGap
                val neck = (1f - gap / snapGap).coerceIn(0f, 1f)
                // Both ends tuck inside the round caps so only the concave waist is visible
                val neckStart = pillRight - pillH * 0.3f
                val neckEnd = animatedBubbleOffsetX - bubbleSize * 0.2f
                if (neck > 0.02f && neckEnd > neckStart && gap > -bubbleSize * 0.6f) {
                    val neckCenterX = (neckStart + neckEnd) / 2f
                    Canvas(
                        modifier = Modifier
                            .offset { IntOffset(x = neckCenterX.roundToPx(), y = 0) }
                            .size(neckEnd - neckStart, pillH)
                            .graphicsLayer { alpha = compactPillAlpha }
                    ) {
                        val w = size.width
                        val cy = size.height / 2f
                        val edgeHalf = size.height * 0.42f
                        val waistHalf = (size.height / 2f) * neck * 0.85f
                        // Quadratic control point that puts the curve's midpoint at the waist
                        val ctrlTop = cy - 2f * waistHalf + edgeHalf
                        val ctrlBottom = cy + 2f * waistHalf - edgeHalf
                        val neckPath = Path().apply {
                            moveTo(0f, cy - edgeHalf)
                            quadraticTo(w / 2f, ctrlTop, w, cy - edgeHalf)
                            lineTo(w, cy + edgeHalf)
                            quadraticTo(w / 2f, ctrlBottom, 0f, cy + edgeHalf)
                            close()
                        }
                        drawPath(neckPath, Color.Black)
                    }
                }
            }

            // Notch style: a black bridge with concave "ears" joins the pill to the top edge of the
            // screen. Drawn under the pill and follows its width, so every morph still works.
            val compactPillShape = if (settings.isNotch) {
                notchPillShape(settings.heightDp.dp * 0.45f)
            } else {
                islandShape(settings.heightDp.dp / 2)
            }
            if (settings.isNotch && animatedCompactWidth > 0.5.dp) {
                val notchEar = (8.dp * compactPillAlpha).coerceAtLeast(0.dp)
                val bridgeHeight = settings.topOffsetDp.dp + settings.heightDp.dp / 2f
                Canvas(
                    modifier = Modifier
                        .offset { IntOffset(x = 0, y = -settings.topOffsetDp.dp.roundToPx()) }
                        .size(animatedCompactWidth + notchEar * 2, bridgeHeight)
                        .graphicsLayer {
                            alpha = compactPillAlpha
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            scaleX = pillPressScale
                        }
                ) {
                    val bridge = notchBridgePath(size.width, size.height, notchEar.toPx())
                    drawPath(bridge, Color.Black)
                    // V6.2: the ears carry the pill's outline up to the screen edge; the stroke
                    // is doubled and clipped to the bridge, so it sits inside like the pill's
                    pillOutline?.let { o ->
                        clipPath(bridge) {
                            drawPath(
                                notchEarsPath(size.width, size.height, notchEar.toPx()),
                                o.colorAt(compactPillAlpha),
                                style = Stroke(o.width.toPx() * 2f),
                            )
                        }
                    }
                }
            }

            // 2. Main Compact Pill: Rendered on top of the bubble (covers it when sliding near x = 0)
            if (pillShown) {
                Box(
                    modifier = Modifier
                        .testTag(IslandTestTags.PILL)
                        .islandLiveRegion(pillAnnouncement, isExpanded)
                        .islandNodeSemantics(pillSpeech, pillActions)
                        .layoutSize(width = { compactWidthState.value })
                        .height(settings.heightDp.dp)
                        .graphicsLayer {
                            alpha = compactPillAlpha
                            // A notch stays attached to the top edge: no bounce away from it
                            translationY = if (settings.isNotch) 0f else idleBounceY.value.dp.toPx()
                            if (settings.isNotch) transformOrigin = TransformOrigin(0.5f, 0f)
                            scaleX = idleBounceScale.value * pillPressScale
                            scaleY = idleBounceScale.value * pillPressScale
                        }
                        .clip(compactPillShape)
                        .background(if (pillFilled) Color.Black else Color.Transparent)
                        .then(
                            // V6.2: the notch is outlined too, sides and bottom only (its top is the screen edge)
                            if (pillOutline != null && pillOutlined) {
                                Modifier.islandKeyline(
                                    { pillOutline.colorAt(compactPillAlpha) },
                                    pillOutline.width,
                                    openTop = settings.isNotch,
                                ) { compactPillShape }
                            } else Modifier
                        )
                        // Swipe left: shrink the pill into the camera circle. On the camera circle, a
                        // right swipe (or a tap) brings it back. A right swipe on the full pill does
                        // nothing (B6.4, D6): it used to hide the island until the next event, a trap.
                        // The drag is still consumed so it doesn't leak to the card below.
                        .pointerInput(isExpanded, userMinimized) {
                            var dragTotal = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { dragTotal = 0f },
                                onHorizontalDrag = { change, amount ->
                                    change.consume()
                                    dragTotal += amount
                                },
                                onDragEnd = {
                                    val threshold = IslandTokens.Gesture.LegacyPillSwipe.toPx()
                                    when {
                                        isExpanded -> Unit
                                        userMinimized && dragTotal > threshold -> {
                                            haptics.perform(IslandHapticEvent.RESTORE)
                                            IslandStateManager.restoreIsland()
                                        }
                                        dragTotal < -threshold && !userMinimized -> {
                                            haptics.perform(IslandHapticEvent.MINIMISE)
                                            IslandStateManager.minimizeIsland()
                                        }
                                    }
                                }
                            )
                        }
                        .combinedClickable(
                            interactionSource = pillInteraction,
                            indication = null,
                            onClickLabel = pillSpeech?.clickLabel,
                            onLongClickLabel = pillSpeech?.longClickLabel,
                            onClick = {
                                if (userMinimized) {
                                    haptics.perform(IslandHapticEvent.RESTORE)
                                    IslandStateManager.restoreIsland()
                                } else if (!isExpanded && isOccupied && !isUnlock && !isBluetooth && !isRingerMode) {
                                    haptics.perform(IslandHapticEvent.TAP_EXPAND)
                                    IslandStateManager.expand(primaryPriority)
                                } else if (!isExpanded && !isOccupied && settings.alwaysShowPill) {
                                    haptics.perform(IslandHapticEvent.IDLE_TAP)
                                    coroutineScope.launch {
                                        launch {
                                            idleBounceY.snapTo(0f)
                                            idleBounceY.animateTo(
                                                targetValue = 3.5f,
                                                animationSpec = motion.tween(MotionTween.IDLE_TAP_DOWN)
                                            )
                                            idleBounceY.animateTo(
                                                targetValue = -1.5f,
                                                animationSpec = motion.tween(MotionTween.IDLE_TAP_UP)
                                            )
                                            idleBounceY.animateTo(
                                                targetValue = 0f,
                                                animationSpec = motion.spring(motion.idleTapSettle)
                                            )
                                        }
                                        launch {
                                            idleBounceScale.snapTo(1f)
                                            idleBounceScale.animateTo(
                                                targetValue = 0.95f,
                                                animationSpec = motion.tween(MotionTween.IDLE_TAP_DOWN)
                                            )
                                            idleBounceScale.animateTo(
                                                targetValue = 1.04f,
                                                animationSpec = motion.tween(MotionTween.IDLE_TAP_UP)
                                            )
                                            idleBounceScale.animateTo(
                                                targetValue = 1.0f,
                                                animationSpec = motion.spring(motion.idleTapSettle)
                                            )
                                        }
                                    }
                                }
                            },
                            onLongClick = {
                                if (!isExpanded && !isUnlock && !isBluetooth && !isRingerMode) {
                                    haptics.perform(IslandHapticEvent.LONG_PRESS)
                                    openAppForPriority(
                                        context = context,
                                        priority = primaryPriority,
                                        media = currentMedia,
                                        notification = currentNotif,
                                        progress = currentProgress
                                    )
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // M3.1: the pill's content is gone by p 0.35, and back below it, either way
                    val compactHidden = userMinimized && !isCharging && !isUnlock && !isBluetooth && !isRingerMode
                    fun compactAlpha(): Float = if (compactHidden) 0f else IslandChoreography.compactAlpha(contentP())

                    // Background darker green progress bar for charging status:
                    if (isCharging || chargingContentAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = chargingContentAlpha }
                                .background(IslandTokens.ChargingFillDark)
                        )

                        // I3.3: same fill, its width read in the draw phase (it was a layout argument)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = chargingContentAlpha }
                                .drawBehind {
                                    val w = size.width * animatedChargingProgress.value.coerceIn(0.001f, 1f)
                                    val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                                    drawRect(
                                        Brush.horizontalGradient(
                                            colors = listOf(IslandTokens.ChargingFillFrom, IslandTokens.ChargingFillTo),
                                            startX = if (rtl) size.width else 0f,
                                            endX = if (rtl) size.width - w else w,
                                        ),
                                        topLeft = Offset(if (rtl) size.width - w else 0f, 0f),
                                        size = Size(w, size.height),
                                    )
                                }
                        )
                    }

                    // 1. Compact Content or Charging Content: strictly clear 36dp center over punch-hole
                    if (isCharging || chargingContentAlpha > 0.01f) {
                        val wattage = charging?.wattage
                        val chargingLabel = if (wattage != null && wattage >= 1.0) {
                            if (wattage >= 10.0 || (wattage % 1.0) < 0.05 || (wattage % 1.0) > 0.95) {
                                "${wattage.roundToInt()}W"
                            } else {
                                String.format(Locale.US, "%.1fW", wattage)
                            }
                        } else {
                            "Charging"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = IslandTokens.Shell.ChargingContentPadding)
                                .graphicsLayer { alpha = chargingContentAlpha },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left: Wattage (e.g. "33W") or "Charging" to save extreme space
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // I3.3: a bolt that bounces as charging starts and fills with the %
                                run {
                                    val chargeStart = IslandStateManager.iconSignals.collectAsState().value.chargeStart
                                    val pct = rememberUpdatedState(charging?.percentage ?: 100)
                                    LayeredIcon(
                                        IslandIcons.Compact.Charging,
                                        IslandTokens.ChargingGreen,
                                        modifier = Modifier.iconEffect(IconEffect.Bounce(), trigger = chargeStart),
                                        size = IslandTokens.Glyph.Compact - ChargingBolt.SHRINK,
                                        layers = ChargingBolt.LAYERS,
                                        level = { pct.value / 100f },
                                    )
                                    Spacer(Modifier.width(ChargingBolt.GAP))
                                }
                                // V3.5: the wattage always fits (the pill is sized for "000W");
                                // "Charging" squeezes or drops, leaving the bolt, never "…"
                                val chargingStyle = TextStyle(fontSize = IslandType.CompactValue, fontWeight = FontWeight.SemiBold)
                                val chargingFit = com.droidbubble.app.island.layout.rememberCompactFit(
                                    chargingLabel,
                                    alertSides.charging - (IslandTokens.Glyph.Compact - ChargingBolt.SHRINK) - ChargingBolt.GAP,
                                    chargingStyle,
                                )
                                if (wattage != null && wattage >= 1.0) {
                                    // D3.1: the wattage rolls; it always fits, so no squeeze
                                    RollingNumberText(
                                        text = chargingLabel,
                                        color = IslandTokens.ChargingGreen,
                                        fontSize = IslandType.CompactValue,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                } else chargingFit.text?.let {
                                    Text(
                                        text = it,
                                        color = IslandTokens.ChargingGreen,
                                        style = com.droidbubble.app.island.layout.CompactFit.squeezed(chargingStyle, chargingFit),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Center: 36dp deadzone strictly over camera cutout
                            com.droidbubble.app.island.layout.CameraGap()

                            // Right: Current battery percentage in green
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                // D3.1: rolls up as it charges, in a "100%" slot
                                RollingNumberText(
                                    text = "${charging?.percentage ?: 100}%",
                                    color = IslandTokens.ChargingGreen,
                                    fontSize = IslandType.CompactValue,
                                    fontWeight = FontWeight.SemiBold,
                                    slotTemplate = "100%",
                                )
                            }
                        }
                    } else if (isUnlock || unlockContentAlpha > 0.01f) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp)
                                .graphicsLayer { alpha = unlockContentAlpha },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left: Unlocked lock icon at the slight edge of the island
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Icon(
                                    imageVector = IslandIcons.Compact.Unlocked,
                                    contentDescription = "Unlocked",
                                    tint = Color.White,
                                    modifier = Modifier.size(IslandTokens.Glyph.Compact)
                                )
                            }

                            // Center: 36dp deadzone strictly over camera cutout
                            com.droidbubble.app.island.layout.CameraGap()

                            // Right: Checkmark at the slight edge of the island with smooth bounce growth animation
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                // I2.2: the check draws itself on, a little after the pill appears
                                DrawOnIcon(
                                    IconStrokes.Check, drawn = isUnlock, tint = Color.White,
                                    contentDescription = "Success", delayFraction = CHECK_DELAY_FRACTION,
                                )
                            }
                        }
                    } else if (isBluetooth || bluetoothContentAlpha > 0.01f) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp)
                                .graphicsLayer { alpha = bluetoothContentAlpha },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left: Bluetooth icon at the slight edge of the island
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                // I3.2: the glyph appears with the pill, then the check draws on
                                DynamicIconVisibility(visible = isBluetooth, appearOnEnter = true) {
                                    Icon(
                                        imageVector = if (connectionAlert == IslandStateManager.ConnectionAlert.WIFI) IslandIcons.Compact.Wifi else IslandIcons.Compact.Bluetooth,
                                        contentDescription = if (connectionAlert == IslandStateManager.ConnectionAlert.WIFI) "Wi-Fi" else "Bluetooth",
                                        tint = Color.White,
                                        modifier = Modifier.size(IslandTokens.Glyph.Compact)
                                    )
                                }
                            }

                            // Center: 36dp deadzone strictly over camera cutout
                            com.droidbubble.app.island.layout.CameraGap()

                            // Right: Checkmark at the slight edge of the island with smooth bounce growth animation
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                DrawOnIcon(
                                    IconStrokes.Check, drawn = isBluetooth, tint = Color.White,
                                    contentDescription = "Connected", delayFraction = CHECK_DELAY_FRACTION,
                                )
                            }
                        }
                    } else if (isRingerMode || ringerContentAlpha > 0.01f) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = IslandTokens.Shell.AlertContentPadding)
                                .graphicsLayer { alpha = ringerContentAlpha },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left: Ringer icon (Bell, Slashed Bell, or Vibration)
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                val iconTint = if (displayRingerMode == RingerMode.SILENT) {
                                    IslandTokens.RingerSilentRed // Red icon for silent
                                } else {
                                    Color.White
                                }

                                // I2.2: Ring and Silent keep the bell and draw the slash on or off;
                                // to or from Vibrate (an unrelated glyph) is a replace
                                DynamicIconSwitch(target = displayRingerMode == RingerMode.VIBRATE) { vibrate ->
                                    if (vibrate) {
                                        Icon(
                                            imageVector = IslandIcons.Compact.RingerVibrate,
                                            contentDescription = RingerMode.VIBRATE.name,
                                            tint = Color.White,
                                            modifier = Modifier
                                                .size(IslandTokens.Glyph.Compact)
                                                .iconEffect(IconEffect.Wiggle(IconEffect.WiggleAxis.Horizontal), trigger = vibrateArrival)
                                        )
                                    } else {
                                        SlashOverlay(
                                            slashed = displayRingerMode == RingerMode.SILENT,
                                            slashTint = iconTint,
                                            slashedGlyph = {
                                                Icon(
                                                    imageVector = IslandIcons.Compact.RingerSilent,
                                                    contentDescription = RingerMode.SILENT.name,
                                                    tint = iconTint,
                                                    modifier = Modifier.size(IslandTokens.Glyph.Compact)
                                                )
                                            }
                                        ) {
                                            Icon(
                                                imageVector = IslandIcons.Compact.RingerOn,
                                                contentDescription = displayRingerMode.name,
                                                tint = iconTint,
                                                modifier = Modifier
                                                    .size(IslandTokens.Glyph.Compact)
                                                    .iconEffect(IconEffect.Wiggle(), trigger = ringArrival, pivot = TransformOrigin(0.5f, 0f))
                                            )
                                        }
                                    }
                                }
                            }

                            // Center: 36dp deadzone strictly over camera cutout
                            com.droidbubble.app.island.layout.CameraGap()

                            // Right: Text label (Silent, Vibrate, Ring) with smooth bounce scaling & alpha
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                // Always composed in this row; its layer alpha shows and hides it
                                run {
                                    val labelText = when (displayRingerMode) {
                                        RingerMode.SILENT -> "Silent"
                                        RingerMode.VIBRATE -> "Vibrate"
                                        RingerMode.RING -> "Ring"
                                    }
                                    val labelColor = if (displayRingerMode == RingerMode.SILENT) {
                                        IslandTokens.RingerSilentRed // Red text for silent
                                    } else {
                                        Color.White
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.graphicsLayer {
                                            alpha = ringerSecondaryAlpha.value
                                            scaleX = ringerSecondaryScale.value
                                            scaleY = ringerSecondaryScale.value
                                        }
                                    ) {
                                        // V3.5: the pill is sized for "Vibrate", so every label fits whole
                                        Text(
                                            text = labelText,
                                            color = labelColor,
                                            fontSize = IslandType.CompactLabel,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    } else if (!compactHidden && compactContentShown && animatedCompactWidth > 24.dp) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val a = compactAlpha()
                                    alpha = a
                                    // Pill content leaving for the card blurs out with the morph
                                    renderEffect = if (isExpanded && motion.allowsBlur) steppedBlurEffect(
                                        maxOf(1f - a, shell.morphSpeed()), IslandChoreography.LEAVING_BLUR_MAX_DP.dp.toPx()
                                    ) else null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            // Switching activity: old content shrinks and blurs out while the new one
                            // springs in sharp, instead of swapping instantly
                            // M3.4: keyed on the activity, not just its priority, so a message from
                            // another app transitions too; same-key updates change in place
                            AnimatedContent(
                                targetState = CompactPayload(
                                    key = primaryKey,
                                    media = currentMedia,
                                    notification = if (primaryPriority == IslandPriority.PROGRESS) currentProgress else currentNotif
                                ),
                                contentKey = { it.key },
                                transitionSpec = {
                                    (fadeIn(motion.tween(MotionTween.COMPACT_SWAP_FADE_IN)) +
                                        scaleIn(initialScale = 0.85f, animationSpec = motion.spring(motion.compactSwapScale))) togetherWith
                                        (fadeOut(motion.tween(MotionTween.COMPACT_SWAP_OUT)) +
                                            scaleOut(targetScale = 0.85f, animationSpec = motion.tween(MotionTween.COMPACT_SWAP_OUT))) using
                                        SizeTransform(clip = false)
                                },
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize(),
                                label = "compactContentSwap"
                            ) { shown ->
                                val shownPriority = shown.key.priority
                                Box(
                                    modifier = Modifier
                                        .testTag(IslandTestTags.content("pill", shownPriority))
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            // Only the leaving activity blurs, with the bump (D2.1:
                                            // |width velocity| / kick) and the pill's width change;
                                            // the new one stays sharp
                                            renderEffect = if (shown.key != primaryKey) steppedBlurEffect(
                                                maxOf(bumpBlur(pillWidth.velocity, bumpVelocity), pillMorphSpeed()), 12.dp.toPx()
                                            ) else null
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    CompositionLocalProvider(LocalNumbersSpoken provides false) {
                                        CompactContent(
                                            priority = shownPriority,
                                            media = shown.media,
                                            notification = shown.notification,
                                            recording = recording,
                                            flashlightLevel = flashlightLevel,
                                            maxFlashlightLevel = maxFlashlightLevel,
                                            secondaryPriority = secondaryPriority,
                                            horizontalInset = ((settings.heightDp.dp - 20.dp) / 2f).coerceIn(6.dp, 14.dp),
                                            maxSide = compactMaxSide,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Parentheses Accents: Neat parentheses-shaped brackets on each side of the island
            // Shorter than the height of the island, smoothly positioning symmetrically around 1 or 2 activities, and neatly close to the edges.
            // Hidden while two activities share the island (main pill + secondary bubble)
            val targetParenthesisAlpha = if (!isOccupied || isDual || userHidden || userMinimized || settings.isNotch) 0f else ((1f - expandProgress * 3.5f).coerceIn(0f, 1f))
            val parenthesisAlphaAnim by animateFloatAsState(
                targetValue = targetParenthesisAlpha,
                animationSpec = motion.effects(),
                label = "parenthesisAlpha"
            )

            // Fades in a split second earlier as the island begins emerging from the punch hole
            val parenthesisEmergenceAlpha = (animatedCompactWidth / 14.dp).coerceIn(0f, 1f)
            val effectiveParenthesisAlpha = parenthesisAlphaAnim * parenthesisEmergenceAlpha

            if (settings.bubbleEffectEnabled && effectiveParenthesisAlpha > 0.01f && animatedCompactWidth > 3.dp) {
                val parenthesisHeight = (settings.heightDp.dp * 0.52f).coerceIn(16.dp, 21.dp)
                val extraShootDp = parenthesisExtraShoot.value.coerceAtLeast(0f).dp
                val parenthesisWidth = 5.0.dp + (extraShootDp * 0.20f)
                val parenthesisGap = 3.5.dp
                val parenthesisStroke = 1.8.dp
                val density = LocalDensity.current

                val pYPx = with(density) { ((settings.heightDp.dp - parenthesisHeight) / 2f).roundToPx() }
                val tipOffsetFromCenter = (parenthesisWidth - parenthesisStroke) / 2f

                // Left parenthesis `(`: tips facing right are at centerX + tipOffsetFromCenter.
                // Sits at islandLeft - parenthesisGap - extraShootDp.
                val islandLeftDp = -animatedCompactWidth / 2f
                val leftCenterXPx = with(density) {
                    (islandLeftDp - parenthesisGap - extraShootDp - tipOffsetFromCenter).roundToPx()
                }

                // Right parenthesis `)`: tips facing left are at centerX - tipOffsetFromCenter.
                // Sits at rightContentEdgeDp + parenthesisGap + extraShootDp.
                // When emerging, curve shoots out slightly further from the island and settles back.
                val bubbleRightEdge = animatedBubbleOffsetX + (bubbleSize / 2f)
                val rightContentEdgeDp = if (!isCharging && !isUnlock && !isBluetooth && !isRingerMode && animatedBubbleOffsetX > 1.dp) {
                    maxOf(animatedCompactWidth / 2f, bubbleRightEdge)
                } else {
                    animatedCompactWidth / 2f
                }
                val rightCenterXPx = with(density) {
                    (rightContentEdgeDp + parenthesisGap + extraShootDp + tipOffsetFromCenter).roundToPx()
                }

                val bracketColor = Color.Black

                // Left Parenthesis `(`
                ParenthesisBracket(
                    isLeft = true,
                    width = parenthesisWidth,
                    height = parenthesisHeight,
                    strokeWidth = parenthesisStroke,
                    color = bracketColor,
                    modifier = Modifier
                        .offset { IntOffset(x = leftCenterXPx, y = pYPx) }
                        .graphicsLayer { alpha = effectiveParenthesisAlpha }
                )

                // Right Parenthesis `)`
                ParenthesisBracket(
                    isLeft = false,
                    width = parenthesisWidth,
                    height = parenthesisHeight,
                    strokeWidth = parenthesisStroke,
                    color = bracketColor,
                    modifier = Modifier
                        .offset { IntOffset(x = rightCenterXPx, y = pYPx) }
                        .graphicsLayer { alpha = effectiveParenthesisAlpha }
                )
            }
                    }
}
    }
}

// M3.2: staggers as fractions of the shape's own progress (03 §6)
private const val CARD2_STARTS_AT = 0.1f
private const val BUBBLE_EMERGE_AT = 0.95f

/** D2.1 / D2.3: one kick on the pill's width, [fraction] of it at the peak. [id] counts kicks. */
private data class BumpRequest(val id: Int, val fraction: Float)

/** D2.1: a pill narrower than this share of its target is still appearing, so it isn't bumped. */
private const val BUMP_MIN_SHOWN = 0.5f

/** D2.1: the leaving content's blur while the pill breathes, 0 to 1. */
internal fun bumpBlur(widthVelocity: Float, kick: Float): Float =
    if (kick <= 0f) 0f else (kotlin.math.abs(widthVelocity) / kick).coerceIn(0f, 1f)
private const val PARENTHESES_SHOOT_AT = 0.6f

/** M3.3: what card 1 shows, frozen per [ContentKey] so leaving content keeps its own data and height. */
@Immutable
private data class Card1Payload(
    val key: ContentKey,
    val media: MediaInfo?,
    val notification: NotificationInfo?,
    val height: Dp,
)

/** M3.4: what the pill shows, frozen per [ContentKey] so leaving content keeps its own data. */
@Immutable
private data class CompactPayload(
    val key: ContentKey,
    val media: MediaInfo?,
    val notification: NotificationInfo?,
)

/** M3.3: incoming card content grows from 92% (03 §6), the same as [IslandChoreography.incomingScale]. */
private const val CARD_SWAP_SCALE_DROP = 0.08f

/** How far a resisting card moves per pixel of finger travel. */
private const val RESISTED_SWIPE_FRACTION = 0.18f

/** I2.2: the check starts drawing this far into its spring, after the pill has begun to appear. */
private const val CHECK_DELAY_FRACTION = 0.3f

/** I3.3: the charging pill's bolt (owner approved, 2026-11-15). */
internal object ChargingBolt {
    /** The bolt is the compact glyph size minus this. */
    val SHRINK = 4.dp
    /** Space between the bolt and the wattage. */
    val GAP = 3.dp
    /** Bands the bolt fills in, bottom up. */
    const val LAYERS = 4
}
