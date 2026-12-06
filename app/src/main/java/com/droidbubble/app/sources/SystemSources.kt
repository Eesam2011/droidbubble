package com.droidbubble.app.sources

import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.droidbubble.app.island.IslandFlags
import com.droidbubble.app.util.CrashLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A7.2-A7.8: what the new system sources know, for the glances and the privacy pill to draw
 * once the owner approves their looks. Main thread.
 */
object SystemSignals {
    /** A connected Bluetooth device, for the connect glance (A7.3, A7.4). */
    data class BtDevice(val address: String?, val name: String?, val type: BtDeviceType, val battery: Int?)

    internal val _lowBattery = MutableStateFlow<BatteryGlance.Low?>(null)
    val lowBattery: StateFlow<BatteryGlance.Low?> = _lowBattery.asStateFlow()

    internal val _chargeEta = MutableStateFlow<ChargeEta?>(null)
    val chargeEta: StateFlow<ChargeEta?> = _chargeEta.asStateFlow()

    internal val _btDevice = MutableStateFlow<BtDevice?>(null)
    val btDevice: StateFlow<BtDevice?> = _btDevice.asStateFlow()

    internal val _btLow = MutableStateFlow<BtLowBattery?>(null)
    val btLow: StateFlow<BtLowBattery?> = _btLow.asStateFlow()

    internal val _vpnOn = MutableStateFlow(false)
    val vpnOn: StateFlow<Boolean> = _vpnOn.asStateFlow()

    /** A7.6: published for C4's DND awareness too. */
    internal val _dnd = MutableStateFlow<DndLevel?>(null)
    val dnd: StateFlow<DndLevel?> = _dnd.asStateFlow()

    internal val _micInUse = MutableStateFlow(false)
    val micInUse: StateFlow<Boolean> = _micInUse.asStateFlow()

    internal val _cameraInUse = MutableStateFlow(false)
    val cameraInUse: StateFlow<Boolean> = _cameraInUse.asStateFlow()

    /** A7.6: the listener's interruption filter (NotificationListenerService). */
    val dndRules = DndRules()

    fun onInterruptionFilter(filter: Int) {
        val glance = dndRules.onFilter(filter)
        _dnd.value = dndRules.current
        if (glance != null) CrashLog.breadcrumb("sources", "dnd ${glance.name}")
    }
}

/**
 * A7.2-A7.5, A7.8: the receivers and callbacks of the new system sources, owned by the overlay
 * service. The Bluetooth de-duplication and cooldown (A7.3) always apply: they only stop repeated
 * glances. Everything else registers only while IslandFlags.systemSources is on, because nothing
 * draws it until the owner approves the glances' looks.
 */
class SystemSources(private val context: Context) {

    private val battery = BatteryGlanceRules()
    private val btGlances = BluetoothGlanceRules()
    private val btBattery = BtBatteryRules()
    private val vpn = VpnRules()
    private val camera = CameraPrivacyRules()
    private val handler = Handler(Looper.getMainLooper())

    private var vpnCallback: android.net.ConnectivityManager.NetworkCallback? = null
    private var recordingCallback: android.media.AudioManager.AudioRecordingCallback? = null
    private var cameraCallback: android.hardware.camera2.CameraManager.AvailabilityCallback? = null

    /** The extra broadcasts the power receiver should listen to (runtime-registered only). */
    val extraActions = listOf(
        Intent.ACTION_BATTERY_LOW, Intent.ACTION_BATTERY_OKAY, Intent.ACTION_POWER_DISCONNECTED,
        ACTION_BT_BATTERY_LEVEL_CHANGED,
    )

    fun start() {
        if (!IslandFlags.systemSources) return
        registerVpn()
        registerPrivacy()
    }

