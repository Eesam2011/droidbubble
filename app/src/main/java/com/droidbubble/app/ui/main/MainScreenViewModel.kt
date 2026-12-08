package com.droidbubble.app.ui.main

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droidbubble.app.data.SettingsRepository
import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.service.IslandOverlayService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppItem(
    val packageName: String,
    val appName: String,
    val icon: Drawable? = null,
    val isBlocked: Boolean = false
)

/** C1.6: one-shot setup events for the main screen's snackbar. Session only. */
sealed interface SetupEvent {
    /** [granted] just turned on; [next] is the next required item still missing. */
    data class Granted(val granted: PermissionItem, val next: PermissionItem) : SetupEvent
    /** The last required item was just granted. */
    data object Ready : SetupEvent
}

/**
 * C1.6: what changed between two permission checks. Null [before] (the first check) and checks
 * where no required item was granted give nothing, so people who already granted everything
 * never see a snackbar.
 */
internal fun setupEventFor(before: List<PermissionItem>?, after: List<PermissionItem>): SetupEvent? {
    if (before == null) return null
    val requiredAfter = after.filter { it.level == PermissionLevel.REQUIRED }
    val justGranted = before.filter { it.level == PermissionLevel.REQUIRED && after.none { a -> a.id == it.id } }
    val granted = justGranted.lastOrNull() ?: return null
    return if (requiredAfter.isEmpty()) SetupEvent.Ready else SetupEvent.Granted(granted, requiredAfter.first())
}

/** C1.4: rows that need the restricted-settings help: still pending after at least one try. */
internal fun restrictedHelpFor(pending: List<PermissionItem>, attempts: Map<String, Int>, sideloadRestricted: Boolean): Set<String> =
    if (!sideloadRestricted) emptySet()
    else pending.filter { it.restrictedOnSideload && (attempts[it.id] ?: 0) >= 1 }.map { it.id }.toSet()

class MainScreenViewModel(private val repository: SettingsRepository) : ViewModel() {

