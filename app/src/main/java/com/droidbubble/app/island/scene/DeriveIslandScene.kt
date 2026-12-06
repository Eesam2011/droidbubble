package com.droidbubble.app.island.scene

import com.droidbubble.app.island.IslandStateManager
import com.droidbubble.app.island.activity.legacyPriority
import com.droidbubble.app.island.notificationSlotGate
import com.droidbubble.app.model.IslandPriority
import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.model.allows

/**
 * What the island shows for a given state: which activities are visible, which one is primary,
 * which one is secondary, and which glance covers them. Pure, so the view and the window can
 * share one answer (F1).
 *
 * The rules are the ones `IslandOverlayRoot` had inline (F1.1 lifted them unchanged).
 */
fun deriveIslandScene(inputs: IslandInputs, settings: IslandSettings, env: IslandEnv): IslandScene {
    val allowInOrientation = settings.isEnabled && (settings.showInLandscape || !env.isLandscape)
    // F1.4: "hide on lock screen" was the window's rule only; now the scene carries it for both
    val allowOnLockScreen = !settings.hideOnLockScreen || !inputs.isDeviceLocked
    if (!allowInOrientation || !allowOnLockScreen) return IslandScene.Off
    // Mute mode: only calls (ringing and ongoing), alarms and Time's up show; nothing else
    val callsOnly = settings.muteMode

    val currentMedia = inputs.media
    val currentNotif = inputs.notification
    val currentProgress = inputs.progress
    val foregroundPackage = inputs.foregroundPackage

    val isRecording = inputs.recording.isRecording && settings.showScreenRecording && !callsOnly
    val isProgress = !callsOnly && currentProgress != null && settings.showLiveProgress &&
        currentProgress.packageName != foregroundPackage
    // A ringing call always shows, even if the phone app's call screen is the foreground window
    // B3.1: messages need "Incoming Notifications", calls and live activities their own toggles
    val notifGate = currentNotif?.let { notificationSlotGate(it) }
    val isNotification = currentNotif != null && notifGate != null && settings.allows(notifGate) &&
        (!callsOnly || currentNotif.isCall || currentNotif.isAlert) &&
        (currentNotif.packageName != foregroundPackage || currentNotif.isIncomingCall)
    val isMedia = !callsOnly && currentMedia != null && currentMedia.packageName != foregroundPackage &&
        (!settings.dismissMediaOnPause || currentMedia.isPlaying) &&
        (currentMedia.isPlaying || currentMedia.title.isNotBlank()) && settings.showMedia
    val isFlashlight = settings.showFlashlight && inputs.isFlashlightOn && !callsOnly
    val isCharging = settings.showCharging && inputs.charging != null && !callsOnly
    val isUnlock = inputs.isUnlocked && !isCharging && !callsOnly
    val connectionAlertEnabled =
        if (inputs.connectionAlert == IslandStateManager.ConnectionAlert.WIFI) settings.showWifi else settings.showBluetooth
    val isBluetooth = connectionAlertEnabled && inputs.isBluetoothConnected && !isCharging && !isUnlock && !callsOnly
    val isRingerMode = settings.showRingerMode && inputs.ringerMode != null && !isCharging && !isUnlock && !isBluetooth && !callsOnly

    val isOccupied = isRecording || isNotification || isMedia || isProgress || isCharging || isUnlock ||
        isBluetooth || isFlashlight || isRingerMode

    // Dual: two or more activities share the island, unless a glance covers them
    val activeCount = (if (isRecording) 1 else 0) +
        (if (isNotification) 1 else 0) +
        (if (isMedia) 1 else 0) +
        (if (isProgress) 1 else 0) +
        (if (isFlashlight) 1 else 0)
    val isDual = !isCharging && !isUnlock && !isBluetooth && !isRingerMode && activeCount >= 2

    // A2.2: the tiered arbiter ranks what is visible (ringing calls and alarms, then live
    // activities, then the drag order, then messages); IslandFlags.tieredArbiter = false
    // restores the old walk over the drag order
    // A2.4: a tap on "+N" rotates which waiting activity is in the bubble
    val arbitration = if (com.droidbubble.app.island.IslandFlags.tieredArbiter) {
        arbitrateSlots(
            inputs, settings,
            VisibleSlots(notification = isNotification, progress = isProgress, media = isMedia, recording = isRecording, flashlight = isFlashlight),
        ).rotated(inputs.secondaryRotation)
    } else null
    val ordered = arbitration?.priorities()
        ?: legacyOrder(inputs, settings, isNotification, isMedia, isProgress, isRecording, isFlashlight)
    val overflowCount = if (isDual) arbitration?.overflow?.size ?: 0 else 0
    // A2.4: "+N" opens the island on the waiting activities' cards (the first two)
    val overflow = arbitration?.overflow.orEmpty()
    val overflowOpen = inputs.isExpanded && inputs.overflowExpanded && overflow.isNotEmpty()
    val basePrimary: IslandPriority =
        if (overflowOpen) overflow[0].legacyPriority else ordered.firstOrNull() ?: IslandPriority.IDLE
    val baseSecondary: IslandPriority? = when {
        overflowOpen -> overflow.getOrNull(1)?.legacyPriority
        !isDual -> null
        ordered.size >= 2 -> {
            if (inputs.isPopIn && isNotification && basePrimary != IslandPriority.POP_NOTIFICATION) {
                IslandPriority.POP_NOTIFICATION
            } else {
                ordered[1]
            }
        }
        else -> null
    }
    return finishScene(inputs, settings, basePrimary, baseSecondary, isDual, activeCount, isOccupied, isRecording, isProgress,
        isNotification, isMedia, isFlashlight, isCharging, isUnlock, isBluetooth, isRingerMode, overflowCount)
}

