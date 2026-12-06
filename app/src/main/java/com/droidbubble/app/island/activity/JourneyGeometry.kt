package com.droidbubble.app.island.activity

/**
 * A3.5: where the journey bar's parts sit, in pixels. Pure maths, no Compose, so it can be tested
 * on the JVM. Positions are in screen coordinates (0 is the left edge). In RTL the first segment is
 * at the right and progress grows leftwards, so every span is mirrored.
 *
 * The segments share `widthPx - gaps` in proportion to their lengths, with [gapPx] between
 * neighbours. A progress value (in the same units as the lengths) is placed inside its own segment,
 * so the tracker and the points line up with the gaps.
 */
class JourneyGeometry(
    lengths: List<Int>,
    val widthPx: Float,
    val gapPx: Float,
    val rtl: Boolean,
) {
    /** A horizontal range, `start <= end`, in screen px. */
    data class Span(val start: Float, val end: Float) {
        val width: Float get() = end - start
    }

    /** Segment lengths with non-positive ones kept at 0 (they get no width). */
    private val units = lengths.map { it.coerceAtLeast(0) }

    /** The sum of the lengths: the unit count of the whole bar. */
    val total: Int = units.sum()

    // Spans in logical (left to right) order, before mirroring
    private val logical: List<Span> = run {
        val n = units.size
        if (n == 0 || total <= 0 || widthPx <= 0f) return@run units.map { Span(0f, 0f) }
        val gaps = gapPx.coerceAtLeast(0f) * (n - 1)
        val usable = (widthPx - gaps).coerceAtLeast(0f)
        // Squeeze the gaps if they would take the whole bar
        val gap = if (gaps > widthPx) widthPx / (n - 1).coerceAtLeast(1) else gapPx.coerceAtLeast(0f)
        var x = 0f
        units.map { len ->
            val w = usable * len / total
            Span(x, x + w).also { x += w + gap }
        }
    }

    private fun mirror(s: Span) = Span(widthPx - s.end, widthPx - s.start)
    private fun mirror(x: Float) = widthPx - x

    /** One span per segment, in the order the lengths were given (first segment first). */
    val segments: List<Span> = if (rtl) logical.map(::mirror) else logical

    /**
     * The x of [progress] units (clamped to 0..[total]). On a boundary it is the end of the earlier
     * segment, so a tracker at exactly a milestone sits at the end of the segment it just finished.
     */
    fun xAt(progress: Int): Float {
        if (units.isEmpty() || total <= 0 || widthPx <= 0f) return if (rtl) widthPx else 0f
        val p = progress.coerceIn(0, total)
        var before = 0
        var x = logical.first().start
        for (i in units.indices) {
            val len = units[i]
            if (len == 0) continue
            val s = logical[i]
            if (p <= before + len) {
                x = s.start + s.width * (p - before) / len
                return if (rtl) mirror(x) else x
            }
            before += len
            x = s.end
        }
        return if (rtl) mirror(x) else x
    }

    /** The x of each milestone point, for positions in the same units as the lengths. */
    fun pointXs(positions: List<Int>): List<Float> = positions.map(::xAt)

    /**
     * The filled part of every segment for [progress]: from the segment's start side to the
     * progress, empty (zero width, at the start side) for segments not reached yet.
     */
    fun filled(progress: Int): List<Span> {
        val p = progress.coerceIn(0, total.coerceAtLeast(0))
        var before = 0
        return units.indices.map { i ->
            val len = units[i]
            val s = segments[i]
            val fillUnits = (p - before).coerceIn(0, len)
            before += len
            val startX = if (rtl) s.end else s.start
            if (len == 0 || fillUnits == 0) {
                Span(startX, startX)
            } else {
                val w = s.width * fillUnits / len
                if (rtl) Span(s.end - w, s.end) else Span(s.start, s.start + w)
            }
        }
    }
}
