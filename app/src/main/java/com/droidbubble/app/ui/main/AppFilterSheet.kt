package com.droidbubble.app.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.droidbubble.app.icons.AppIcons

/** C5.2: test tags of the per-app filter. */
object AppFilterTestTags {
    const val LIST = "app_filter_list"
    fun row(packageName: String) = "app_filter_row_$packageName"
}

/** C5.2: the main screen row's supporting text. */
fun appFilterSummary(blocked: Set<String>): String = when (blocked.size) {
    0 -> "All apps"
    1 -> "1 app hidden"
    else -> "${blocked.size} apps hidden"
}

/** C5.2: hidden apps first, then by name (the list already comes sorted by name). */
fun appFilterOrder(apps: List<AppItem>, blocked: Set<String>, query: String): List<AppItem> =
    apps.filter {
        query.isBlank() || it.appName.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
    }.sortedByDescending { it.packageName in blocked }

/**
 * C5.2: the per-app filter sheet's content. The switch reads [blocked] (the settings), not the
 * app list's snapshot, so it stays right after closing and reopening.
 */
@Composable
fun AppFilterSheetContent(
    apps: List<AppItem>,
    blocked: Set<String>,
    isLoading: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onToggle: (packageName: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(text = "Apps on the island", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Hidden apps don't show their notifications or live activities on the island. Music controls are set by the media player toggle.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search installed apps...") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading && apps.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        // Sorted once per open and per query, so a row doesn't jump while you toggle it
        val ordered = remember(apps, query) { appFilterOrder(apps, blocked, query) }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().height(400.dp).testTag(AppFilterTestTags.LIST),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(ordered, key = { it.packageName }) { app ->
                val shown = app.packageName !in blocked
                ListItem(
                    modifier = Modifier.testTag(AppFilterTestTags.row(app.packageName)),
                    headlineContent = { Text(app.appName, fontWeight = FontWeight.Medium) },
                    leadingContent = {
                        if (app.icon != null) {
                            val bitmap = remember(app.icon) { app.icon.toBitmap(96, 96) }
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(AppIcons.Apps, contentDescription = null, modifier = Modifier.size(36.dp))
                        }
                    },
                    trailingContent = {
                        Switch(
                            checked = shown,
                            onCheckedChange = { onToggle(app.packageName) },
                            modifier = Modifier.semantics { contentDescription = "Show ${app.appName} on the island" }
                        )
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
