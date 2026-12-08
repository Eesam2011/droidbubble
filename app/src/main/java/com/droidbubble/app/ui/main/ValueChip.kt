package com.droidbubble.app.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp

/**
 * C5.4: the slider's value chip. Tabular figures, and a minimum width measured once from the
 * widest of [templates] (the values at the ends of the range), so the chip keeps its width and
 * place while you drag. The look is the chip's existing one.
 */
@Composable
fun ValueChip(text: String, templates: List<String>, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val minWidth = remember(templates, style, density) {
        val widest = templates.maxOfOrNull { measurer.measure(it, style).size.width } ?: 0
        with(density) { widest.toDp() }
    }
    Box(
        modifier = modifier
            .testTag(VALUE_CHIP_TAG)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .widthIn(min = minWidth),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = style, color = MaterialTheme.colorScheme.primary, maxLines = 1)
    }
}

const val VALUE_CHIP_TAG = "value_chip"
