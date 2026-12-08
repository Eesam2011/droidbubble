package com.droidbubble.app.service

import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import com.droidbubble.app.island.layout.withCalibration
import com.droidbubble.app.island.layout.effective
import com.droidbubble.app.island.layout.LocalCameraZone
import android.app.KeyguardManager
import android.media.AudioManager
import com.droidbubble.app.island.IslandStateManager.RingerMode
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.util.Log
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import kotlin.math.roundToInt
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.droidbubble.app.MainActivity
import com.droidbubble.app.R
import com.droidbubble.app.data.SettingsRepository
import com.droidbubble.app.island.IslandOverlayRoot
import com.droidbubble.app.service.window.EnvelopeWindow
import com.droidbubble.app.service.window.OutsideTapCollapser
import com.droidbubble.app.service.window.OverlayWindowController
import com.droidbubble.app.service.window.ShrinkOnSettle
import com.droidbubble.app.service.window.WindowState
import com.droidbubble.app.island.IslandStateManager
import com.droidbubble.app.island.scene.IslandEnv
import com.droidbubble.app.island.scene.IslandSceneHolder
import com.droidbubble.app.island.scene.IslandMode
import com.droidbubble.app.island.scene.IslandScene
import com.droidbubble.app.island.scene.IslandTargets
import com.droidbubble.app.island.scene.deriveIslandScene
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.model.KeylineMode
import com.droidbubble.app.model.ScreenRecordingState
import com.droidbubble.app.island.layout.Keyline
import kotlinx.coroutines.flow.flowOf
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import com.droidbubble.app.util.traced


class IslandOverlayService : Service() {

