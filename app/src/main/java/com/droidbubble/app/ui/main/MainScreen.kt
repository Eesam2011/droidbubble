package com.droidbubble.app.ui.main


import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import com.droidbubble.app.icons.AppIcons
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import java.util.Locale
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.model.KeylineMode
import com.droidbubble.app.service.IslandOverlayService
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class MainScreenPage {
    MAIN,
    DIMENSIONS,
    APPEARANCE,
    ACCESSIBILITY,
    TEST_LAB
}


/**
 * C1.5: the Bluetooth alert's row. While the alert is on without "Nearby devices", it says so and
 * offers Allow; Android only reports Bluetooth connections to apps holding that permission.
 */
@Composable
internal fun BluetoothAlertRow(
    checked: Boolean,
    needsPermission: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onAllow: () -> Unit,
) {
    SettingsCardItem(position = GroupPosition.TOP, isActive = checked) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text("Bluetooth Connecting", fontWeight = FontWeight.SemiBold) },
            supportingContent = if (checked && needsPermission) {
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Needs Nearby devices permission", modifier = Modifier.weight(1f, fill = false))
                        TextButton(
                            onClick = onAllow,
                            modifier = Modifier.semantics { contentDescription = "Allow Nearby devices" }
                        ) { Text("Allow") }
                    }
                }
            } else null,
            leadingContent = {
                Icon(AppIcons.Bluetooth, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            trailingContent = {
                Switch(checked = checked, onCheckedChange = onCheckedChange)
            }
        )
    }
}

/** Test tags for the companion screens (C3.1). Semantics only: no layout or drawing. */
object MainScreenTestTags {
    const val ENABLE_SWITCH = "main_enable_switch"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainScreen(
    viewModel: MainScreenViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsState()
    val pendingPermissions by viewModel.pendingPermissions.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val isLoadingApps by viewModel.isLoadingApps.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val showUpdateSheet by viewModel.showUpdateSheet.collectAsState()

    var showAppFilterSheet by remember { mutableStateOf(false) }
    var showPriorityAppsSheet by remember { mutableStateOf(false) }
    var priorityAppsQuery by remember { mutableStateOf("") }
    var appFilterQuery by remember { mutableStateOf("") }

    var showDimensionsPage by remember { mutableStateOf(false) }
    var showAppearancePage by remember { mutableStateOf(false) }
    var showAccessibilityPage by remember { mutableStateOf(false) }
    var showTestLabPage by remember { mutableStateOf(false) }
    var showFeedbackSheet by remember { mutableStateOf(false) }
    var feedbackType by remember { mutableStateOf(FeedbackType.BUG) }
    var feedbackTitle by remember { mutableStateOf("") }
    var feedbackDescription by remember { mutableStateOf("") }
    var attachmentUri by remember { mutableStateOf<Uri?>(null) }
    var attachmentName by remember { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            attachmentUri = uri
            attachmentName = getAttachmentFileName(context, uri)
        }
    }

    val showSkippedPermissions by viewModel.showSkippedPermissions.collectAsState()

