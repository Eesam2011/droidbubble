package com.droidbubble.app.island.activity.adapters

import android.os.Build
import android.os.Bundle
import com.droidbubble.app.util.CrashLog

/**
 * A3.4: an Android 16 ProgressStyle as plain data. Segment and point colours are ARGB ints, or
 * null when the app set none. The tracker, start and end icons are not carried: the parser below
 * only reads the keys it lists.
 */
data class ProgressJourney(
    val segments: List<Segment>,
    val points: List<Point>,
    val progress: Int,
    val max: Int,
    val indeterminate: Boolean,
    val styledByProgress: Boolean,
) {
    data class Segment(val length: Int, val argb: Int?)
    data class Point(val position: Int, val argb: Int?)
}

/**
 * A3.4: the raw-key path (marked [M]: the keys are not public API). The public-API path through
 * `Notification.Builder.recoverBuilder` is deliberately left out: it needs a package context and
 * can only be checked on a device, so it is for the adapter to add if it wants it.
 *
 * `Bundle` returns null for a value of the wrong type instead of throwing, so a key that is
 * present but unreadable is detected with `containsKey`. Malformed input gives null and a
 * breadcrumb, never an exception. A missing segments key is not malformed: it just isn't a journey.
 */
object ProgressJourneyParser {

    const val KEY_SEGMENTS = "android.progressSegments"
    const val KEY_POINTS = "android.progressPoints"
    const val KEY_STYLED_BY_PROGRESS = "android.styledByProgress"
    const val KEY_PROGRESS = "android.progress"
    const val KEY_PROGRESS_MAX = "android.progressMax"
    const val KEY_INDETERMINATE = "android.progressIndeterminate"

    private const val TAG = "journey"

    fun parse(extras: Bundle?): ProgressJourney? {
        if (extras == null) return null
        return runCatching { parseUnsafe(extras) }.getOrElse {
            CrashLog.breadcrumb(TAG, "unreadable: ${it.javaClass.simpleName}")
            null
        }
    }

    private fun parseUnsafe(extras: Bundle): ProgressJourney? {
        if (!extras.containsKey(KEY_SEGMENTS)) return null
        val rawSegments = bundles(extras, KEY_SEGMENTS) ?: return malformed("segments are not bundles")
        val segments = ArrayList<ProgressJourney.Segment>(rawSegments.size)
        for (b in rawSegments) {
            val length = b.getInt("length", -1)
            if (length <= 0) return malformed("segment length")
            segments += ProgressJourney.Segment(length, argb(b))
        }
        if (segments.isEmpty()) return malformed("no segments")

        val points = ArrayList<ProgressJourney.Point>()
        if (extras.containsKey(KEY_POINTS)) {
            val rawPoints = bundles(extras, KEY_POINTS) ?: return malformed("points are not bundles")
            for (b in rawPoints) {
                val position = b.getInt("position", -1)
                if (position < 0) return malformed("point position")
                points += ProgressJourney.Point(position, argb(b))
            }
        }

        val total = segments.sumOf { it.length }
        val max = extras.getInt(KEY_PROGRESS_MAX, 0).takeIf { it > 0 } ?: total
        return ProgressJourney(
            segments = segments,
            points = points,
            progress = extras.getInt(KEY_PROGRESS, 0).coerceAtLeast(0),
            max = max,
            indeterminate = extras.getBoolean(KEY_INDETERMINATE, false),
            styledByProgress = extras.getBoolean(KEY_STYLED_BY_PROGRESS, false),
        )
    }

    private fun malformed(why: String): ProgressJourney? {
        CrashLog.breadcrumb(TAG, "malformed: $why")
        return null
    }

    private fun argb(b: Bundle): Int? = if (b.containsKey("color")) b.getInt("color") else null

    /**
     * The bundles under [key], whether the app stored a list or an array. Null if the value is of
     * another type or holds anything that is not a Bundle.
     */
    private fun bundles(extras: Bundle, key: String): List<Bundle>? {
        val list: List<Any?>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelableArrayList(key, Bundle::class.java)
                ?: extras.getParcelableArray(key, Bundle::class.java)?.toList()
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelableArrayList<android.os.Parcelable>(key)
                ?: @Suppress("DEPRECATION") extras.getParcelableArray(key)?.toList()
        }
        if (list == null || list.any { it !is Bundle }) return null
        return list.filterIsInstance<Bundle>()
    }
}