    val settings: StateFlow<IslandSettings> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = IslandSettings()
        )

    private val _pendingPermissions = MutableStateFlow<List<PermissionItem>>(emptyList())
    val pendingPermissions: StateFlow<List<PermissionItem>> = _pendingPermissions.asStateFlow()

    private val _installedApps = MutableStateFlow<List<AppItem>>(emptyList())
    val installedApps: StateFlow<List<AppItem>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    sealed interface UpdateState {
        data object Idle : UpdateState
        data object Checking : UpdateState
        data object UpToDate : UpdateState
        data class Available(val release: com.droidbubble.app.util.AppReleaseInfo) : UpdateState
        data class Downloading(val release: com.droidbubble.app.util.AppReleaseInfo, val progress: Float) : UpdateState
        data class Error(val message: String) : UpdateState
    }

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _showUpdateSheet = MutableStateFlow(false)
    val showUpdateSheet: StateFlow<Boolean> = _showUpdateSheet.asStateFlow()

    fun dismissUpdateSheet() {
        _showUpdateSheet.value = false
    }

    fun openUpdateSheet() {
        if (_updateState.value is UpdateState.Available || _updateState.value is UpdateState.Downloading) {
            _showUpdateSheet.value = true
        }
    }

    fun checkForUpdates(context: Context) {
        viewModelScope.launch {
            _updateState.value = UpdateState.Checking
            when (val result = com.droidbubble.app.util.UpdateManager.checkGithubUpdates(context)) {
                is com.droidbubble.app.util.UpdateCheckResult.UpdateAvailable -> {
                    _updateState.value = UpdateState.Available(result.release)
                    _showUpdateSheet.value = true
                }
                is com.droidbubble.app.util.UpdateCheckResult.UpToDate -> {
                    _updateState.value = UpdateState.UpToDate
                }
                is com.droidbubble.app.util.UpdateCheckResult.Error -> {
                    _updateState.value = UpdateState.Error(result.message)
                }
            }
        }
    }

    fun downloadAndInstallUpdate(context: Context, release: com.droidbubble.app.util.AppReleaseInfo) {
        viewModelScope.launch {
            _updateState.value = UpdateState.Downloading(release, 0.01f)
            val apkFile = com.droidbubble.app.util.UpdateManager.downloadApk(context, release.downloadUrl) { p ->
                _updateState.value = UpdateState.Downloading(release, p)
            }
            if (apkFile != null) {
                com.droidbubble.app.util.UpdateManager.installApk(context, apkFile)
                _showUpdateSheet.value = false
                _updateState.value = UpdateState.UpToDate
            } else {
                _updateState.value = UpdateState.Error("Failed to download update APK")
            }
        }
    }

    fun refreshUpdateStateOnResume(context: Context) {
        val current = com.droidbubble.app.util.UpdateManager.getCurrentVersion(context)
        val state = _updateState.value
        if (state is UpdateState.Available) {
            if (!com.droidbubble.app.util.UpdateManager.isNewerVersion(state.release.version, current)) {
                _updateState.value = UpdateState.UpToDate
                _showUpdateSheet.value = false
            }
        }
    }

    fun checkPermissions(context: Context) {
        // C1.5: "Nearby devices" is only listed while the Bluetooth alert wants it
        val pending = PermissionHelper.pending(context, includeBluetooth = settings.value.showBluetooth)
        setupEventFor(lastChecked, pending)?.let { _setupEvents.tryEmit(it) }
        lastChecked = pending
        _pendingPermissions.value = pending
        _restrictedHelp.value = restrictedHelpFor(pending, grantAttempts, PermissionHelper.isSideloadRestricted(context))
    }

    // C1.6: the previous check, to tell what was just granted
    private var lastChecked: List<PermissionItem>? = null
    private val _setupEvents = MutableSharedFlow<SetupEvent>(extraBufferCapacity = 4)
    val setupEvents: SharedFlow<SetupEvent> = _setupEvents.asSharedFlow()

    // C1.4: how often each restricted setting was opened in this process. If it's still missing
    // when the user comes back, Android probably blocked it ("Restricted setting")
    private val grantAttempts = mutableMapOf<String, Int>()
    private val _restrictedHelp = MutableStateFlow<Set<String>>(emptySet())
    /** Ids of the setup rows that show the "Allow restricted settings" steps. */
    val restrictedHelp: StateFlow<Set<String>> = _restrictedHelp.asStateFlow()

    /** C1.4: call when a setup item's settings screen is opened. */
    fun noteGrantAttempt(item: PermissionItem) {
        if (item.restrictedOnSideload) grantAttempts[item.id] = (grantAttempts[item.id] ?: 0) + 1
    }

    // C1.2: "Review" shows the skipped setup items again, for this session only
    private val _showSkippedPermissions = MutableStateFlow(false)
    val showSkippedPermissions: StateFlow<Boolean> = _showSkippedPermissions.asStateFlow()

    /** C1.2: "Not now" on an optional setup item. Required items can't be skipped. */
    fun skipPermission(id: String) {
        val item = PermissionHelper.allPermissions(android.os.Build.VERSION.SDK_INT).firstOrNull { it.id == id }
        if (item == null || item.level == PermissionLevel.REQUIRED) return
        updateSettings { it.copy(skippedPermissions = it.skippedPermissions + id) }
    }

    fun reviewSkipped() {
        _showSkippedPermissions.value = true
    }

    fun updateSettings(update: (IslandSettings) -> IslandSettings) {
        viewModelScope.launch {
            repository.updateSettings(update)
        }
    }

    fun toggleEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(isEnabled = enabled) }
            if (enabled && PermissionHelper.isOverlayGranted(context)) {
                IslandOverlayService.start(context)
            } else {
                IslandOverlayService.stop(context)
            }
            // C4.3: the tile shows On / Off within a second
            com.droidbubble.app.service.IslandPause.requestTileRefresh(context)
        }
    }

    /** C4.2: ends a timed pause from the app (the service and the tile follow the setting). */
    fun resumePause(context: Context) {
        val app = context.applicationContext
        viewModelScope.launch { com.droidbubble.app.service.IslandPause.resume(app) }
    }

    fun loadInstalledApps(context: Context) {
        if (_installedApps.value.isNotEmpty()) return
        viewModelScope.launch {
            _isLoadingApps.value = true
            val apps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val intent = Intent(Intent.ACTION_MAIN, null).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                val resolveInfos = pm.queryIntentActivities(intent, 0)
                val currentBlocked = settings.value.blockedPackages

                resolveInfos.mapNotNull { resolveInfo ->
                    val pkg = resolveInfo.activityInfo.packageName
                    if (pkg == context.packageName) return@mapNotNull null
                    val name = resolveInfo.loadLabel(pm).toString()
                    val icon = resolveInfo.loadIcon(pm)
                    AppItem(
                        packageName = pkg,
                        appName = name,
                        icon = icon,
                        isBlocked = currentBlocked.contains(pkg)
                    )
                }.sortedBy { it.appName.lowercase() }
            }
            _installedApps.value = apps
            _isLoadingApps.value = false
        }
    }

    fun togglePriorityApp(packageName: String) {
        viewModelScope.launch {
            repository.updateSettings { s ->
                val updated = s.priorityApps.toMutableSet()
                if (!updated.add(packageName)) updated.remove(packageName)
                s.copy(priorityApps = updated)
            }
        }
    }

    /** A8.1: pin or unpin an ongoing notification channel ("packageName|channelId"). */
    fun togglePinnedChannel(key: String) {
        viewModelScope.launch {
            repository.updateSettings { s ->
                val updated = s.pinnedChannels.toMutableSet()
                if (!updated.add(key)) updated.remove(key)
                s.copy(pinnedChannels = updated)
            }
        }
    }

    /**
     * C5.2: hides or shows [packageName] on the island. It reads the stored set inside the write, so
     * a change made elsewhere is never overwritten; the sheet's switches read the settings, not
     * [AppItem.isBlocked].
     */
    fun toggleAppBlocked(packageName: String) {
        viewModelScope.launch {
            repository.updateSettings { s ->
                val updated = s.blockedPackages.toMutableSet()
                if (!updated.add(packageName)) updated.remove(packageName)
                s.copy(blockedPackages = updated)
            }
        }
    }
}