/** The order before A2.2: settings.featurePriorities, with calls and priority apps first. */
private fun legacyOrder(
    inputs: IslandInputs, settings: IslandSettings,
    isNotification: Boolean, isMedia: Boolean, isProgress: Boolean, isRecording: Boolean, isFlashlight: Boolean,
): List<IslandPriority> {
    val currentNotif = inputs.notification
    return buildList {
        if (isNotification && (currentNotif?.isCall == true || currentNotif?.packageName in settings.priorityApps)) {
            add(IslandPriority.POP_NOTIFICATION)
        }
        for (featureKey in settings.featurePriorities) {
            when (featureKey) {
                "MEDIA" -> if (isMedia) add(IslandPriority.MEDIA)
                "PROGRESS" -> if (isProgress) add(IslandPriority.PROGRESS)
                "RECORDING" -> if (isRecording) add(IslandPriority.SCREEN_RECORDING)
                "NOTIFICATION" -> if (isNotification && IslandPriority.POP_NOTIFICATION !in this) add(IslandPriority.POP_NOTIFICATION)
                "FLASHLIGHT" -> if (isFlashlight) add(IslandPriority.FLASHLIGHT)
            }
        }
        if (isFlashlight && "FLASHLIGHT" !in settings.featurePriorities) {
            add(IslandPriority.FLASHLIGHT)
        }
    }
}

private fun finishScene(
    inputs: IslandInputs, settings: IslandSettings,
    basePrimary: IslandPriority, baseSecondary: IslandPriority?,
    isDual: Boolean, activeCount: Int, isOccupied: Boolean,
    isRecording: Boolean, isProgress: Boolean, isNotification: Boolean, isMedia: Boolean, isFlashlight: Boolean,
    isCharging: Boolean, isUnlock: Boolean, isBluetooth: Boolean, isRingerMode: Boolean,
    overflowCount: Int = 0,
): IslandScene {

    val isFlashlightSolo = inputs.flashlightSolo && isFlashlight
    val primary = if (isFlashlightSolo) IslandPriority.FLASHLIGHT else basePrimary
    val secondary = if (isFlashlightSolo) null else baseSecondary

    val alert = when {
        isCharging -> SystemAlert.CHARGING
        isUnlock -> SystemAlert.UNLOCK
        isBluetooth -> SystemAlert.CONNECTION
        isRingerMode -> SystemAlert.RINGER
        else -> null
    }
    val showSecondaryCard = alert == null && activeCount >= 2 && secondary != null

    // Derived only: the same order the view picks the pill's width in
    val mode = when {
        inputs.isExpanded && alert == null -> IslandMode.EXPANDED
        alert != null -> IslandMode.SYSTEM_ALERT
        inputs.userHidden -> IslandMode.IDLE
        !isOccupied && !settings.alwaysShowPill -> IslandMode.IDLE
        inputs.userMinimized -> IslandMode.MINIMAL
        !isOccupied -> IslandMode.IDLE_PILL
        isDual -> IslandMode.DUAL
        else -> IslandMode.COMPACT
    }

    return IslandScene(
        mode = mode,
        primary = primary,
        secondary = secondary,
        alert = alert,
        visible = VisibleActivities(
            isRecording = isRecording,
            isProgress = isProgress,
            isNotification = isNotification,
            isMedia = isMedia,
            isFlashlight = isFlashlight,
            isCharging = isCharging,
            isUnlock = isUnlock,
            isBluetooth = isBluetooth,
            isRingerMode = isRingerMode,
        ),
        activeCount = activeCount,
        isDual = isDual,
        isOccupied = isOccupied,
        showSecondaryCard = showSecondaryCard,
        wantsTouch = inputs.isExpanded || (isOccupied && !inputs.userHidden),
        isExpanded = inputs.isExpanded,
        userHidden = inputs.userHidden,
        userMinimized = inputs.userMinimized,
        overflowCount = if (settings.showOverflowCounter && alert == null && !isFlashlightSolo) overflowCount else 0,
    )
}
