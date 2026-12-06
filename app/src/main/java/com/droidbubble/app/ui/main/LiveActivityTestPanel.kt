package com.droidbubble.app.ui.main

import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.droidbubble.app.island.motion.MotionTier
import com.droidbubble.app.model.IslandSettings
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.droidbubble.app.island.LiveActivityTester
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.droidbubble.app.icons.AppIcons

/** Every test on its own page: the fake live activities, "+N", icon events and icon effects. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestLabPage(
    islandRunning: Boolean,
    settings: IslandSettings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Test Lab", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = AppIcons.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { LiveActivityTestPanel(islandRunning = islandRunning, settings = settings) }
        }
    }
}

/**
 * Settings card that shows fake live activities on the island (call, timer, Time's up, alarm,
 * recorder, download, ride, live update, flight, score) so each design can be checked without the
 * real apps. Their buttons work too.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveActivityTestPanel(islandRunning: Boolean, settings: IslandSettings = IslandSettings()) {
    var showIconEffects by remember { mutableStateOf(false) }
    var stack by remember { mutableStateOf(LiveActivityTester.stack) }
    var tierOverride by remember { mutableStateOf<MotionTier?>(null) }
    SettingsCardItem(position = GroupPosition.SINGLE) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (islandRunning) {
                    "Tap one to show it on the island. Buttons on the island work like the real thing."
                } else {
                    "Turn on the island first, then tap one to show it."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveActivityTester.Demo.entries.forEach { demo ->
                    FilledTonalButton(
                        onClick = { LiveActivityTester.show(demo) },
                        enabled = islandRunning,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(demo.label, fontWeight = FontWeight.Medium)
                    }
                }
                // A2.4: four kinds at once, so the island shows "+2"
                FilledTonalButton(
                    onClick = { LiveActivityTester.showOverflow() },
                    enabled = islandRunning,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+N (4 at once)", fontWeight = FontWeight.Medium)
                }
                OutlinedButton(
                    onClick = { LiveActivityTester.clear() },
                    enabled = islandRunning,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Clear", fontWeight = FontWeight.Medium)
                }
            }
            // A2.6: keep earlier tests on the island instead of replacing them
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Keep earlier tests", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Each test joins the ones already on the island instead of replacing them.") },
                trailingContent = {
                    Switch(checked = stack, onCheckedChange = { stack = it; LiveActivityTester.stack = it })
                }
            )
            // I4.2: events that make the island's own icons react
            Text(
                text = "Icon events on the island",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 16.dp)
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveActivityTester.IconDemo.entries.forEach { demo ->
                    FilledTonalButton(
                        onClick = { LiveActivityTester.show(demo) },
                        enabled = islandRunning,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(demo.label, fontWeight = FontWeight.Medium)
                    }
                }
            }
            // I4.1: preview and tune every icon effect (works with the island off too)
            OutlinedButton(
                onClick = { showIconEffects = !showIconEffects },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Text(if (showIconEffects) "Hide icon effects" else "Icon effects", fontWeight = FontWeight.Medium)
            }
            if (showIconEffects) {
                IconEffectCatalog(settings, tierOverride, onTierOverride = { tierOverride = it })
            }
        }
    }
}

/**
 * V1.3: debug builds only. Draws a thin red ring where the camera was measured, to check on a
 * phone that the pill sits on the lens. Not stored: it resets when the app restarts.
 */
@Composable
fun CameraOutlineSwitch() {
    val on by com.droidbubble.app.island.IslandStateManager.showCameraOutline.collectAsState()
    SettingsCardItem(position = GroupPosition.SINGLE) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text("Show camera outline", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("Debug only. A red ring where the camera was measured.") },
            trailingContent = { Switch(checked = on, onCheckedChange = { com.droidbubble.app.island.IslandStateManager.showCameraOutline.value = it }) }
        )
    }
}

/**
 * F5.4 (decision D7): debug builds only. Turns on the envelope window trial: an open card gets a
 * window around the cards instead of the whole screen, and a tap outside collapses it.
 */
@Composable
fun EnvelopeWindowTrialSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    SettingsCardItem(position = GroupPosition.SINGLE) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text("Envelope window (trial)", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("Debug only. The open card's window wraps the cards instead of the whole screen.") },
            trailingContent = { Switch(checked = checked, onCheckedChange = onCheckedChange) }
        )
    }
}