    fun stop() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        vpnCallback?.let { cb -> runCatching { cm?.unregisterNetworkCallback(cb) } }
        vpnCallback = null
        vpn.onUnregistered()
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
        recordingCallback?.let { cb -> runCatching { am?.unregisterAudioRecordingCallback(cb) } }
        recordingCallback = null
        val cam = context.getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager
        cameraCallback?.let { cb -> runCatching { cam?.unregisterAvailabilityCallback(cb) } }
        cameraCallback = null
        handler.removeCallbacksAndMessages(null)
    }

    /** A7.3: a Bluetooth connect event. True when it deserves the connect glance (not a repeat). */
    fun onBluetoothConnect(intent: Intent): Boolean {
        val device = bluetoothDevice(intent)
        val address = runCatching { device?.address }.getOrNull()
        val show = btGlances.onConnectEvent(address, SystemClock.elapsedRealtime())
        if (show && IslandFlags.systemSources && device != null) {
            val name = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) device.alias ?: device.name else device.name
            }.getOrNull()
            val cls = runCatching { device.bluetoothClass }.getOrNull()
            val type = BluetoothClassMapping.classify(cls?.majorDeviceClass ?: 0, cls?.deviceClass ?: 0)
            val level = runCatching {
                (BluetoothDevice::class.java.getMethod("getBatteryLevel").invoke(device) as? Int)
            }.getOrNull()?.takeIf { btBattery.isKnown(it) }
            SystemSignals._btDevice.value = SystemSignals.BtDevice(address, name, type, level)
        }
        return show
    }

    /** A7.2, A7.4: the extra power and battery broadcasts. */
    fun onBroadcast(intent: Intent) {
        if (!IslandFlags.systemSources) return
        when (intent.action) {
            Intent.ACTION_BATTERY_LOW -> SystemSignals._lowBattery.value = battery.onLowBroadcast(level()) as? BatteryGlance.Low
            Intent.ACTION_BATTERY_OKAY -> {
                battery.onOkayBroadcast()
                SystemSignals._lowBattery.value = null
            }
            Intent.ACTION_POWER_DISCONNECTED -> {
                battery.onPowerDisconnected()
                SystemSignals._chargeEta.value = null
            }
            ACTION_BT_BATTERY_LEVEL_CHANGED -> {
                val level = intent.getIntExtra(EXTRA_BT_BATTERY_LEVEL, -1)
                val address = runCatching { bluetoothDevice(intent)?.address }.getOrNull()
                SystemSignals._btLow.value = btBattery.onBatteryLevel(address, level)
            }
        }
    }

    /**
     * A7.2: a reading at plug-in and at screen on (no continuous BATTERY_CHANGED receiver): the
     * charge time left, and "Charged" once per plug session.
     */
    fun onBatteryReading(): BatteryGlance? {
        if (!IslandFlags.systemSources) return null
        val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val plugged = sticky.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val status = sticky.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        if (plugged && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            SystemSignals._chargeEta.value = runCatching { bm?.computeChargeTimeRemaining() }.getOrNull()
                ?.let { BatteryGlanceRules.chargeEta(it) }
        }
        return battery.onReading(level(sticky), plugged, status)
    }

    private fun level(sticky: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))): Int {
        val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        return if (level < 0 || scale <= 0) -1 else level * 100 / scale
    }

    /** A7.5: VPN networks. The default request includes NOT_VPN, so it must be removed. */
    private fun registerVpn() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return
        val request = android.net.NetworkRequest.Builder()
            .addTransportType(android.net.NetworkCapabilities.TRANSPORT_VPN)
            .removeCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                handler.post {
                    vpn.onAvailable(network.networkHandle, SystemClock.elapsedRealtime())
                    SystemSignals._vpnOn.value = vpn.isOn
                }
            }

            override fun onLost(network: android.net.Network) {
                handler.post {
                    vpn.onLost(network.networkHandle)
                    SystemSignals._vpnOn.value = vpn.isOn
                }
            }
        }
        vpn.onRegistered(SystemClock.elapsedRealtime())
        runCatching {
            cm.registerNetworkCallback(request, callback)
            vpnCallback = callback
        }.onFailure { CrashLog.breadcrumb("sources", "vpn callback: ${it.javaClass.simpleName}") }
    }

    /** A7.8: another app recording or using the camera. Needs no permission. */
    private fun registerPrivacy() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
        if (am != null) {
            val cb = object : android.media.AudioManager.AudioRecordingCallback() {
                override fun onRecordingConfigChanged(configs: MutableList<android.media.AudioRecordingConfiguration>?) {
                    val reduced = configs.orEmpty().map {
                        MicConfig(it.clientAudioSessionId, if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) it.isClientSilenced else false)
                    }
                    SystemSignals._micInUse.value = MicPrivacyRules.micInUse(reduced, ownAudioSessions)
                }
            }
            runCatching { am.registerAudioRecordingCallback(cb, handler); recordingCallback = cb }
        }
        val cam = context.getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager ?: return
        val cb = object : android.hardware.camera2.CameraManager.AvailabilityCallback() {
            override fun onCameraUnavailable(cameraId: String) {
                camera.onUnavailable(cameraId, SystemClock.elapsedRealtime())
                scheduleCameraCheck()
            }

            override fun onCameraAvailable(cameraId: String) {
                camera.onAvailable(cameraId)
                SystemSignals._cameraInUse.value = camera.inUse(SystemClock.elapsedRealtime())
            }
        }
        runCatching { cam.registerAvailabilityCallback(cb, handler); cameraCallback = cb }
    }

    /** A7.8: the keyguard state, so a face unlock never shows the camera pill. */
    fun onKeyguard(locked: Boolean) {
        camera.onKeyguardChanged(locked, SystemClock.elapsedRealtime())
        scheduleCameraCheck()
    }

    private fun scheduleCameraCheck() {
        val now = SystemClock.elapsedRealtime()
        SystemSignals._cameraInUse.value = camera.inUse(now)
        val next = camera.nextCheckAtMs(now) ?: return
        handler.postDelayed({ SystemSignals._cameraInUse.value = camera.inUse(SystemClock.elapsedRealtime()) }, next - now)
    }

    @Suppress("DEPRECATION")
    private fun bluetoothDevice(intent: Intent): BluetoothDevice? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) as? BluetoothDevice
        }
    }.getOrNull()

    companion object {
        /** Hidden broadcast and extra [M] (device-dependent). */
        const val ACTION_BT_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        const val EXTRA_BT_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"

        /**
         * Our own recording sessions, never counted as "another app is using the mic". The output
         * Visualizer doesn't record, so this is empty until A9.1 removes the waveform's own
         * AudioRecord (whose session would otherwise count).
         */
        @Volatile
        var ownAudioSessions: Set<Int> = emptySet()
    }
}