    // C1.2: runtime permissions (notifications, microphone, nearby devices) use the one-tap system
    // dialog. Once Android stops showing it ("don't ask again"), Allow opens the item's own
    // settings page instead.
    var runtimeRequest by remember { mutableStateOf<PermissionItem?>(null) }
    val runtimePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.checkPermissions(context)
        val item = runtimeRequest
        runtimeRequest = null
        val activity = context as? android.app.Activity
        if (!granted && item?.runtimePermission != null && activity != null &&
            !activity.shouldShowRequestPermissionRationale(item.runtimePermission)
        ) {
            runCatching { context.startActivity(item.createIntent(context)) }
        }
    }
    // C1.3: the status bar layer shows its disclosure before Accessibility settings open
    val onAllowPermission: (PermissionItem) -> Unit = rememberDisclosureGate { item ->
        val runtime = item.runtimePermission
        if (item.grantKind == GrantKind.RUNTIME && runtime != null) {
            runtimeRequest = item
            runtimePermissionLauncher.launch(runtime)
        } else {
            viewModel.noteGrantAttempt(item)
            runCatching { context.startActivity(item.createIntent(context)) }
        }
    }
    val restrictedHelp by viewModel.restrictedHelp.collectAsState()
    // C1.5: switching the Bluetooth alert adds or removes the "Nearby devices" setup row
    LaunchedEffect(settings.showBluetooth) { viewModel.checkPermissions(context) }

    // C1.6: a light guided first run on this screen: after each required grant, a snackbar names
    // the next one; after the last, "The island is ready". ("Show sample" waits for C2.1.)
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.setupEvents.collect { event ->
            when (event) {
                is SetupEvent.Granted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "${event.granted.title} is on. Next: ${event.next.title}",
                        actionLabel = "Allow",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) onAllowPermission(event.next)
                }
                SetupEvent.Ready -> snackbarHostState.showSnackbar("The island is ready")
            }
        }
    }
    val nearbyDevicesItem = remember {
        PermissionHelper.allPermissions(android.os.Build.VERSION.SDK_INT).firstOrNull { it.id == PermissionHelper.BLUETOOTH_CONNECT_ID }
    }

    // Re-check permissions on every onResume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkPermissions(context)
                viewModel.refreshUpdateStateOnResume(context)
                if (settings.isEnabled && PermissionHelper.isOverlayGranted(context)) {
                    IslandOverlayService.start(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val currentNavPage = when {
        showDimensionsPage -> MainScreenPage.DIMENSIONS
        showAppearancePage -> MainScreenPage.APPEARANCE
        showAccessibilityPage -> MainScreenPage.ACCESSIBILITY
        showTestLabPage -> MainScreenPage.TEST_LAB
        else -> MainScreenPage.MAIN
    }

    AnimatedContent(
        targetState = currentNavPage,
        transitionSpec = {
            if (targetState != MainScreenPage.MAIN) {
                (slideInHorizontally(
                    initialOffsetX = { fullWidth -> fullWidth },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f)
                ) + fadeIn(animationSpec = tween(220)))
                    .togetherWith(
                        slideOutHorizontally(
                            targetOffsetX = { fullWidth -> -fullWidth / 3 },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f)
                        ) + fadeOut(animationSpec = tween(180))
                    )
            } else {
                (slideInHorizontally(
                    initialOffsetX = { fullWidth -> -fullWidth / 3 },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f)
                ) + fadeIn(animationSpec = tween(220)))
                    .togetherWith(
                        slideOutHorizontally(
                            targetOffsetX = { fullWidth -> fullWidth },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f)
                        ) + fadeOut(animationSpec = tween(180))
                    )
            }
        },
        label = "subPageTransition"
    ) { page ->
        when (page) {
            MainScreenPage.DIMENSIONS -> {
                DimensionsPage(
                    settings = settings,
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onBack = { showDimensionsPage = false },
                    modifier = modifier
                )
            }
            MainScreenPage.APPEARANCE -> {
                AppearancePage(
                    settings = settings,
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onBack = { showAppearancePage = false },
                    modifier = modifier
                )
            }
            MainScreenPage.ACCESSIBILITY -> {
                AccessibilityPage(
                    settings = settings,
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onBack = { showAccessibilityPage = false },
                    modifier = modifier
                )
            }
            MainScreenPage.TEST_LAB -> {
                TestLabPage(
                    islandRunning = settings.isEnabled && pendingPermissions.none { it.id == PermissionHelper.OVERLAY_ID },
                    settings = settings,
                    onBack = { showTestLabPage = false },
                    modifier = modifier
                )
            }
            MainScreenPage.MAIN -> {
        var isDraggingIslandActivity by remember { mutableStateOf(false) }

        Scaffold(
            modifier = modifier,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = { showFeedbackSheet = true },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Feedback,
                        contentDescription = "Send Feedback",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            userScrollEnabled = !isDraggingIslandActivity,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // SECTION 1: SETUP (C1.2). Each row explains itself; optional rows can be skipped; the
            // section folds to one line when only skipped items remain and goes when nothing is pending
            if (pendingPermissions.isNotEmpty()) {
                item {
                    PermissionSection(
                        items = pendingPermissions,
                        skipped = settings.skippedPermissions,
                        showSkipped = showSkippedPermissions,
                        onAllow = onAllowPermission,
                        onSkip = viewModel::skipPermission,
                        onReviewSkipped = viewModel::reviewSkipped,
                        overline = ::setupStepLabel,
                        restrictedHelp = restrictedHelp,
                        onOpenAppInfo = { runCatching { context.startActivity(PermissionHelper.appInfoIntent(context)) } }
                    )
                }
            }

            // SECTION 2: MASTER ENABLE SWITCH
            item {
                SettingsCardItem(position = GroupPosition.SINGLE, isActive = settings.isEnabled) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text("Enable Island", fontWeight = FontWeight.SemiBold) },
                        leadingContent = {
                            Icon(AppIcons.PowerSettingsNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingContent = {
                            Switch(
                                checked = settings.isEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.toggleEnabled(context, enabled)
                                },
                                modifier = Modifier.testTag(MainScreenTestTags.ENABLE_SWITCH)
                            )
                        }
                    )
                }
            }

            // UPDATE BUTTON: Shaped like a list component in bright accent color
            item {
                val isDownloading = updateState is MainScreenViewModel.UpdateState.Downloading
                val isChecking = updateState is MainScreenViewModel.UpdateState.Checking
                val isAvailable = updateState is MainScreenViewModel.UpdateState.Available

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .clickable(enabled = !isDownloading && !isChecking) {
                            if (isAvailable) {
                                viewModel.openUpdateSheet()
                            } else {
                                viewModel.checkForUpdates(context)
                            }
                        },
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 2.dp
                ) {
                    ListItem(
                        colors = ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                            headlineColor = MaterialTheme.colorScheme.onPrimary,
                            leadingIconColor = MaterialTheme.colorScheme.onPrimary,
                            trailingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        headlineContent = {
                            Text(
                                text = when (updateState) {
                                    is MainScreenViewModel.UpdateState.Checking -> "Checking for updates..."
                                    is MainScreenViewModel.UpdateState.UpToDate -> "Up to date"
                                    is MainScreenViewModel.UpdateState.Available -> {
                                        val rel = (updateState as MainScreenViewModel.UpdateState.Available).release
                                        "Update available (${rel.version})"
                                    }
                                    is MainScreenViewModel.UpdateState.Downloading -> {
                                        val p = ((updateState as MainScreenViewModel.UpdateState.Downloading).progress * 100).roundToInt()
                                        "Downloading update ($p%)..."
                                    }
                                    is MainScreenViewModel.UpdateState.Error -> "Check for Updates"
                                    else -> "Check for Updates"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        },
                        leadingContent = {
                            when (updateState) {
                                is MainScreenViewModel.UpdateState.Checking -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.5.dp
                                    )
                                }
                                is MainScreenViewModel.UpdateState.UpToDate -> {
                                    Icon(
                                        imageVector = AppIcons.CheckCircle,
                                        contentDescription = "Up to date",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                is MainScreenViewModel.UpdateState.Available -> {
                                    Icon(
                                        imageVector = AppIcons.SystemUpdate,
                                        contentDescription = "Update Available",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = AppIcons.Refresh,
                                        contentDescription = "Check for Updates",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        },
                        trailingContent = {
                            if (updateState is MainScreenViewModel.UpdateState.Available) {
                                val rel = (updateState as MainScreenViewModel.UpdateState.Available).release
                                if (rel.isBeta) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = "BETA",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }

            // TABS: ISLAND DIMENSIONS & APPEARANCE
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsCardItem(position = GroupPosition.TOP) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { showDimensionsPage = true },
                            headlineContent = { Text("Island Dimensions", fontWeight = FontWeight.SemiBold) },
                            leadingContent = {
                                Icon(AppIcons.Straighten, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingContent = {
                                Icon(
                                    AppIcons.ArrowForwardIos,
                                    contentDescription = "Open Island Dimensions",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }

                    SettingsCardItem(position = GroupPosition.MIDDLE) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { showAppearancePage = true },
                            headlineContent = { Text("Appearance & Feedback", fontWeight = FontWeight.SemiBold) },
                            leadingContent = {
                                Icon(AppIcons.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingContent = {
                                Icon(
                                    AppIcons.ArrowForwardIos,
                                    contentDescription = "Open Appearance & Feedback",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }

                    SettingsCardItem(position = GroupPosition.BOTTOM) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { showAccessibilityPage = true },
                            headlineContent = { Text("Accessibility", fontWeight = FontWeight.SemiBold) },
                            leadingContent = {
                                Icon(AppIcons.Accessibility, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            trailingContent = {
                                Icon(
                                    AppIcons.ArrowForwardIos,
                                    contentDescription = "Open Accessibility",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            // SECTION 5A: ISLAND ACTIVITIES (DRAG TO REORDER PRIORITY)
            item {
                SectionHeader(
                    title = "Island Activities",
                    icon = AppIcons.Apps
                )
            }

            item {
                val reorderableKeys = remember {
                    val valid = listOf(
                        "CALL",
                        "MEDIA",
                        "NOTIFICATION",
                        "PROGRESS",
                        "RECORDING",
                        "FLASHLIGHT"
                    )
                    val list = settings.featurePriorities.filter { it in valid }.toMutableList()
                    for (v in valid) {
                        if (v !in list) list.add(v)
                    }
                    list.toMutableStateList()
                }
                var draggingKey by remember { mutableStateOf<String?>(null) }
                var dragOffset by remember { mutableStateOf(0f) }
                var itemHeightPx by remember { mutableStateOf(0f) }

                LaunchedEffect(settings.featurePriorities) {
                    if (draggingKey == null) {
                        val valid = listOf(
                            "CALL",
                            "MEDIA",
                            "NOTIFICATION",
                            "PROGRESS",
                            "RECORDING",
                            "FLASHLIGHT"
                        )
                        val list = settings.featurePriorities.filter { it in valid }.toMutableList()
                        for (v in valid) {
                            if (v !in list) list.add(v)
                        }
                        if (reorderableKeys.toList() != list) {
                            reorderableKeys.clear()
                            reorderableKeys.addAll(list)
                        }
                    }
                }

                val density = LocalDensity.current
                val cardGapPx = with(density) { 4.dp.toPx() }
                val effectiveCardHeight = if (itemHeightPx > 0f) itemHeightPx else with(density) { 64.dp.toPx() }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    reorderableKeys.forEachIndexed { index, featureKey ->
                        key(featureKey) {
                            val currentKey = featureKey
                            val isBeingDragged = draggingKey == currentKey
                            val zIdx = if (isBeingDragged) 10f else 1f

                            val itemPosition = when {
                                index == 0 -> GroupPosition.TOP
                                // The Live Activities row below closes the group
                                else -> GroupPosition.MIDDLE
                            }

                            val isFeatureChecked = when (currentKey) {
                                "CALL" -> settings.showCalls
                                "MEDIA" -> settings.showMedia
                                "NOTIFICATION" -> settings.showNotifications
                                "PROGRESS" -> settings.showLiveProgress
                                "RECORDING" -> settings.showScreenRecording
                                "FLASHLIGHT" -> settings.showFlashlight
                                else -> false
                            }

                            val featureTitle = when (currentKey) {
                                "CALL" -> "Phone Calls"
                                "MEDIA" -> "Media Player"
                                "NOTIFICATION" -> "Message Notifications"
                                "PROGRESS" -> "Live Progress & Activities"
                                "RECORDING" -> "Screen Recording Indicator"
                                "FLASHLIGHT" -> "Flashlight Indicator"
                                else -> currentKey
                            }

                            val featureIcon = when (currentKey) {
                                "CALL" -> AppIcons.Call
                                "MEDIA" -> AppIcons.MusicNote
                                "NOTIFICATION" -> AppIcons.Notifications
                                "PROGRESS" -> AppIcons.Animation
                                "RECORDING" -> AppIcons.Videocam
                                "FLASHLIGHT" -> AppIcons.FlashlightOn
                                else -> AppIcons.Apps
                            }

                            val cardModifier = Modifier
                                .fillMaxWidth()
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
                                    headlineContent = { Text(featureTitle, fontWeight = FontWeight.SemiBold) },
                                    leadingContent = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .pointerInput(currentKey) {
                                                        detectVerticalDragGestures(
                                                            onDragStart = {
                                                                isDraggingIslandActivity = true
                                                                draggingKey = currentKey
                                                                dragOffset = 0f
                                                                if (settings.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                            },
                                                            onDragEnd = {
                                                                if (draggingKey == currentKey) {
                                                                    val updatedList = reorderableKeys.toList()
                                                                    viewModel.updateSettings { it.copy(featurePriorities = updatedList) }
                                                                    if (settings.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                                                }
                                                                draggingKey = null
                                                                isDraggingIslandActivity = false
                                                                dragOffset = 0f
                                                            },
                                                            onDragCancel = {
                                                                draggingKey = null
                                                                isDraggingIslandActivity = false
                                                                dragOffset = 0f
                                                            },
                                                            onVerticalDrag = { change, dragAmount ->
                                                                change.consume()
                                                                if (draggingKey != currentKey) return@detectVerticalDragGestures
                                                                dragOffset += dragAmount
                                                                val currentIndex = reorderableKeys.indexOf(currentKey)
                                                                if (currentIndex == -1) return@detectVerticalDragGestures
                                                                val step = if (itemHeightPx > 0f) itemHeightPx else effectiveCardHeight
                                                                val threshold = step * 0.5f
                                                                if (dragOffset > threshold && currentIndex < reorderableKeys.lastIndex) {
                                                                    val item = reorderableKeys.removeAt(currentIndex)
                                                                    reorderableKeys.add(currentIndex + 1, item)
                                                                    dragOffset -= step
                                                                    if (settings.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                } else if (dragOffset < -threshold && currentIndex > 0) {
                                                                    val item = reorderableKeys.removeAt(currentIndex)
                                                                    reorderableKeys.add(currentIndex - 1, item)
                                                                    dragOffset += step
                                                                    if (settings.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                }
                                                            }
                                                        )
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Menu,
                                                    contentDescription = "Drag to reorder",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Icon(
                                                imageVector = featureIcon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    trailingContent = {
                                        Switch(
                                            checked = isFeatureChecked,
                                            onCheckedChange = { checked ->
                                                viewModel.updateSettings { s ->
                                                    when (currentKey) {
                                                        "CALL" -> s.copy(showCalls = checked)
                                                        "MEDIA" -> s.copy(showMedia = checked)
                                                        "NOTIFICATION" -> s.copy(showNotifications = checked)
                                                        "PROGRESS" -> s.copy(showLiveProgress = checked)
                                                        "RECORDING" -> s.copy(showScreenRecording = checked)
                                                        "FLASHLIGHT" -> s.copy(showFlashlight = checked)
                                                        else -> s
                                                    }
                                                }
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // B3.2: Live Activities closes the Island Activities group. A fixed row, not a
                    // featurePriorities key (Phase 7 A2.2 adds the LIVE bucket with a migration), so
                    // it has no drag handle; the blank handle slot keeps its icon in line.
                    SettingsCardItem(
                        position = GroupPosition.BOTTOM,
                        isActive = settings.showLiveActivities
                    ) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Live Activities", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("Calls, timers, alarms, recorders, rides and scores") },
                            leadingContent = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Spacer(modifier = Modifier.size(36.dp))
                                    Icon(
                                        imageVector = AppIcons.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.showLiveActivities,
                                    onCheckedChange = { checked ->
                                        viewModel.updateSettings { it.copy(showLiveActivities = checked) }
                                    }
                                )
                            }
                        )
                    }
                }
            }

            // SECTION 5A: PRIORITY APPS (their notifications take over the main pill)
            item {
                SectionHeader(
                    title = "Priority Apps",
                    icon = AppIcons.Star
                )
            }

            item {
                SettingsCardItem(position = GroupPosition.SINGLE, isActive = settings.priorityApps.isNotEmpty()) {
                    ListItem(
                        modifier = Modifier.clickable {
                            viewModel.loadInstalledApps(context)
                            showPriorityAppsSheet = true
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text("Priority App Notifications", fontWeight = FontWeight.SemiBold) },
                        supportingContent = {
                            Text(
                                if (settings.priorityApps.isEmpty()) {
                                    "Pick apps whose notifications show in the main pill instead of next to it"
                                } else {
                                    "${settings.priorityApps.size} app${if (settings.priorityApps.size == 1) "" else "s"} selected"
                                }
                            )
                        },
                        leadingContent = {
                            Icon(AppIcons.Star, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        trailingContent = {
                            Icon(AppIcons.KeyboardArrowRight, contentDescription = null)
                        }
                    )
                }
            }

            // SECTION 5B: SYSTEM ALERTS & INDICATORS (ALWAYS TOP PRIORITY)
            item {
                SectionHeader(
                    title = "System Alerts",
                    icon = AppIcons.NotificationsActive
                )
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BluetoothAlertRow(
                        checked = settings.showBluetooth,
                        // Null below Android 12: BLUETOOTH is granted at install there
                        needsPermission = nearbyDevicesItem != null &&
                            pendingPermissions.any { it.id == PermissionHelper.BLUETOOTH_CONNECT_ID },
                        onCheckedChange = { show ->
                            viewModel.updateSettings { it.copy(showBluetooth = show) }
                            if (show && nearbyDevicesItem != null && !PermissionHelper.isBluetoothConnectGranted(context)) {
                                onAllowPermission(nearbyDevicesItem)
                            }
                        },
                        onAllow = { nearbyDevicesItem?.let(onAllowPermission) }
                    )

                    SettingsCardItem(position = GroupPosition.MIDDLE, isActive = settings.showWifi) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Wi-Fi Connecting", fontWeight = FontWeight.SemiBold) },
                            leadingContent = {
                                Icon(AppIcons.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.showWifi,
                                    onCheckedChange = { show ->
                                        viewModel.updateSettings { it.copy(showWifi = show) }
                                    }
                                )
                            }
                        )
                    }

                    SettingsCardItem(position = GroupPosition.MIDDLE, isActive = settings.showCharging) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Charging Indicator", fontWeight = FontWeight.SemiBold) },
                            leadingContent = {
                                Icon(AppIcons.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.showCharging,
                                    onCheckedChange = { show ->
                                        viewModel.updateSettings { it.copy(showCharging = show) }
                                    }
                                )
                            }
                        )
                    }

                    SettingsCardItem(position = GroupPosition.BOTTOM, isActive = settings.showRingerMode) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Ring Modes", fontWeight = FontWeight.SemiBold) },
                            leadingContent = {
                                Icon(AppIcons.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.showRingerMode,
                                    onCheckedChange = { show ->
                                        viewModel.updateSettings { it.copy(showRingerMode = show) }
                                    }
                                )
                            }
                        )
                    }
                }
            }

            // TEST LIVE ACTIVITIES: fake call / timer / ride... to check the designs
            item {
                SectionHeader(
                    title = "Test Live Activities",
                    icon = AppIcons.Science
                )
            }
            item {
                SettingsCardItem(position = GroupPosition.SINGLE) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { showTestLabPage = true },
                        headlineContent = { Text("Test Lab", fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text("Every test on one page: calls, timers, navigation, \"+N\" and more.") },
                        leadingContent = {
                            Icon(AppIcons.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingContent = {
                            Icon(
                                AppIcons.ArrowForwardIos,
                                contentDescription = "Open Test Lab",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
            // F5.4: the envelope window trial (decision D7), in debug builds only
            if (com.droidbubble.app.BuildConfig.DEBUG) {
                item { CameraOutlineSwitch() }
                item {
                    EnvelopeWindowTrialSwitch(
                        checked = settings.envelopeWindowTrial,
                        onCheckedChange = { on -> viewModel.updateSettings { it.copy(envelopeWindowTrial = on) } }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
        }
    }
}

    // App Filter Modal Bottom Sheet
    if (showAppFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val coroutineScope = rememberCoroutineScope()

        ModalBottomSheet(
            onDismissRequest = { showAppFilterSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Per-App Notification Filter",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = appFilterQuery,
                    onValueChange = { appFilterQuery = it },
                    placeholder = { Text("Search installed apps...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                val filteredApps = remember(installedApps, appFilterQuery) {
                    if (appFilterQuery.isBlank()) installedApps
                    else installedApps.filter {
                        it.appName.contains(appFilterQuery, ignoreCase = true) ||
                                it.packageName.contains(appFilterQuery, ignoreCase = true)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        ListItem(
                            headlineContent = { Text(app.appName, fontWeight = FontWeight.Medium) },
                            leadingContent = {
                                if (app.icon != null) {
                                    val bitmap = remember(app.icon) { app.icon.toBitmap(96, 96) }
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Icon(AppIcons.Apps, contentDescription = null, modifier = Modifier.size(36.dp))
                                }
                            },
                            trailingContent = {
                                Switch(
                                    checked = !app.isBlocked,
                                    onCheckedChange = {
                                        viewModel.toggleAppBlocked(app.packageName)
                                    }
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Priority Apps bottom sheet
    if (showPriorityAppsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { showPriorityAppsSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Priority Apps",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Notifications from these apps take over the main pill, even while music or other activities are running.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // A8.1: ongoing notifications the island skips today ("App is running", a focus
                // timer, a VPN) can be pinned to show as a live activity
                val recentOngoing by com.droidbubble.app.island.activity.adapters.PinnedAdapter.recent.collectAsState()
                val pinRows = remember(recentOngoing, settings.pinnedChannels) {
                    val seen = recentOngoing.associateBy { it.key }
                    (settings.pinnedChannels.map { key -> seen[key] ?: com.droidbubble.app.island.activity.adapters.PinnedAdapter.Seen(key, key.substringBefore('|'), "") } +
                        recentOngoing.filter { it.key !in settings.pinnedChannels }).distinctBy { it.key }
                }
                if (pinRows.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Pinned activities",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Ongoing notifications the island usually skips. Pin one to show it as a live activity.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    pinRows.forEach { row ->
                        val app = installedApps.firstOrNull { it.packageName == row.packageName }
                        ListItem(
                            headlineContent = { Text(app?.appName ?: row.packageName, fontWeight = FontWeight.Medium) },
                            supportingContent = { if (row.title.isNotBlank()) Text(row.title, maxLines = 1) },
                            trailingContent = {
                                Switch(
                                    checked = row.key in settings.pinnedChannels,
                                    onCheckedChange = { viewModel.togglePinnedChannel(row.key) }
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = priorityAppsQuery,
                    onValueChange = { priorityAppsQuery = it },
                    placeholder = { Text("Search installed apps...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Selected apps first, then alphabetical
                val priorityList = remember(installedApps, priorityAppsQuery, settings.priorityApps) {
                    installedApps
                        .filter {
                            priorityAppsQuery.isBlank() ||
                                it.appName.contains(priorityAppsQuery, ignoreCase = true) ||
                                it.packageName.contains(priorityAppsQuery, ignoreCase = true)
                        }
                        .sortedByDescending { it.packageName in settings.priorityApps }
                }

                if (isLoadingApps && installedApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(priorityList, key = { it.packageName }) { app ->
                        ListItem(
                            headlineContent = { Text(app.appName, fontWeight = FontWeight.Medium) },
                            leadingContent = {
                                if (app.icon != null) {
                                    val bitmap = remember(app.icon) { app.icon.toBitmap(96, 96) }
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Icon(AppIcons.Apps, contentDescription = null, modifier = Modifier.size(36.dp))
                                }
                            },
                            trailingContent = {
                                Switch(
                                    checked = app.packageName in settings.priorityApps,
                                    onCheckedChange = { viewModel.togglePriorityApp(app.packageName) }
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Update Available Pop-up Shelf / Dialog
    if (showUpdateSheet) {
        val currentUpdate = (updateState as? MainScreenViewModel.UpdateState.Available)?.release
            ?: (updateState as? MainScreenViewModel.UpdateState.Downloading)?.release
        val downloadingProgress = (updateState as? MainScreenViewModel.UpdateState.Downloading)?.progress

        if (currentUpdate != null) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.dismissUpdateSheet() },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Version ${currentUpdate.version}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (currentUpdate.isBeta) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = "BETA",
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = currentUpdate.name.takeIf { it != currentUpdate.version && it != currentUpdate.tagName } ?: "New GitHub Release",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (currentUpdate.changelog.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "What's New",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = currentUpdate.changelog,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (downloadingProgress != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Downloading APK...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${(downloadingProgress * 100).roundToInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { downloadingProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.dismissUpdateSheet() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Later")
                        }

                        Button(
                            onClick = {
                                viewModel.downloadAndInstallUpdate(context, currentUpdate)
                            },
                            enabled = downloadingProgress == null,
                            modifier = Modifier.weight(1.5f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (downloadingProgress != null) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Downloading...")
                            } else {
                                Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Install Update")
                            }
                        }
                    }
                }
            }
        }
    }

    // Feedback Bottom Sheet Dialog
    if (showFeedbackSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFeedbackSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Send Feedback",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Report a bug or share your feature ideas for Droidbubble.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Category Selection: Bug Report vs Feature Suggestion
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = feedbackType == FeedbackType.BUG,
                        onClick = { feedbackType = FeedbackType.BUG },
                        label = { Text("Bug Report", fontWeight = FontWeight.SemiBold) },
                        leadingIcon = {
                            Icon(
                                AppIcons.BugReport,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = feedbackType == FeedbackType.FEATURE,
                        onClick = { feedbackType = FeedbackType.FEATURE },
                        label = { Text("Feature Idea", fontWeight = FontWeight.SemiBold) },
                        leadingIcon = {
                            Icon(
                                AppIcons.Lightbulb,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Subject / Title input
                OutlinedTextField(
                    value = feedbackTitle,
                    onValueChange = { feedbackTitle = it },
                    label = { Text("Subject") },
                    placeholder = {
                        Text(
                            if (feedbackType == FeedbackType.BUG) "e.g. Media progress slider glitch"
                            else "e.g. Add lock screen island support"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Detailed Description input
                OutlinedTextField(
                    value = feedbackDescription,
                    onValueChange = { feedbackDescription = it },
                    label = { Text("Description *") },
                    placeholder = {
                        Text(
                            if (feedbackType == FeedbackType.BUG) "Describe what happened and how to reproduce it..."
                            else "Describe your idea and how it should work..."
                        )
                    },
                    minLines = 4,
                    maxLines = 7,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Attachment Section (optional)
                if (attachmentUri == null) {
                    OutlinedButton(
                        onClick = { filePickerLauncher.launch("*/*") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(AppIcons.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Attachment (Screenshot / Log)", fontSize = 13.sp)
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                AppIcons.AttachFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = attachmentName ?: "Attached file",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    attachmentUri = null
                                    attachmentName = null
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    AppIcons.Close,
                                    contentDescription = "Remove attachment",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Buttons: Cancel & Send Email
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showFeedbackSheet = false },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            val subject = "[Droidbubble ${if (feedbackType == FeedbackType.BUG) "Bug" else "Feature"}] ${feedbackTitle.ifBlank { if (feedbackType == FeedbackType.BUG) "Bug Report" else "Feature Suggestion" }}"
                            val body = buildString {
                                appendLine("Type: ${if (feedbackType == FeedbackType.BUG) "Bug Report" else "Feature Suggestion"}")
                                if (feedbackTitle.isNotBlank()) {
                                    appendLine("Subject: $feedbackTitle")
                                }
                                appendLine()
                                appendLine("Description:")
                                appendLine(feedbackDescription.trim())
                                appendLine()
                                appendLine("----------------------------------------")
                                appendLine("Device & App Info:")
                                appendLine("Droidbubble Version: ${com.droidbubble.app.util.UpdateManager.getCurrentVersion(context)} (${context.packageName})")
                                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
                                appendLine("Android Version: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                                appendLine("Island Enabled: ${settings.isEnabled}")
                                appendLine("----------------------------------------")
                            }

                            val hasAttachment = attachmentUri != null
                            val emailIntent = if (hasAttachment) {
                                Intent(Intent.ACTION_SEND).apply {
                                    type = context.contentResolver.getType(attachmentUri!!) ?: "*/*"
                                    putExtra(Intent.EXTRA_EMAIL, arrayOf("velocityniele@gmail.com"))
                                    putExtra(Intent.EXTRA_SUBJECT, subject)
                                    putExtra(Intent.EXTRA_TEXT, body)
                                    putExtra(Intent.EXTRA_STREAM, attachmentUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                            } else {
                                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:velocityniele@gmail.com")).apply {
                                    putExtra(Intent.EXTRA_EMAIL, arrayOf("velocityniele@gmail.com"))
                                    putExtra(Intent.EXTRA_SUBJECT, subject)
                                    putExtra(Intent.EXTRA_TEXT, body)
                                }
                            }

                            // Copy details to clipboard as backup in case user wants to paste elsewhere
                            try {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Droidbubble Feedback", body))
                            } catch (_: Exception) {}

                            val gmailIntent = Intent(emailIntent).setPackage("com.google.android.gm").apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                if (hasAttachment) {
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                            }

                            try {
                                if (context.packageManager.resolveActivity(gmailIntent, 0) != null) {
                                    context.startActivity(gmailIntent)
                                    Toast.makeText(context, "Opening Gmail to send to velocityniele@gmail.com", Toast.LENGTH_SHORT).show()
                                } else {
                                    val chooser = Intent.createChooser(emailIntent, "Send Feedback via Email").apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        if (hasAttachment) {
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                    }
                                    context.startActivity(chooser)
                                    Toast.makeText(context, "Choose email client to send to velocityniele@gmail.com", Toast.LENGTH_SHORT).show()
                                }
                            } catch (_: Exception) {
                                val fallback = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:velocityniele@gmail.com?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body))).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching {
                                    context.startActivity(fallback)
                                    Toast.makeText(context, "Opening mail client...", Toast.LENGTH_SHORT).show()
                                }
                            }

                            feedbackTitle = ""
                            feedbackDescription = ""
                            attachmentUri = null
                            attachmentName = null
                            showFeedbackSheet = false
                        },
                        enabled = feedbackDescription.isNotBlank(),
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(AppIcons.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Email")
                    }
                }
            }
        }
    }


}

@Composable
fun SectionHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badge: String? = null,
    badgeColor: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeColor.copy(alpha = 0.2f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
            }
        }
    }
}

enum class GroupPosition {
    TOP,
    MIDDLE,
    BOTTOM,
    SINGLE
}

fun getGroupedShape(position: GroupPosition): RoundedCornerShape {
    val outerRadius = 22.dp
    val innerRadius = 4.dp
    return when (position) {
        GroupPosition.TOP -> RoundedCornerShape(
            topStart = outerRadius,
            topEnd = outerRadius,
            bottomStart = innerRadius,
            bottomEnd = innerRadius
        )
        GroupPosition.MIDDLE -> RoundedCornerShape(innerRadius)
        GroupPosition.BOTTOM -> RoundedCornerShape(
            topStart = innerRadius,
            topEnd = innerRadius,
            bottomStart = outerRadius,
            bottomEnd = outerRadius
        )
        GroupPosition.SINGLE -> RoundedCornerShape(outerRadius)
    }
}

@Composable
fun SettingsCardItem(
    position: GroupPosition,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    content: @Composable () -> Unit
) {
    val effectiveShape = if (isActive) {
        RoundedCornerShape(20.dp)
    } else {
        getGroupedShape(position)
    }

    val animatedColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "itemBgColor"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = effectiveShape,
        color = animatedColor,
        tonalElevation = if (isActive) 3.dp else 1.dp
    ) {
        content()
    }
}

@Composable
fun SliderSettingItem(
    label: String,
    value: Float,
    unit: String,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    signed: Boolean = false,
    onCommit: (Float) -> Unit
) {
    // B8.7: the drag moves a value held here (the label follows it live); the setting is written
    // once, when the finger lifts, instead of on every slider tick
    var dragValue by remember(value) { mutableFloatStateOf(value) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (signed) DimensionBindings.valueText(dragValue, signed = true)
                    else "${if (unit == "x" || unit == "dp") String.format(Locale.US, "%.1f", dragValue).replace(".0", "") else dragValue.toInt()} $unit",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Slider(
            value = dragValue,
            onValueChange = { dragValue = it },
            onValueChangeFinished = { onCommit(dragValue) },
            valueRange = valueRange,
            steps = steps,
            // V1.4: TalkBack reads "Vertical fine-tune, plus 2 dp"
            modifier = Modifier.height(24.dp).semantics {
                contentDescription = label
                if (signed) stateDescription = DimensionBindings.spokenValue(dragValue, signed = true)
            }
        )
    }
}

enum class FeedbackType {
    BUG,
    FEATURE
}

private fun getAttachmentFileName(context: Context, uri: Uri): String {
    var name = "attachment"
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) {
                name = cursor.getString(nameIndex)
            }
        }
    } catch (_: Exception) {
    }
    return name
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DimensionsPage(
    settings: IslandSettings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    // V1.4: read here, so the page knows the camera even while the island isn't running
    val context = LocalContext.current
    val camera = remember { com.droidbubble.app.service.CutoutReader.read(context) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Island Dimensions", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = AppIcons.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val currentCutoutMode = when {
                    settings.isLeftCutout -> CutoutModeOption.LEFT
                    else -> CutoutModeOption.CENTER
                }
                CutoutPositionSelectorCard(
                    selectedMode = currentCutoutMode,
                    onSelectMode = { mode ->
                        onUpdateSettings { s ->
                            when (mode) {
                                CutoutModeOption.CENTER -> s.copy(isLeftCutout = false)
                                CutoutModeOption.LEFT -> s.copy(isLeftCutout = true)
                            }
                        }
                    }
                )
            }

            item {
                SettingsCardItem(position = GroupPosition.SINGLE) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text("Fit to camera", fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text(DimensionBindings.detectedText(camera)) },
                        trailingContent = {
                            Switch(
                                checked = settings.autoCalibrate,
                                onCheckedChange = { on -> onUpdateSettings { s -> DimensionBindings.setFitToCamera(s, on, camera) } }
                            )
                        }
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsCardItem(position = GroupPosition.TOP) {
                        SliderSettingItem(
                            label = "Width",
                            value = settings.widthDp.toFloat(),
                            unit = "dp",
                            valueRange = 50f..260f,
                            onCommit = { onUpdateSettings { s -> s.copy(widthDp = it.roundToInt()) } }
                        )
                    }

                    // V1.4: with "Fit to camera" these are fine-tune deltas around the lens
                    for (field in listOf(DimensionBindings.Field.HEIGHT, DimensionBindings.Field.TOP, DimensionBindings.Field.HORIZONTAL)) {
                        val slider = DimensionBindings.slider(field, settings, camera)
                        SettingsCardItem(position = GroupPosition.MIDDLE) {
                            SliderSettingItem(
                                label = slider.label,
                                value = slider.value,
                                unit = "dp",
                                valueRange = slider.range,
                                signed = slider.signed,
                                onCommit = { v -> onUpdateSettings { s -> DimensionBindings.apply(field, s, camera, v) } }
                            )
                        }
                    }

                    SettingsCardItem(position = GroupPosition.MIDDLE) {
                        SliderSettingItem(
                            label = "Expanded Card Scale",
                            value = settings.expandedScale,
                            unit = "x",
                            valueRange = 0.8f..1.3f,
                            steps = 5,
                            onCommit = { onUpdateSettings { s -> s.copy(expandedScale = (it * 10).roundToInt() / 10f) } }
                        )
                    }

                    SettingsCardItem(position = GroupPosition.BOTTOM) {
                        SliderSettingItem(
                            label = "Animation Speed",
                            value = settings.animationSpeed,
                            unit = "x",
                            valueRange = 0.5f..2.0f,
                            steps = 14,
                            onCommit = { onUpdateSettings { s -> s.copy(animationSpeed = (it * 10).roundToInt() / 10f) } }
                        )
                    }
                }
            }
        }
    }
}

enum class CutoutModeOption {
    CENTER,
    LEFT
}

@Composable
fun CutoutPositionSelectorCard(
    selectedMode: CutoutModeOption,
    onSelectMode: (CutoutModeOption) -> Unit
) {
    SettingsCardItem(position = GroupPosition.SINGLE) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Camera Cut-out Position",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CutoutPositionOptionButton(
                    label = "Center",
                    mode = CutoutModeOption.CENTER,
                    isSelected = selectedMode == CutoutModeOption.CENTER,
                    onClick = { onSelectMode(CutoutModeOption.CENTER) },
                    modifier = Modifier.weight(1f)
                )
                CutoutPositionOptionButton(
                    label = "Left",
                    mode = CutoutModeOption.LEFT,
                    isSelected = selectedMode == CutoutModeOption.LEFT,
                    onClick = { onSelectMode(CutoutModeOption.LEFT) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CutoutPositionOptionButton(
    label: String,
    mode: CutoutModeOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
        },
        label = "cutoutBtnBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        label = "cutoutBtnBorder"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "cutoutBtnContent"
    )
    val bezelStrokeColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    }
    val screenFillColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f)
    }
    val cutoutDotColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        modifier = modifier.height(106.dp),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp, bottom = 10.dp, start = 6.dp, end = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Cropped top phone bezel illustration with just the selfie camera circle
            androidx.compose.foundation.Canvas(
                modifier = Modifier
                    .width(74.dp)
                    .height(50.dp)
            ) {
                val strokePx = 2.3.dp.toPx()
                val cornerPx = 13.dp.toPx()
                val padX = 4.dp.toPx()
                val topY = 4.dp.toPx()
                val bottomY = size.height
                val leftX = padX
                val rightX = size.width - padX

                val bezelFillPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(leftX, bottomY)
                    lineTo(leftX, topY + cornerPx)
                    quadraticTo(leftX, topY, leftX + cornerPx, topY)
                    lineTo(rightX - cornerPx, topY)
                    quadraticTo(rightX, topY, rightX, topY + cornerPx)
                    lineTo(rightX, bottomY)
                    close()
                }
                drawPath(path = bezelFillPath, color = screenFillColor)

                val bezelOutlinePath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(leftX, bottomY)
                    lineTo(leftX, topY + cornerPx)
                    quadraticTo(leftX, topY, leftX + cornerPx, topY)
                    lineTo(rightX - cornerPx, topY)
                    quadraticTo(rightX, topY, rightX, topY + cornerPx)
                    lineTo(rightX, bottomY)
                }
                drawPath(
                    path = bezelOutlinePath,
                    color = bezelStrokeColor,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = strokePx,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                    )
                )

                val centerX = size.width / 2f
                when (mode) {
                    CutoutModeOption.CENTER -> {
                        val holeY = topY + 12.dp.toPx()
                        val holeRadius = 4.2.dp.toPx()
                        drawCircle(
                            color = cutoutDotColor,
                            radius = holeRadius,
                            center = androidx.compose.ui.geometry.Offset(centerX, holeY)
                        )
                    }
                    CutoutModeOption.LEFT -> {
                        val holeY = topY + 12.dp.toPx()
                        val holeRadius = 4.2.dp.toPx()
                        val holeX = leftX + 14.dp.toPx()
                        drawCircle(
                            color = cutoutDotColor,
                            radius = holeRadius,
                            center = androidx.compose.ui.geometry.Offset(holeX, holeY)
                        )
                    }
                }
            }

            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearancePage(
    settings: IslandSettings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Appearance & Feedback", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = AppIcons.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                IslandStylePicker(
                    selectedStyle = settings.islandStyle,
                    onSelect = { style -> onUpdateSettings { it.copy(islandStyle = style) } }
                )
            }

            item {
                SettingsCardItem(position = GroupPosition.SINGLE, isActive = settings.liquidGlassCards) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text("Liquid Glass Cards", fontWeight = FontWeight.SemiBold) },
                        supportingContent = {
                            Text("Expanded cards fade from black to clear over a blur of what's behind them. The pill stays solid.")
                        },
                        leadingContent = {
                            Icon(AppIcons.BlurOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        trailingContent = {
                            Switch(
                                checked = settings.liquidGlassCards,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings { it.copy(liquidGlassCards = enabled) }
                                }
                            )
                        }
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // V6.1: Off, Auto (dark wallpaper or night mode) or Always
                    val outlineActive = settings.keylineMode != KeylineMode.OFF
                    SettingsCardItem(position = if (outlineActive) GroupPosition.TOP else GroupPosition.SINGLE, isActive = outlineActive) {
                        Column {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text("Island Outline", fontWeight = FontWeight.SemiBold) },
                                supportingContent = {
                                    Text(
                                        when (settings.keylineMode) {
                                            KeylineMode.OFF -> "No line: the black island blends into the camera."
                                            KeylineMode.AUTO -> "A thin line on dark wallpapers and in dark mode."
                                            KeylineMode.ALWAYS -> "A thin line around the island at all times."
                                        }
                                    )
                                },
                                leadingContent = {
                                    Icon(AppIcons.CropSquare, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            )
                            val modes = KeylineMode.entries
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                            ) {
                                modes.forEachIndexed { i, mode ->
                                    SegmentedButton(
                                        selected = settings.keylineMode == mode,
                                        onClick = { onUpdateSettings { it.copy(keylineMode = mode) } },
                                        shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                                        label = {
                                            Text(
                                                when (mode) {
                                                    KeylineMode.OFF -> "Off"
                                                    KeylineMode.AUTO -> "Auto"
                                                    KeylineMode.ALWAYS -> "Always"
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (outlineActive) {
                        SettingsCardItem(position = GroupPosition.BOTTOM) {
                            SliderSettingItem(
                                label = "Outline Thickness",
                                value = settings.outlineThicknessDp,
                                unit = "dp",
                                valueRange = 0.5f..4.0f,
                                onCommit = { onUpdateSettings { s -> s.copy(outlineThicknessDp = (it * 10).roundToInt() / 10f) } }
                            )
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsCardItem(position = GroupPosition.TOP, isActive = settings.bubbleEffectEnabled) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Bubble Effect", fontWeight = FontWeight.SemiBold) },
                            leadingContent = {
                                Icon(AppIcons.RoundedCorner, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.bubbleEffectEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateSettings { it.copy(bubbleEffectEnabled = enabled) }
                                    }
                                )
                            }
                        )
                    }

                    SettingsCardItem(position = GroupPosition.MIDDLE, isActive = settings.alwaysShowPill) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Always Show Pill", fontWeight = FontWeight.SemiBold) },
                            leadingContent = {
                                Icon(AppIcons.FitScreen, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.alwaysShowPill,
                                    onCheckedChange = { alwaysShow ->
                                        onUpdateSettings { it.copy(alwaysShowPill = alwaysShow) }
                                    }
                                )
                            }
                        )
                    }

                    SettingsCardItem(position = GroupPosition.MIDDLE, isActive = settings.hapticsEnabled) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Vibration", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("Every vibration from Droidbubble: taps on the island, new alerts, and the ticks in these settings.") },
                            leadingContent = {
                                Icon(AppIcons.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.hapticsEnabled,
                                    onCheckedChange = { haptics ->
                                        onUpdateSettings { it.copy(hapticsEnabled = haptics) }
                                    }
                                )
                            }
                        )
                    }

                    SettingsCardItem(position = GroupPosition.MIDDLE, isActive = settings.showInLandscape) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Show in Landscape", fontWeight = FontWeight.SemiBold) },
                            leadingContent = {
                                Icon(AppIcons.ScreenRotation, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.showInLandscape,
                                    onCheckedChange = { inLandscape ->
                                        onUpdateSettings { it.copy(showInLandscape = inLandscape) }
                                    }
                                )
                            }
                        )
                    }

                    // A6.2: what shows over games, the camera and fullscreen video
                    SettingsCardItem(position = GroupPosition.BOTTOM, isActive = settings.fullscreenPolicy != IslandSettings.FULLSCREEN_ALWAYS) {
                        Column {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text("In Fullscreen", fontWeight = FontWeight.SemiBold) },
                                supportingContent = {
                                    Text(
                                        when (settings.fullscreenPolicy) {
                                            IslandSettings.FULLSCREEN_CALLS_ALARMS -> "Only calls and alarms over games, the camera and videos."
                                            IslandSettings.FULLSCREEN_HIDE -> "Nothing over games, the camera and videos."
                                            else -> "Everything shows, as usual."
                                        }
                                    )
                                },
                                leadingContent = {
                                    Icon(AppIcons.FitScreen, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            )
                            val policies = listOf(
                                IslandSettings.FULLSCREEN_ALWAYS to "Everything",
                                IslandSettings.FULLSCREEN_CALLS_ALARMS to "Calls & alarms",
                                IslandSettings.FULLSCREEN_HIDE to "Nothing",
                            )
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                            ) {
                                policies.forEachIndexed { i, (value, label) ->
                                    SegmentedButton(
                                        selected = settings.fullscreenPolicy == value,
                                        onClick = { onUpdateSettings { it.copy(fullscreenPolicy = value) } },
                                        shape = SegmentedButtonDefaults.itemShape(i, policies.size),
                                        label = { Text(label, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Media Player Customisation",
                    icon = AppIcons.MusicNote
                )
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsCardItem(position = GroupPosition.SINGLE, isActive = settings.blurredAlbumArtBackground) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Blurred Album Art Background", fontWeight = FontWeight.SemiBold) },
                            leadingContent = {
                                Icon(AppIcons.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.blurredAlbumArtBackground,
                                    onCheckedChange = { blurred ->
                                        onUpdateSettings { it.copy(blurredAlbumArtBackground = blurred) }
                                    }
                                )
                            }
                        )
                    }
                }
            }

            item {
                AnimationCurveEditor(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    islandRunning = settings.isEnabled
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessibilityPage(
    settings: IslandSettings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Accessibility", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = AppIcons.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // D2.2: on by default
                    SettingsCardItem(position = GroupPosition.TOP, isActive = settings.peekNewMessages) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Peek at New Messages", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("A new message opens its card for a moment, then shrinks back to the pill. Touch it to keep it open") },
                            leadingContent = {
                                Icon(AppIcons.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.peekNewMessages,
                                    onCheckedChange = { peek ->
                                        onUpdateSettings { it.copy(peekNewMessages = peek) }
                                    }
                                )
                            }
                        )
                    }

                    SettingsCardItem(position = GroupPosition.MIDDLE, isActive = settings.autoDismissNotifications) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Auto-Dismiss Notifications", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("Dismiss notification cards automatically after 3 seconds") },
                            leadingContent = {
                                Icon(AppIcons.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.autoDismissNotifications,
                                    onCheckedChange = { autoDismiss ->
                                        onUpdateSettings { it.copy(autoDismissNotifications = autoDismiss) }
                                    }
                                )
                            }
                        )
                    }

                    SettingsCardItem(position = GroupPosition.MIDDLE, isActive = settings.dismissMediaOnPause) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Dismiss on Pause", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("Automatically hide the media player island when playback is paused") },
                            leadingContent = {
                                Icon(AppIcons.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.dismissMediaOnPause,
                                    onCheckedChange = { dismiss ->
                                        onUpdateSettings { it.copy(dismissMediaOnPause = dismiss) }
                                    }
                                )
                            }
                        )
                    }

                    SettingsCardItem(position = GroupPosition.BOTTOM, isActive = settings.hideOnLockScreen) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Hide on Lock Screen", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("Do not show the island when the phone is locked, even if an activity is active") },
                            leadingContent = {
                                Icon(AppIcons.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.hideOnLockScreen,
                                    onCheckedChange = { hide ->
                                        onUpdateSettings { it.copy(hideOnLockScreen = hide) }
                                    }
                                )
                            }
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsCardItem(position = GroupPosition.TOP, isActive = settings.highContrast) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("High Contrast", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("Brighter text and buttons, and an outline around the island") },
                            leadingContent = {
                                Icon(AppIcons.Contrast, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.highContrast,
                                    onCheckedChange = { on -> onUpdateSettings { it.copy(highContrast = on) } }
                                )
                            }
                        )
                    }
                    SettingsCardItem(position = GroupPosition.MIDDLE, isActive = settings.reduceMotion) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Reduce Motion", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("No bounces or shakes: the island moves without overshoot and content fades. Also on when Android's animations are turned off.") },
                            leadingContent = {
                                Icon(AppIcons.Animation, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.reduceMotion,
                                    onCheckedChange = { on -> onUpdateSettings { it.copy(reduceMotion = on) } }
                                )
                            }
                        )
                    }
                    SettingsCardItem(position = GroupPosition.MIDDLE, isActive = settings.swipeResistance) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Swipe Resistance", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("Screen recording and download cards move slower under your finger, so they aren't swiped away by accident. Off: every card follows your finger.") },
                            leadingContent = {
                                Icon(AppIcons.Swipe, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.swipeResistance,
                                    onCheckedChange = { on -> onUpdateSettings { it.copy(swipeResistance = on) } }
                                )
                            }
                        )
                    }
                    SettingsCardItem(position = GroupPosition.MIDDLE, isActive = settings.spokenAlerts) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Spoken Alerts", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("Reads \"Time's up\", alarms and who's calling aloud. Stays quiet in silent and vibrate mode, and while TalkBack is on (TalkBack announces these instead).") },
                            leadingContent = {
                                Icon(AppIcons.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.spokenAlerts,
                                    onCheckedChange = { on -> onUpdateSettings { it.copy(spokenAlerts = on) } }
                                )
                            }
                        )
                    }
                    // A2.4: "+N" beside the bubble
                    SettingsCardItem(position = GroupPosition.BOTTOM, isActive = settings.showOverflowCounter) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Show +N Counter", fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("When more activities are running than the island can show, a small \"+2\" sits beside the bubble. Tap it to see the next one.") },
                            leadingContent = {
                                Icon(AppIcons.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            trailingContent = {
                                Switch(
                                    checked = settings.showOverflowCounter,
                                    onCheckedChange = { on -> onUpdateSettings { it.copy(showOverflowCounter = on) } }
                                )
                            }
                        )
                    }
                }
            }

            item {
                CrashReportItem()
            }
        }
    }
}

/** Shows the last crash (if any) so it can be copied into a bug report, then cleared. */
@Composable
private fun CrashReportItem() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var report by remember { mutableStateOf(com.droidbubble.app.util.CrashLog.read(context)) }
    val crash = report ?: return
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    SettingsCardItem(position = GroupPosition.SINGLE, isActive = true) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text("Last crash report", fontWeight = FontWeight.SemiBold) },
            supportingContent = {
                Text(crash.lineSequence().drop(4).firstOrNull { it.isNotBlank() } ?: crash.lineSequence().first(), maxLines = 2)
            },
            leadingContent = {
                Icon(AppIcons.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
            trailingContent = {
                Row {
                    TextButton(onClick = {
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(crash))
                        android.widget.Toast.makeText(context, "Crash report copied", android.widget.Toast.LENGTH_SHORT).show()
                    }) { Text("Copy") }
                    TextButton(onClick = {
                        com.droidbubble.app.util.CrashLog.clear(context)
                        report = null
                    }) { Text("Clear") }
                }
            }
        )
    }
}


/**
 * D5.2: the user's four motion curves by feel. Duration and Bounce are what's stored (D5.1); the
 * preview plots the spring the island runs (speed² included) and prints its settle time and
 * overshoot. The sliders move the preview live and write once, when the drag ends.
 */
@Composable
fun AnimationCurveEditor(
    settings: IslandSettings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    islandRunning: Boolean = true
) {
    val targets = CurveTarget.entries
    var selected by remember { mutableStateOf(CurveTarget.EXPAND) }
    val curve = selected.curveOf(settings)
    val isDefault = curve == selected.droid
    val speed = islandSpeed(settings)
    val speedText = String.format(Locale.US, "%.1f", speed).removeSuffix(".0")
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val travelDp = selected.travelDp(settings, screenWidthDp)
    val reduced = com.droidbubble.app.island.motion.rememberMotionTier(settings.reduceMotion) ==
        com.droidbubble.app.island.motion.MotionTier.REDUCED
    val view = LocalView.current
    // D5.3: the preset the eight stored fields equal exactly; null shows "Custom"
    val preset = com.droidbubble.app.model.MotionPreset.detect(settings)
    val scope = rememberCoroutineScope()
    var tryJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    // What the sliders show while a finger is on them; the stored curve otherwise
    var liveDuration by remember(selected, curve.duration) { mutableFloatStateOf(curve.duration) }
    var liveBounce by remember(selected, curve.bounce) { mutableFloatStateOf(curve.bounce) }
    val readout = remember(liveDuration, liveBounce, speed, travelDp) {
        SpringReadout.of(liveDuration, liveBounce, speed, travelDp)
    }

    fun setCurve(c: com.droidbubble.app.model.Curve) {
        val target = selected
        onUpdateSettings { target.withCurve(it, c) }
    }
    fun round2(v: Float) = (v * 100f).roundToInt() / 100f

    SettingsCardItem(position = GroupPosition.SINGLE) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(AppIcons.Animation, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(16.dp))
                Text("Animation Curves", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = { setCurve(selected.droid) }, enabled = !isDefault) {
                    Icon(AppIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
            }
            Spacer(Modifier.height(10.dp))

            // D5.3: Calm / Droid / Lively set all four curves at once; any manual edit reads Custom
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                com.droidbubble.app.model.MotionPreset.entries.forEach { p ->
                    FilterChip(
                        selected = preset == p,
                        onClick = { onUpdateSettings { p.applyTo(it) } },
                        label = { Text(p.label, fontWeight = FontWeight.Medium) }
                    )
                }
                if (preset == null) {
                    // Not a button: it only says the curves match no preset
                    FilterChip(
                        selected = true,
                        onClick = {},
                        label = { Text("Custom", fontWeight = FontWeight.Medium) }
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = {
                        val previous = tryJob
                        tryJob = scope.launch {
                            previous?.cancelAndJoin()
                            tryMotionOnIsland()
                        }
                    },
                    enabled = islandRunning,
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text("Try on island")
                }
            }
            Spacer(Modifier.height(10.dp))

            // Expand / Collapse / Appear / Split, matching the screen record & live progress cards.
            // The selected one changes only its color and fill, so no label changes width.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                targets.forEachIndexed { i, target ->
                    val isSelected = selected == target
                    val shape = when (i) {
                        0 -> RoundedCornerShape(
                            topStart = 14.dp,
                            bottomStart = 14.dp,
                            topEnd = 4.dp,
                            bottomEnd = 4.dp
                        )
                        targets.size - 1 -> RoundedCornerShape(
                            topStart = 4.dp,
                            bottomStart = 4.dp,
                            topEnd = 14.dp,
                            bottomEnd = 14.dp
                        )
                        else -> RoundedCornerShape(4.dp)
                    }

                    FilledTonalButton(
                        onClick = { selected = target },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        shape = shape,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text(
                            text = target.label,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            if (reduced) {
                Text(
                    "Reduced motion is on, so the island uses gentle fades",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
                Spacer(Modifier.height(10.dp))
            }

            val lineColor = MaterialTheme.colorScheme.primary
            val guideColor = MaterialTheme.colorScheme.outlineVariant
            val plotSeconds = readout.plotSeconds
            Box(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f))
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val padX = 14.dp.toPx()
                    val padY = 22.dp.toPx()
                    val w = size.width - padX * 2
                    val h = size.height - padY * 2
                    val maxV = 1.5f
                    val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    val targetY = padY + h * (1f - 1f / maxV)
                    drawLine(guideColor, androidx.compose.ui.geometry.Offset(padX, targetY), androidx.compose.ui.geometry.Offset(padX + w, targetY), strokeWidth = 1.5f, pathEffect = dash)
                    val baseY = padY + h
                    drawLine(guideColor, androidx.compose.ui.geometry.Offset(padX, baseY), androidx.compose.ui.geometry.Offset(padX + w, baseY), strokeWidth = 1.5f)
                    val path = androidx.compose.ui.graphics.Path()
                    val n = 80
                    for (i in 0..n) {
                        val tt = i / n.toFloat()
                        val v = readout.step(tt * plotSeconds).toFloat().coerceIn(0f, maxV)
                        val x = padX + w * tt
                        val y = padY + h * (1f - v / maxV)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path, lineColor,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 3.dp.toPx(),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            join = androidx.compose.ui.graphics.StrokeJoin.Round
                        )
                    )
                }
            }
            // The time axis, in seconds, under the plot's ends and middle
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 34.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(0.0, plotSeconds / 2.0, plotSeconds).forEach { t ->
                    Text(
                        if (t == 0.0) "0 s" else String.format(Locale.US, "%.2f s", t),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                buildString {
                    append(String.format(Locale.US, "Settles in %.2f s", readout.settleSeconds))
                    append(" · ")
                    if (readout.overshootDp < 0.05) append("no overshoot")
                    else append(String.format(Locale.US, "overshoot %.1f dp", readout.overshootDp))
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )

            SliderSettingItemPct(
                label = "Duration",
                valueText = { d -> String.format(Locale.US, "%.2f s at %s× speed", d / speed, speedText) },
                spokenValue = { d -> String.format(Locale.US, "%.2f seconds at current speed", d / speed) },
                value = curve.duration,
                valueRange = com.droidbubble.app.model.CurveMigration.MIN_DURATION..com.droidbubble.app.model.CurveMigration.MAX_DURATION,
                onValueChange = { liveDuration = it },
                onCommit = { d -> setCurve(com.droidbubble.app.model.Curve(round2(d), curve.bounce)) }
            )
            SliderSettingItemPct(
                label = "Bounce",
                valueText = { b -> bounceLabel(b) },
                spokenValue = { b -> bounceLabel(b) },
                value = curve.bounce,
                valueRange = com.droidbubble.app.model.CurveMigration.MIN_BOUNCE..com.droidbubble.app.model.CurveMigration.MAX_BOUNCE,
                onValueChange = { b ->
                    // A tick when the finger crosses the 0.4 soft cap
                    if ((liveBounce < BOUNCE_SOFT_CAP) != (b < BOUNCE_SOFT_CAP)) {
                        if (settings.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    liveBounce = b
                },
                onCommit = { b -> setCurve(com.droidbubble.app.model.Curve(curve.duration, round2(b))) }
            )
        }
    }
}

/**
 * D5.3's "Try on island": a demo timer appears, the island expands, and after 1.5 s collapses,
 * so a preset's motion can be judged on the real island. Cleans up if cancelled.
 */
private suspend fun tryMotionOnIsland() {
    try {
        com.droidbubble.app.island.LiveActivityTester.show(com.droidbubble.app.island.LiveActivityTester.Demo.TIMER)
        kotlinx.coroutines.delay(800)
        com.droidbubble.app.island.IslandStateManager.expand()
        kotlinx.coroutines.delay(1500)
        com.droidbubble.app.island.IslandStateManager.collapse()
        // Let the collapse finish before the demo activity goes away
        kotlinx.coroutines.delay(900)
    } finally {
        kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
            com.droidbubble.app.island.IslandStateManager.collapse()
            com.droidbubble.app.island.LiveActivityTester.clear()
        }
    }
}

/** Bounce above this is more than the island's own curves use (research 03's soft cap). */
private const val BOUNCE_SOFT_CAP = 0.4f

@Composable
private fun SliderSettingItemPct(
    label: String,
    valueText: (Float) -> String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    /** What TalkBack reads after the label; null: the slider's own percentage. */
    spokenValue: ((Float) -> String)? = null,
    /** Follows the finger (the setting itself is only written by [onCommit]). */
    onValueChange: (Float) -> Unit = {},
    onCommit: (Float) -> Unit
) {
    // B8.7: as SliderSettingItem, the setting is written once when the drag ends
    var dragValue by remember(value) { mutableFloatStateOf(value) }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(valueText(dragValue), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
        Slider(
            value = dragValue,
            onValueChange = { dragValue = it; onValueChange(it) },
            onValueChangeFinished = { onCommit(dragValue) },
            valueRange = valueRange,
            modifier = Modifier
                .height(28.dp)
                .semantics {
                    contentDescription = label
                    if (spokenValue != null) stateDescription = spokenValue(dragValue)
                }
        )
    }
}
