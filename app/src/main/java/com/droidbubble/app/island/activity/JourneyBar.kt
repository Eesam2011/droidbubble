package com.droidbubble.app.island.activity

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.droidbubble.app.island.IslandTokens
import com.droidbubble.app.island.activity.adapters.ProgressJourney

/**
 * A3.5: an Android 16 ProgressStyle journey drawn in the place of the single bar: the app's
 * coloured segments on the glass track, milestone dots, filled up to the progress. Same position
 * and height as the bar it replaces (the caller sizes it). Shown only while
 * IslandFlags.journeyBar is on.
 *
 * Segment colours come from the app, lifted towards white when too dark to read on black (a
 * temporary clamp until V5's rule is shared); no colour of our own. The tracker icon isn't drawn:
 * the parser doesn't carry the icons yet.
 *
 * [progress] is 0..1 of the whole journey (the caller's existing spring).
 */
@Composable
fun JourneyBar(journey: ProgressJourney, progress: () -> Float, accent: Color, track: Color, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Spacer(
        modifier.drawWithCache {
            val geometry = JourneyGeometry(journey.segments.map { it.length }, size.width, 2.dp.toPx(), rtl)
            val radius = CornerRadius(size.height / 2f)
            val colors = journey.segments.map { s -> readable(s.argb?.let { Color(it) } ?: accent) }
            val dot = size.height * 0.9f
            onDrawBehind {
                val units = (progress().coerceIn(0f, 1f) * geometry.total).toInt()
                geometry.segments.forEach { span ->
                    drawRoundRect(track, topLeft = Offset(span.start, 0f), size = Size(span.width, size.height), cornerRadius = radius)
                }
                geometry.filled(units).forEachIndexed { i, span ->
                    if (span.width > 0f) {
                        drawRoundRect(colors[i], topLeft = Offset(span.start, 0f), size = Size(span.width, size.height), cornerRadius = radius)
                    }
                }
                geometry.pointXs(journey.points.map { it.position }).forEachIndexed { i, x ->
                    val c = journey.points[i].argb?.let { readable(Color(it)) } ?: IslandTokens.TextBody
                    drawCircle(c, radius = dot / 2f, center = Offset(x, size.height / 2f))
                }
            }
        }
    )
}

/** Too dark to read on the black island: lift it towards white. */
private fun readable(c: Color): Color = if (c.luminance() < 0.18f) lerp(c, Color.White, 0.45f) else c