    companion object {
        // v3: a visible (low, silent) channel. ColorOS kills apps on a recents swipe unless they
        // have a visible ongoing notification, and it treats a MIN channel as hidden.
        const val CHANNEL_ID = "droidbubble_service_v4"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.droidbubble.app.START_OVERLAY"
        const val ACTION_STOP = "com.droidbubble.app.STOP_OVERLAY"
        /** B11.3: the "Resume" action of the safe-mode notification. */
        const val ACTION_SAFE_MODE_RESUME = "com.droidbubble.app.SAFE_MODE_RESUME"
        /** C4.2: the notification's "Pause for 1 hour" and "Resume" actions (explicit PendingIntents, service not exported). */
        const val ACTION_PAUSE = "com.droidbubble.app.PAUSE_ISLAND"
        const val ACTION_RESUME = "com.droidbubble.app.RESUME_ISLAND"
        private const val REQUEST_PAUSE = 2
        private const val REQUEST_RESUME = 3
        const val CHANNEL_UPDATES_ID = "droidbubble_app_updates"
        const val UPDATE_NOTIFICATION_ID = 2002

        private var serviceInstance: IslandOverlayService? = null

        /**
         * Tests only: the settings the service reads instead of the DataStore. The DataStore delegate
         * is a process singleton bound to the first test's files dir, so service tests can't use it.
         */
        @androidx.annotation.VisibleForTesting
        @JvmField
        var settingsFlowForTest: kotlinx.coroutines.flow.Flow<IslandSettings>? = null

        fun onAccessibilityServiceChanged(accessibilityService: IslandAccessibilityService?) {
            serviceInstance?.handleAccessibilityServiceChanged(accessibilityService)
        }

        fun start(context: Context) {
            val intent = Intent(context, IslandOverlayService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, IslandOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    // Lazy: tests that supply settingsFlowForTest never open the process-wide DataStore
    private val settingsRepository by lazy { SettingsRepository(this) }
    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null
    // C3.8: the window's root; it holds composeView and watches TalkBack focus inside it
    private var islandFrame: IslandA11yFrame? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val lifecycleOwner = CustomLifecycleOwner()
    private var currentSettings = IslandSettings()

    /** V1.3: the settings the window is sized from, calibrated to the camera like the island's. */
    private val layoutSettings: IslandSettings
        get() = currentSettings.withCalibration(IslandStateManager.cameraGeometry.value)
    private var spokenAlerts: SpokenAlerts? = null
    private var spokenAlertsJob: kotlinx.coroutines.Job? = null

    private var cameraManager: CameraManager? = null
    private var torchCameraId: String? = null
    private var maxTorchStrengthLevel: Int = 1
    private var torchCallback: CameraManager.TorchCallback? = null

    override fun onBind(intent: Intent?): IBinder? = null

    /** Debug-only test commands (B1.1): registered not exported, and absent from release builds. */
    private var debugReceiver: BroadcastReceiver? = null

    private var lastRingerMode: Int? = null

    // Wi-Fi connected alert: a network callback, since the old CONNECTIVITY_ACTION broadcast
    // is no longer delivered to registered receivers on modern Android
    private var wifiCallback: android.net.ConnectivityManager.NetworkCallback? = null
    private var wifiCallbackRegisteredAt = 0L

    private fun registerWifiCallback() {
        if (wifiCallback != null) return
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return
        val request = android.net.NetworkRequest.Builder()
            .addTransportType(android.net.NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                // Registration immediately reports an already-connected network; that's not a new connection
                if (android.os.SystemClock.elapsedRealtime() - wifiCallbackRegisteredAt < 2000L) return
                if (!currentSettings.showWifi) return
                serviceScope.launch { IslandStateManager.triggerWifiEvent() }
            }
        }
        wifiCallbackRegisteredAt = android.os.SystemClock.elapsedRealtime()
        runCatching {
            cm.registerNetworkCallback(request, callback)
            wifiCallback = callback
        }
    }

    private fun unregisterWifiCallback() {
        val cb = wifiCallback ?: return
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        runCatching { cm?.unregisterNetworkCallback(cb) }
        wifiCallback = null
    }

    // A7.2-A7.8: the new system sources (their receivers and callbacks)
    private val systemSources by lazy { com.droidbubble.app.sources.SystemSources(this) }

    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action in systemSources.extraActions) {
                systemSources.onBroadcast(intent)
                return
            }
            Log.d("IslandOverlayService", "System broadcast received: $action")
            if (action == AudioManager.RINGER_MODE_CHANGED_ACTION || action == "android.media.INTERNAL_RINGER_MODE_CHANGED_ACTION") {
                if (!currentSettings.showRingerMode) return
                val mode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
                val am = context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val currentMode = if (mode != -1) mode else (am?.ringerMode ?: return)
                if (lastRingerMode == currentMode) {
                    return
                }
                lastRingerMode = currentMode
                when (currentMode) {
                    AudioManager.RINGER_MODE_SILENT -> IslandStateManager.triggerRingerModeEvent(RingerMode.SILENT)
                    AudioManager.RINGER_MODE_VIBRATE -> IslandStateManager.triggerRingerModeEvent(RingerMode.VIBRATE)
                    AudioManager.RINGER_MODE_NORMAL -> IslandStateManager.triggerRingerModeEvent(RingerMode.RING)
                }
                return
            }
            if (action == Intent.ACTION_USER_PRESENT) {
                // A5.1: one pure rule for the lock state (LockStateMachine)
                IslandStateManager.setDeviceLocked(
                    com.droidbubble.app.island.activity.privacy.LockStateMachine.next(IslandStateManager.isDeviceLocked.value, com.droidbubble.app.island.activity.privacy.LockStateMachine.Event.USER_PRESENT, null)
                )
                IslandStateManager.triggerUnlockEvent()
                systemSources.onKeyguard(false)
                onBatteryReading()
                return
            }
            if (action == Intent.ACTION_SCREEN_OFF) {
                val km = context?.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                IslandStateManager.setDeviceLocked(
                    com.droidbubble.app.island.activity.privacy.LockStateMachine.next(IslandStateManager.isDeviceLocked.value, com.droidbubble.app.island.activity.privacy.LockStateMachine.Event.SCREEN_OFF, km?.isKeyguardLocked)
                )
                // The lock screen belongs to systemui (ignored), so forget the last app: its
                // notifications arriving while locked must still show
                IslandStateManager.setForegroundPackage(null)
                systemSources.onKeyguard(IslandStateManager.isDeviceLocked.value)
                return
            }
            if (action == Intent.ACTION_SCREEN_ON) {
                val km = context?.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                val locked = com.droidbubble.app.island.activity.privacy.LockStateMachine.next(IslandStateManager.isDeviceLocked.value, com.droidbubble.app.island.activity.privacy.LockStateMachine.Event.SCREEN_ON, km?.isKeyguardLocked)
                IslandStateManager.setDeviceLocked(locked)
                // C4.1: a pause that ran out while the screen was off ends now
                if (settingsReceived) schedulePauseResume(currentSettings)
                if (km != null && !locked) {
                    IslandStateManager.triggerUnlockEvent()
                }
                return
            }
            if (action == android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED) {
                if (!currentSettings.showBluetooth) return
                // A7.3: one glance per device per 10 minutes, ACL and profile events together
                if (systemSources.onBluetoothConnect(intent)) IslandStateManager.triggerBluetoothEvent()
                return
            }
            if (action == "android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED" ||
                action == "android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED" ||
                action == "android.bluetooth.adapter.action.CONNECTION_STATE_CHANGED"
            ) {
                if (!currentSettings.showBluetooth) return
                val state = intent.getIntExtra(android.bluetooth.BluetoothProfile.EXTRA_STATE, -1)
                if (state == android.bluetooth.BluetoothProfile.STATE_CONNECTED) {
                    if (systemSources.onBluetoothConnect(intent)) IslandStateManager.triggerBluetoothEvent()
                    return
                }
            }
            if (action == Intent.ACTION_POWER_CONNECTED || action == "android.os.action.CHARGING") {
                if (!currentSettings.showCharging) return
                val ctx = context ?: return
                val batteryIntent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                val pct = if (level >= 0 && scale > 0) {
                    ((level.toFloat() / scale.toFloat()) * 100).roundToInt().coerceIn(0, 100)
                } else {
                    100
                }
                val wattage = BatteryUtils.getChargingWattage(ctx, batteryIntent)
                IslandStateManager.triggerChargingEvent(pct, wattage)
                // A7.2: a new plug session (charge time left); its glance is the one just shown
                systemSources.onBatteryReading()

                // Poll charging wattage at 400ms, 1000ms, 1700ms, and 2400ms so fast-charging negotiation updates live
                serviceScope.launch {
                    val sampleDelays = longArrayOf(400L, 600L, 700L, 700L)
                    for (waitMs in sampleDelays) {
                        delay(waitMs)
                        if (!IslandStateManager.isChargingActive) break
                        val updated = BatteryUtils.getChargingWattage(this@IslandOverlayService)
                        if (updated != null && updated > 0.0) {
                            IslandStateManager.updateChargingWattage(updated)
                        }
                    }
                }
            }
        }
    }

    private fun initCameraTorch() {
        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
            cameraManager = cm
            for (id in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    torchCameraId = id
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        maxTorchStrengthLevel = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                    }
                    break
                }
            }
            if (torchCameraId == null) {
                for (id in cm.cameraIdList) {
                    val chars = cm.getCameraCharacteristics(id)
                    if (chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) {
                        torchCameraId = id
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            maxTorchStrengthLevel = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                        }
                        break
                    }
                }
            }

            IslandStateManager.onSetFlashlightLevel = { level1to4 ->
                torchCameraId?.let { id ->
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxTorchStrengthLevel > 1) {
                            val scaled = if (maxTorchStrengthLevel == 4) {
                                level1to4
                            } else {
                                ((level1to4 - 1f) / 3f * (maxTorchStrengthLevel - 1) + 1).roundToInt().coerceIn(1, maxTorchStrengthLevel)
                            }
                            cm.turnOnTorchWithStrengthLevel(id, scaled)
                        } else {
                            cm.setTorchMode(id, true)
                        }
                    }
                }
            }

            IslandStateManager.onTurnOffFlashlight = {
                torchCameraId?.let { id ->
                    runCatching {
                        cm.setTorchMode(id, false)
                    }
                }
            }

            val cb = object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    super.onTorchModeChanged(cameraId, enabled)
                    if (torchCameraId == null && enabled) {
                        torchCameraId = cameraId
                    }
                    if (cameraId == torchCameraId || torchCameraId == null) {
                        // Filtered: flash alerts for calls / notifications blink the torch
                        IslandStateManager.onTorchChanged(enabled)
                    }
                }

                override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
                    super.onTorchStrengthLevelChanged(cameraId, newStrengthLevel)
                    if (cameraId == torchCameraId) {
                        val level1to4 = if (maxTorchStrengthLevel <= 1) {
                            1
                        } else if (maxTorchStrengthLevel == 4) {
                            newStrengthLevel.coerceIn(1, 4)
                        } else {
                            ((newStrengthLevel - 1f) / (maxTorchStrengthLevel - 1).toFloat() * 3f + 1).roundToInt().coerceIn(1, 4)
                        }
                        IslandStateManager.updateFlashlightLevel(level1to4)
                    }
                }
            }
            torchCallback = cb
            cm.registerTorchCallback(cb, Handler(Looper.getMainLooper()))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onCreate() {
        super.onCreate()
        DebugCommands.enableStrictMode()
        com.droidbubble.app.util.CrashLog.install(this)
        serviceInstance = this
        // F3.5: island timeouts follow the phone's "Time to take action" accessibility setting
        IslandStateManager.timings = com.droidbubble.app.island.IslandTimings.from(this)
        // D2.2: new message banners peek open, then recede (the "Peek at New Messages" switch,
        // applied with the other settings below); never while TalkBack is on
        getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.let { am ->
            IslandStateManager.touchExplorationOn = am.isTouchExplorationEnabled
            am.addTouchExplorationStateChangeListener { on -> IslandStateManager.touchExplorationOn = on }
        }
        // C3.2: is a screen reader on (not just our own accessibility service)?
        com.droidbubble.app.island.IslandA11y.register(this)
        // B11.3: after a crash loop, pause the activity that was on the island at the crash
        com.droidbubble.app.util.SafeMode.evaluateOnStart(this, System.currentTimeMillis())
        val appContext = applicationContext
        IslandStateManager.safeModeFilter = { info ->
            com.droidbubble.app.util.SafeMode.activePause(appContext, System.currentTimeMillis())
                ?.covers(info.packageName, info.kind.name) == true
        }
        // B8.4: no blocking settings read here. currentSettings keeps its defaults until the first
        // emission of settingsFlow, and the overlay and telemetry wait for it (startSettingsCollector).
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (km != null) {
            IslandStateManager.setDeviceLocked(km.isKeyguardLocked)
        }
        registerLockScreenPolicyObserver()
        IslandStateManager.lockedFallbackText = getString(com.droidbubble.app.R.string.island_locked_new_notification)
        lifecycleOwner.performRestore(null)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        createNotificationChannel()
        clearUpdateNotification()
        initCameraTorch()

        debugReceiver = DebugCommands.register(this)

        // System events (B1.2): sent by the system process, which a not-exported receiver still
        // hears, while other apps can't reach it.
        val systemFilter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction("android.os.action.CHARGING")
            systemSources.extraActions.forEach { addAction(it) }
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction("android.media.INTERNAL_RINGER_MODE_CHANGED_ACTION")
        }
        ContextCompat.registerReceiver(this, powerReceiver, systemFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
        // Bluetooth events come from the Bluetooth app's own UID, not the system's, so a
        // not-exported receiver would drop them. They are protected broadcasts: only the system
        // and the Bluetooth stack can send them, so exporting this filter lets no app in.
        val bluetoothFilter = IntentFilter().apply {
            addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction("android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED")
            addAction("android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED")
            addAction("android.bluetooth.adapter.action.CONNECTION_STATE_CHANGED")
        }
        ContextCompat.registerReceiver(this, powerReceiver, bluetoothFilter, ContextCompat.RECEIVER_EXPORTED)

        registerWifiCallback()
        systemSources.start()
    }

    /** A7.2: a battery reading (plug-in, screen on): the charge time left, and "Charged" once per plug session. */
    private fun onBatteryReading() {
        val glance = systemSources.onBatteryReading()
        if (glance == com.droidbubble.app.sources.BatteryGlance.Charged && currentSettings.showCharging) {
            // The existing charging glance, at 100 %
            IslandStateManager.triggerChargingEvent(100)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_SAFE_MODE_RESUME) {
            com.droidbubble.app.util.SafeMode.resume(this)
        }
        if (intent?.action == ACTION_PAUSE) {
            serviceScope.launch { IslandPause.pauseFor(this@IslandOverlayService) }
        }
        if (intent?.action == ACTION_RESUME) {
            serviceScope.launch { IslandPause.resume(this@IslandOverlayService) }
        }
        if (intent?.action == ACTION_STOP) {
            removeOverlay()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundService()

        if (Settings.canDrawOverlays(this)) {
            // B8.4: the overlay is added by the settings collector once the real settings arrive,
            // so a disabled island or a custom size never shows wrong for a moment
            if (settingsReceived && composeView == null && currentSettings.isEnabled &&
                !currentSettings.isPaused(System.currentTimeMillis())) initOverlay()
            startSettingsCollector()
            // C4.1: delay() stalls in deep sleep, so look at the pause again whenever the service is poked
            if (settingsReceived) schedulePauseResume(currentSettings)
        } else {
            stopSelf()
        }

        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // V1.1: the camera moves with the rotation
        IslandStateManager.setCameraGeometry(CutoutReader.read(this))
        envState.value = currentEnv()
        updateWindowState(IslandStateManager.isExpanded.value)
    }

    private fun startForegroundService() {
        val notification = buildServiceNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildServiceNotification(): android.app.Notification {
        val now = System.currentTimeMillis()
        val pausedUntil = if (currentSettings.isPaused(now)) currentSettings.pausedUntilEpochMs else 0L
        postedPausedUntil = pausedUntil
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_island)
            .setContentTitle(if (pausedUntil > 0L) "Island paused until ${IslandPause.timeText(this, pausedUntil)}" else "Island is on")
            .setContentText("Droidbubble is running")
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
        // C4.2: one tap to pause for an hour, or to end the pause
        if (pausedUntil > 0L) {
            builder.addAction(0, "Resume", PendingIntent.getService(
                this, REQUEST_RESUME,
                Intent(this, IslandOverlayService::class.java).setAction(ACTION_RESUME),
                PendingIntent.FLAG_IMMUTABLE
            ))
        } else {
            builder.addAction(0, "Pause for 1 hour", PendingIntent.getService(
                this, REQUEST_PAUSE,
                Intent(this, IslandOverlayService::class.java).setAction(ACTION_PAUSE),
                PendingIntent.FLAG_IMMUTABLE
            ))
        }
        // B11.3: say what safe mode paused, with a way to undo it at once
        com.droidbubble.app.util.SafeMode.activePause(this, System.currentTimeMillis())?.let { pause ->
            val appName = runCatching {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(pause.pkg, 0)).toString()
            }.getOrDefault(pause.pkg)
            val resume = PendingIntent.getService(
                this, 1,
                Intent(this, IslandOverlayService::class.java).setAction(ACTION_SAFE_MODE_RESUME),
                PendingIntent.FLAG_IMMUTABLE
            )
            builder.setContentTitle("Paused $appName on the island")
                .setContentText("After repeated crashes. It comes back in an hour.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .addAction(0, "Resume", resume)
        }
        return builder.build()
    }

    // F5.1: the window is changed only through the controller, one update per change
    private var windowController: OverlayWindowController? = null

    // The three wishes the window state is built from
    private var windowSize: WindowState = WindowState.Gone
    private var keyboardFocused = false
    private var boosting = false

    /** Sends the window what the size, the keyboard and the refresh boost ask for, in one update. */
    private fun pushWindow() = traced("db.pushWindow") {
        windowController?.apply(
            windowSize.copy(
                focusable = keyboardFocused,
                preferredRefreshRate = if (boosting && maxRefreshRate > 60f) maxRefreshRate else 0f,
            )
        )
    }

    private fun setWindowSize(width: Int, height: Int, touchable: Boolean, watchOutside: Boolean = false) {
        windowSize = WindowState(width, height, touchable, watchOutside = watchOutside)
        pushWindow()
    }

    // F5.4 envelope trial: a tap outside the open card's envelope window collapses it
    private val outsideTapCollapser = OutsideTapCollapser(
        isExpanded = { IslandStateManager.isExpanded.value },
        collapse = {
            composeView?.let { view ->
                com.droidbubble.app.island.IslandHaptics(view, enabled = { currentSettings.hapticsEnabled })
                    .perform(com.droidbubble.app.island.IslandHapticEvent.COLLAPSE)
            }
            IslandStateManager.collapse()
        },
    )

    /** The outside-tap listener exists only while the envelope trial is on; off, the view is as before. */
    private fun syncOutsideTap() {
        islandFrame?.setOnTouchListener(if (currentSettings.envelopeWindowTrial) outsideTapCollapser else null)
    }

    /**
     * F5.4: card rects are relative to the island window, and the blur windows are placed in
     * screen space. The full-screen window starts at the screen's corner; the envelope does not.
     */
    private fun glassPanesOnScreen(panes: List<IslandStateManager.GlassPane>): List<IslandStateManager.GlassPane> {
        if (!currentSettings.envelopeWindowTrial || panes.isEmpty()) return panes
        val view = composeView ?: return panes
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        if (loc[0] == 0 && loc[1] == 0) return panes
        return panes.map { it.copy(left = it.left + loc[0], top = it.top + loc[1]) }
    }



    fun handleAccessibilityServiceChanged(accessibilityService: IslandAccessibilityService?) {
        if (composeView != null) {
            removeOverlay()
            if (Settings.canDrawOverlays(this) && currentSettings.isEnabled &&
                !currentSettings.isPaused(System.currentTimeMillis())) {
                initOverlay()
            }
        }
    }

    // V1.1: foldables and resolution changes move the camera without a configuration change
    private val displayListener = object : android.hardware.display.DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == android.view.Display.DEFAULT_DISPLAY) {
                IslandStateManager.setCameraGeometry(CutoutReader.read(this@IslandOverlayService))
            }
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    private fun initOverlay() {
        if (composeView != null) return
        IslandStateManager.setCameraGeometry(CutoutReader.read(this))
        // V1.3: a new camera reading (rotation, foldable) resizes the window
        cameraWindowJob?.cancel()
        cameraWindowJob = serviceScope.launch {
            IslandStateManager.cameraGeometry.drop(1).collect { updateWindowState(IslandStateManager.isExpanded.value) }
        }
        runCatching {
            getSystemService(android.hardware.display.DisplayManager::class.java)
                ?.registerDisplayListener(displayListener, android.os.Handler(android.os.Looper.getMainLooper()))
        }

        val aService = IslandAccessibilityService.instance
        windowManager = if (aService != null) {
            aService.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        } else {
            getSystemService(Context.WINDOW_SERVICE) as WindowManager
        }

        val density = resources.displayMetrics.density
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

        // F1.4: the first window comes from the same scene as every later one. Not settled: the
        // pill may still be appearing.
        val initialWindow = windowScene(expanded = false)
            .let { compactWindowSpec(it.scene, it.targets, layoutSettings, settled = false) }
            .toWindowPx(density)
        val initialWidth = initialWindow.width
        val initialHeight = initialWindow.height
        val initialFlags = if (initialWindow.touchable) flags else (flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)

        val windowType = if (aService != null) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        layoutParams = WindowManager.LayoutParams(
            initialWidth,
            initialHeight,
            windowType,
            initialFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = 0
            windowAnimations = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Screen-space origin, so card bounds map 1:1 to the liquid glass blur windows
                fitInsetsTypes = 0
                fitInsetsSides = 0
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        windowSize = WindowState(initialWidth, initialHeight, initialWindow.touchable)
        windowController = OverlayWindowController(layoutParams!!, update = { params ->
            islandFrame?.let { frame -> if (frame.parent != null) windowManager?.updateViewLayout(frame, params) }
        })

        val view = ComposeView(aService ?: this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            fitsSystemWindows = false

            setContent {
                val storedSettings by settingsFlow.collectAsState(initial = currentSettings)
                // High contrast: the app's own setting, or Android's "High contrast text"
                // B5.3: followed live, so switching it in Accessibility settings restyles the island at once
                val systemHighContrast by remember { com.droidbubble.app.util.highTextContrastFlow(contentResolver) }
                    .collectAsState(initial = com.droidbubble.app.util.readHighTextContrast(contentResolver))
                val highContrast = storedSettings.highContrast || systemHighContrast
                SideEffect { com.droidbubble.app.island.IslandTokens.highContrast = highContrast }
                // V1.3: the pill's top, height and offset follow the measured camera
                val camera by IslandStateManager.cameraGeometry.collectAsState()
                // V6.1: AUTO's keyline follows the wallpaper (the lock screen's while locked) and night mode
                val autoKeyline = storedSettings.keylineMode == KeylineMode.AUTO
                val darkWallpaper by remember(autoKeyline) {
                    if (autoKeyline) WallpaperTone.darkFlow(this@IslandOverlayService, IslandStateManager.isDeviceLocked)
                    else flowOf(false)
                }.collectAsState(initial = false)
                val night = LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                    Configuration.UI_MODE_NIGHT_YES
                // The view draws the line for ALWAYS only; AUTO and high contrast resolve to it here
                val keylineOn = Keyline.visible(storedSettings.keylineMode, darkWallpaper || night, highContrast)
                // High contrast's colour and 1.5 dp floor come from IslandOutline in the view (V6.2)
                val liveSettings = storedSettings.copy(
                    keylineMode = if (keylineOn) KeylineMode.ALWAYS else KeylineMode.OFF,
                ).withCalibration(camera)
                val cameraZone = storedSettings.effective(camera).cameraZoneDp.dp

                MaterialExpressiveTheme(
                    colorScheme = darkColorScheme(),
                    motionScheme = MotionScheme.expressive()
                ) {
                    // Tabular digits island-wide: timers, speeds and percentages tick without
                    // their width wobbling (only digits are affected; letters stay proportional).
                    // Material's body style adds 0.5sp tracking, which looks loose on the island:
                    // use the font's own spacing instead.
                    // Large text: the island follows the phone's font size setting. C3.10: open cards
                    // up to 2.0x; the pill and bubble cap themselves at 1.3x (IslandFontScale).
                    val systemDensity = LocalDensity.current
                    CompositionLocalProvider(
                        LocalTextStyle provides LocalTextStyle.current.copy(fontFeatureSettings = "tnum", letterSpacing = 0.sp),
                        LocalDensity provides Density(systemDensity.density, com.droidbubble.app.island.IslandFontScale.card(systemDensity.fontScale)),
                        LocalCameraZone provides cameraZone,
                    ) {
                        IslandOverlayRoot(
                            settings = liveSettings
                        )
                        if (com.droidbubble.app.BuildConfig.DEBUG) CameraOutlineDebug(camera)
                    }
                }
            }
        }

        composeView = view
        val frame = IslandA11yFrame(aService ?: this).apply {
            // The window recomposer looks these up from the window's root view, now the frame
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            addView(view, android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
        }
        islandFrame = frame
        syncOutsideTap()

        overlayJobs.forEach { it.cancel() }
        overlayJobs.clear()

        // Liquid glass blur windows go in first so they always stay beneath the island. B8.3: they
        // exist only while "Liquid glass" is on (no windows or URGENT_DISPLAY threads otherwise),
        // and the island window is added once they're on screen instead of blocking for them.
        glassContext = aService ?: this
        glassWindowType = windowType
        glassPaneWindows?.dismiss()
        glassPaneWindows = null
        if (currentSettings.liquidGlassCards) {
            glassPaneWindows = GlassPaneWindows(glassContext!!, windowType).also { panes ->
                panes.create { if (composeView === view && glassPaneWindows === panes) addIslandView(frame) }
            }
        } else {
            addIslandView(frame)
        }

        glassPaneJob?.cancel()
        glassPaneJob = null
        // Card rects go to the blur windows straight from the island's frame (no queue hop); the
        // windows apply them on their own thread, so the island never waits for a pane relayout
        IslandStateManager.glassPaneListener = { panes ->
            glassPaneWindows?.update(if (currentSettings.liquidGlassCards) glassPanesOnScreen(panes) else emptyList())
        }
        glassPaneWindows?.update(
            if (currentSettings.liquidGlassCards) glassPanesOnScreen(IslandStateManager.glassPanes.value) else emptyList()
        )

        // F1.5: one scene flow drives the window. It emits only when what the island shows
        // changes, so media ticks and timer seconds never reach the window.
        val holder = sceneHolder ?: IslandSceneHolder.fromStateManager(serviceScope, settingsState, envState)
            .also { sceneHolder = it }
        overlayJobs += serviceScope.launch {
            holder.scene.collectLatest { scene ->
                if (scene != lastShape) {
                    lastShape = scene
                    boostRefreshRate()
                    startMorphHold()
                }
                updateWindowState(scene.isExpanded)
                // The boost rides on the resize above; if the size didn't change it goes alone
                pushWindow()
            }
        }


        // F5.4 envelope trial: a card's measured height changed (new text, the reply field)
        overlayJobs += serviceScope.launch {
            IslandStateManager.measuredCardHeights.collect {
                if (currentSettings.envelopeWindowTrial && IslandStateManager.isExpanded.value) updateWindowState(true)
            }
        }

        // Listen for keyboard focus state to enable soft keyboard for inline replies
        overlayJobs += serviceScope.launch {
            IslandStateManager.isKeyboardFocused.collectLatest { focused ->
                keyboardFocused = focused
                pushWindow()
            }
        }

        startSettingsCollector()
    }

    /**
     * Listens for settings changes. Started once per service: it adds and removes the overlay
     * itself, so it must survive removeOverlay() and not be duplicated. The first emission is the
     * real settings (B8.4): it starts telemetry and adds the overlay.
     */
    private var calibrationJob: Job? = null
    private var cameraWindowJob: Job? = null

    /**
     * V1.2: the first time a usable camera and unmigrated settings meet, store the calibration
     * migration (fresh installs centre on the lens; upgrades keep their pill exactly where it is).
     */
    private fun startCalibrationMigration() {
        if (calibrationJob != null || settingsFlowForTest != null) return
        calibrationJob = serviceScope.launch {
            kotlinx.coroutines.flow.combine(settingsFlow, IslandStateManager.cameraGeometry) { s, cam -> s to cam }
                .first { (s, cam) -> s.calibrationMigrated || com.droidbubble.app.island.layout.Calibration.applies(cam) }
                .let { (s, cam) ->
                    if (!s.calibrationMigrated) {
                        val stored = settingsRepository.hasStoredDimensions()
                        settingsRepository.updateSettings { com.droidbubble.app.island.layout.Calibration.migrate(it, cam, stored) }
                    }
                }
        }
    }

    private fun startSettingsCollector() {
        startCalibrationMigration()
        if (settingsJob == null) settingsJob = serviceScope.launch {
            settingsFlow.collectLatest { settings ->
                currentSettings = settings
                settingsState.value = settings
                updateSpokenAlerts(settings.spokenAlerts)
                settingsReceived = true
                IslandStateManager.dismissMediaOnPause = settings.dismissMediaOnPause
                IslandStateManager.autoDismissNotifications = settings.autoDismissNotifications
                IslandStateManager.peekBanners = settings.peekNewMessages
                val now = System.currentTimeMillis()
                schedulePauseResume(settings)
                repostNotificationIfPauseChanged(now)
                if (!settings.isEnabled || settings.isPaused(now)) {
                    removeOverlay()
                } else if (composeView == null) {
                    initOverlay()
                } else {
                    syncGlassPanes(settings.liquidGlassCards)
                    syncOutsideTap()
                    updateWindowState(IslandStateManager.isExpanded.value)
                }
            }
        }
    }

    private var pauseResumeJob: kotlinx.coroutines.Job? = null
    /** The pause end the posted notification shows; 0 = it says "Island is on". */
    private var postedPausedUntil = 0L

    /**
     * C4.1: ends the pause when its time comes, or at once if it already has. Called on every settings
     * change, on screen-on and on start, because delay() doesn't tick in deep sleep.
     */
    private fun schedulePauseResume(settings: IslandSettings) {
        pauseResumeJob?.cancel()
        pauseResumeJob = null
        val until = settings.pausedUntilEpochMs
        if (until <= 0L) return
        pauseResumeJob = serviceScope.launch {
            val wait = until - System.currentTimeMillis()
            if (wait > 0L) delay(wait)
            IslandPause.resume(this@IslandOverlayService)
        }
    }

    /** C4.2: the notification follows the pause (title and action). */
    private fun repostNotificationIfPauseChanged(now: Long) {
        val effective = if (currentSettings.isPaused(now)) currentSettings.pausedUntilEpochMs else 0L
        if (effective == postedPausedUntil) return
        runCatching {
            getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, buildServiceNotification())
        }
    }

    private var isCollapsing = false
    private val overlayJobs = mutableListOf<kotlinx.coroutines.Job>()
    private var settingsJob: kotlinx.coroutines.Job? = null
    private var settingsReceived = false

    @androidx.annotation.VisibleForTesting
    internal val overlayViewForTest: View? get() = composeView
    private var lastShape: IslandScene? = null
    private var sceneHolder: IslandSceneHolder? = null
    private val settingsState = kotlinx.coroutines.flow.MutableStateFlow(IslandSettings())
    private val envState by lazy { kotlinx.coroutines.flow.MutableStateFlow(currentEnv()) }

    private fun currentEnv(): IslandEnv {
        val config = resources.configuration
        return IslandEnv(
            isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE,
            screenWidthDp = config.screenWidthDp,
            // The same clamp the overlay content applies to the font scale (C3.10)
            fontScale = com.droidbubble.app.island.IslandFontScale.card(config.fontScale),
        )
    }
    private val settingsFlow: kotlinx.coroutines.flow.Flow<IslandSettings>
        get() = settingsFlowForTest ?: settingsRepository.settingsFlow

    private var glassPaneWindows: GlassPaneWindows? = null
    private var glassContext: Context? = null
    private var glassWindowType: Int = 0

    @androidx.annotation.VisibleForTesting
    internal val glassPanesForTest: GlassPaneWindows? get() = glassPaneWindows

    private fun addIslandView(view: View) {
        if (view.parent != null) return
        try {
            windowManager?.addView(view, layoutParams)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        registerScreenRecordingCallback()
    }

    // ---- A7.9: Android 15's screen-recording callback ----

    private var screenRecordingCallback: java.util.function.Consumer<Int>? = null
    private var callbackRecordingJob: kotlinx.coroutines.Job? = null

    private fun registerScreenRecordingCallback() {
        if (!com.droidbubble.app.island.IslandFlags.screenRecordingCallback) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM || screenRecordingCallback != null) return
        val wm = windowManager ?: return
        val callback = java.util.function.Consumer<Int> { state ->
            onScreenRecordingState(state == WindowManager.SCREEN_RECORDING_STATE_VISIBLE)
        }
        runCatching {
            val initial = wm.addScreenRecordingCallback(mainExecutor, callback)
            screenRecordingCallback = callback
            onScreenRecordingState(initial == WindowManager.SCREEN_RECORDING_STATE_VISIBLE)
        }.onFailure { com.droidbubble.app.util.CrashLog.breadcrumb("sources", "screen recording callback: ${it.javaClass.simpleName}") }
    }

    private fun unregisterScreenRecordingCallback() {
        val cb = screenRecordingCallback ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) runCatching { windowManager?.removeScreenRecordingCallback(cb) }
        screenRecordingCallback = null
    }

    private fun onScreenRecordingState(visible: Boolean) {
        val current = IslandStateManager.screenRecordingState.value
        // The notification path owns a recording it found (it has the stop button)
        val notificationRecording = current.isRecording && callbackRecordingJob == null
        val decision = com.droidbubble.app.sources.ScreenRecordingDetector.merge(visible, notificationRecording)
        if (decision.fromCallback && callbackRecordingJob == null) {
            val start = android.os.SystemClock.elapsedRealtime()
            callbackRecordingJob = serviceScope.launch {
                while (true) {
                    val seconds = (android.os.SystemClock.elapsedRealtime() - start) / 1000L
                    IslandStateManager.updateRecordingState(ScreenRecordingState(isRecording = true, durationSeconds = seconds))
                    kotlinx.coroutines.delay(1000L)
                }
            }
        } else if (!decision.recording || !decision.fromCallback) {
            if (callbackRecordingJob != null) {
                callbackRecordingJob?.cancel()
                callbackRecordingJob = null
                if (!visible) IslandStateManager.updateRecordingState(ScreenRecordingState(isRecording = false))
            }
        }
    }

    /**
     * B8.3: "Liquid glass" switched while the island is up. On: add the panes, then re-add the
     * island so it sits above them. Off: remove the panes and their threads.
     */
    private fun syncGlassPanes(on: Boolean) {
        val view = composeView ?: return
        val frame = islandFrame ?: return
        if (on && glassPaneWindows == null) {
            val context = glassContext ?: return
            glassPaneWindows = GlassPaneWindows(context, glassWindowType).also { panes ->
                panes.create {
                    if (composeView !== view || glassPaneWindows !== panes) return@create
                    if (frame.parent != null) runCatching { windowManager?.removeViewImmediate(frame) }
                    addIslandView(frame)
                    panes.update(glassPanesOnScreen(IslandStateManager.glassPanes.value))
                }
            }
        } else if (!on && glassPaneWindows != null) {
            glassPaneWindows?.dismiss()
            glassPaneWindows = null
            IslandStateManager.setGlassBlurAvailable(false)
        }
    }
    private var glassPaneJob: kotlinx.coroutines.Job? = null
    private var collapseJob: kotlinx.coroutines.Job? = null

    // Ask for the display's top refresh rate only while the island animates. Between animations
    // the system is free to drop to its low idle rate, so the extra smoothness costs no battery.
    private var refreshBoostJob: kotlinx.coroutines.Job? = null
    private val maxRefreshRate: Float by lazy {
        runCatching {
            val dm = getSystemService(Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager
            val display = dm?.getDisplay(android.view.Display.DEFAULT_DISPLAY)
            val current = display?.mode
            display?.supportedModes
                ?.filter { current == null || (it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight) }
                ?.maxOfOrNull { it.refreshRate } ?: 0f
        }.getOrDefault(0f)
    }

    /**
     * Asks for the display's top refresh rate while the island animates. It only marks the wish:
     * the window update that follows (the resize) carries it, so a shape change is one update.
     */
    private fun boostRefreshRate() {
        if (maxRefreshRate <= 60f) return
        boosting = true
        refreshBoostJob?.cancel()
        refreshBoostJob = serviceScope.launch {
            // Long enough for the slowest spring at the lowest animation-speed setting
            delay((1200L / currentSettings.animationSpeed.coerceIn(0.5f, 2f)).toLong())
            boosting = false
            pushWindow()
        }
    }
    private var wasExpanded = false

    private class WindowScene(val scene: IslandScene, val targets: IslandTargets)

    /** The scene the view is drawing and its targets, derived from the current state and settings (F1.4). */
    private fun windowScene(expanded: Boolean): WindowScene {
        val env = currentEnv()
        val scene = deriveIslandScene(IslandStateManager.snapshotInputs().copy(isExpanded = expanded), layoutSettings, env)
        return WindowScene(scene, windowTargets(scene, layoutSettings, env))
    }

    private fun windowSpec(ws: WindowScene): WindowSpec =
        compactWindowSpec(ws.scene, ws.targets, layoutSettings, settled = android.os.SystemClock.uptimeMillis() >= morphUntilMs)

    // B2.2: until this time the compact window keeps the wide envelope (a shape change animates)
    private var morphUntilMs = 0L
    private var settleJob: kotlinx.coroutines.Job? = null

    /** A shape change: wide envelope now, then tighten once the island has settled. */
    private fun startMorphHold() {
        val hold = morphHoldMs(currentSettings.animationSpeed)
        morphUntilMs = android.os.SystemClock.uptimeMillis() + hold
        settleJob?.cancel()
        settleJob = serviceScope.launch {
            kotlinx.coroutines.delay(hold + 16)
            updateWindowState(IslandStateManager.isExpanded.value)
        }
    }

    private var lastLoggedSpec: WindowSpec? = null

    private fun WindowSpec.toWindowState(density: Float): WindowState =
        toWindowPx(density).let { WindowState(it.width, it.height, it.touchable) }

    private fun updateWindowState(expanded: Boolean) {
        if (composeView == null || layoutParams == null) return
        val density = resources.displayMetrics.density

        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (km != null) {
            IslandStateManager.setDeviceLocked(km.isKeyguardLocked)
        }
        val ws = windowScene(expanded)
        val spec = windowSpec(ws)
        if (spec != lastLoggedSpec) {
            lastLoggedSpec = spec
            com.droidbubble.app.util.CrashLog.breadcrumb("window", "spec=$spec")
        }

        if (ws.scene.mode == IslandMode.OFF) {
            collapseJob?.cancel()
            isCollapsing = false
            setWindowSize(1, 1, touchable = false)
            return
        }

        if (expanded) {
            collapseJob?.cancel()
            isCollapsing = false
            wasExpanded = true
            val envelope = if (currentSettings.envelopeWindowTrial) {
                EnvelopeWindow.envelopeFor(ws.scene, layoutSettings, currentEnv(), IslandStateManager.measuredCardHeights.value)
            } else null
            if (envelope != null) {
                // F5.4 trial: an envelope around the cards; a tap outside arrives as ACTION_OUTSIDE.
                // While open it only grows, so a card getting shorter is never clipped.
                val px = envelope.toWindowPx(density)
                val open = windowSize.watchOutside
                setWindowSize(
                    if (open) EnvelopeWindow.grownOnly(windowSize.width, px.width) else px.width,
                    if (open) EnvelopeWindow.grownOnly(windowSize.height, px.height) else px.height,
                    touchable = true,
                    watchOutside = true,
                )
            } else {
                // Full screen touch area to allow tapping outside to dismiss
                setWindowSize(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, touchable = true)
            }
        } else {
            val isOccupied = ws.scene.isOccupied

            fun applyCompactBounds() {
                collapseJob?.cancel()
                val target = spec.toWindowState(density)
                if (!ShrinkOnSettle.isShrink(windowSize, target)) {
                    setWindowSize(target.width, target.height, target.touchable)
                    return
                }
                // F5.3: a smaller window waits until the shape has settled (hide, minimise, idle,
                // a glance ending), so the shrink is drawn in full. Touchability changes at once:
                // nothing hidden may keep catching taps (B2).
                setWindowSize(windowSize.width, windowSize.height, target.touchable)
                val expect = ws.scene.mode
                collapseJob = serviceScope.launch {
                    ShrinkOnSettle.awaitSettled(IslandStateManager.settledShape, expect)
                    // Recompute from the state now: something may have arrived while it settled
                    if (IslandStateManager.isExpanded.value) return@launch
                    val now = windowSpec(windowScene(expanded = false)).toWindowState(density)
                    setWindowSize(now.width, now.height, now.touchable)
                }
            }

            if (ws.scene.hasAlert) {
                isCollapsing = false
                collapseJob?.cancel()
            } else if (isCollapsing) {
                return
            }

            if (wasExpanded) {
                wasExpanded = false
                isCollapsing = true
                // Keep MATCH_PARENT until the island reports the collapse animation has finished
                // (it scales with the animation-speed setting); the timeout is only a safety net.
                collapseJob = serviceScope.launch {
                    kotlinx.coroutines.withTimeoutOrNull(1500L) { IslandStateManager.collapseSettled.first { it } }
                    isCollapsing = false
                    // Recompute from the state NOW (a notification may have arrived or a card ended
                    // during the collapse), not from what was captured when the collapse began
                    if (!IslandStateManager.isExpanded.value) {
                        updateWindowState(false)
                    }
                }
            } else {
                applyCompactBounds()
            }
        }
    }

    private fun removeOverlay() {
        overlayJobs.forEach { it.cancel() }
        overlayJobs.clear()
        collapseJob?.cancel()
        refreshBoostJob?.cancel()
        boosting = false
        windowController = null
        isCollapsing = false
        wasExpanded = false
        lastShape = null
        glassPaneJob?.cancel()
        glassPaneJob = null
        IslandStateManager.glassPaneListener = null
        glassPaneWindows?.dismiss()
        glassPaneWindows = null
        islandFrame?.let { frame ->
            try {
                windowManager?.removeView(frame)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        islandFrame = null
        composeView = null
    }

    /** Spoken alerts (Accessibility setting): speech engine and listener exist only while it's on. */
    private fun updateSpokenAlerts(enabled: Boolean) {
        if (enabled) {
            val alerts = spokenAlerts ?: SpokenAlerts(this).also { spokenAlerts = it }
            alerts.setEnabled(true)
            if (spokenAlertsJob == null) spokenAlertsJob = serviceScope.launch {
                // A5.2: speak only what the island may show while locked
                IslandStateManager.activeNotification.collect { alerts.onNotification(IslandStateManager.displayed(it)) }
            }
        } else {
            spokenAlertsJob?.cancel()
            spokenAlertsJob = null
            spokenAlerts?.shutdown()
            spokenAlerts = null
        }
    }

    // A5.1: the phone's lock-screen notification settings ("show notifications", "sensitive
    // content"), hidden Settings.Secure keys [M], kept current by an observer
    private var lockPolicyObserver: android.database.ContentObserver? = null

    private fun readLockScreenPolicy() {
        val policy = com.droidbubble.app.island.activity.privacy.LockScreenPolicyHolder.read { key ->
            runCatching { android.provider.Settings.Secure.getInt(contentResolver, key) }.getOrNull()
        }
        com.droidbubble.app.island.activity.privacy.LockScreenPolicyHolder.set(policy)
    }

    private fun registerLockScreenPolicyObserver() {
        readLockScreenPolicy()
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = readLockScreenPolicy()
        }
        runCatching {
            for (key in listOf(
                com.droidbubble.app.island.activity.privacy.LockScreenPolicyHolder.KEY_SHOW,
                com.droidbubble.app.island.activity.privacy.LockScreenPolicyHolder.KEY_PRIVATE,
            )) {
                contentResolver.registerContentObserver(android.provider.Settings.Secure.getUriFor(key), false, observer)
            }
            lockPolicyObserver = observer
        }
    }

    override fun onDestroy() {
        lockPolicyObserver?.let { runCatching { contentResolver.unregisterContentObserver(it) } }
        lockPolicyObserver = null
        systemSources.stop()
        unregisterScreenRecordingCallback()
        callbackRecordingJob?.cancel()
        super.onDestroy()
        runCatching { getSystemService(android.hardware.display.DisplayManager::class.java)?.unregisterDisplayListener(displayListener) }
        com.droidbubble.app.island.IslandA11y.unregister()
        spokenAlertsJob?.cancel()
        spokenAlertsJob = null
        spokenAlerts?.shutdown()
        spokenAlerts = null
        if (serviceInstance === this) {
            serviceInstance = null
        }
        DebugCommands.unregister(this, debugReceiver)
        debugReceiver = null
        unregisterWifiCallback()
        runCatching { unregisterReceiver(powerReceiver) }
        torchCallback?.let { cb ->
            runCatching { cameraManager?.unregisterTorchCallback(cb) }
        }
        torchCallback = null
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        removeOverlay()
        serviceScope.cancel()
    }


    // No update notification: updates are checked from the app's own screen. This clears the one
    // older builds posted, along with its channel.
    private fun clearUpdateNotification() {
        val notificationManager = getSystemService(NotificationManager::class.java) ?: return
        notificationManager.cancel(UPDATE_NOTIFICATION_ID)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { notificationManager.deleteNotificationChannel(CHANNEL_UPDATES_ID) }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            runCatching {
                manager?.deleteNotificationChannel("droidbubble_overlay_channel")
                manager?.deleteNotificationChannel("droidbubble_overlay_service")
                manager?.deleteNotificationChannel("droidbubble_silent_service_v2")
                manager?.deleteNotificationChannel("droidbubble_service_v3")
            }
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Droidbubble Service",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                setSound(null, null)
                description = "Keeps the Droidbubble island running"
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_SECRET
            }
            manager?.createNotificationChannel(channel)
        }
    }
}

// Custom LifecycleOwner for Compose in WindowManager Service
class CustomLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    fun handleLifecycleEvent(event: Lifecycle.Event) {
        lifecycleRegistry.handleLifecycleEvent(event)
    }

    fun performRestore(savedState: Bundle?) {
        savedStateRegistryController.performRestore(savedState)
    }
}
