package com.droidbubble.app.island.activity.adapters

import com.droidbubble.app.island.activity.text.Digits

/**
 * A3.6: the pure part of the navigation adapter. Splits a navigation notification into distance,
 * instruction and ETA without translating or rewording anything: every string returned is a
 * substring of the original text (digits are normalised only to find and measure the distance, and
 * that step keeps every index, so the original digits, such as Arabic-Indic ones, are what is shown).
 */
object NavigationParser {

    private val NAV_PACKAGES = setOf("com.google.android.apps.maps", "com.waze")
    private const val CATEGORY_NAVIGATION = "navigation"

    /** What a parse may read. [text] and [subText] are raw extras. */
    data class Input(
        val packageName: String,
        val category: String?,
        val ongoing: Boolean,
        val title: String?,
        val text: String?,
        val subText: String?,
        val shortCriticalText: String?,
    )

    data class Navigation(
        /** The distance exactly as written ("200 m", "٢٠٠ م"), or null. */
        val distanceText: String?,
        /** The same distance in metres, when the unit is one we know. */
        val distanceMeters: Int?,
        /** The turn instruction as written, or null. */
        val instruction: String?,
        /** ETA line as written: the sub-text, else a leftover text line; null if neither. */
        val etaText: String?,
        /** The compact trailing text: `shortCriticalText`, else [distanceText]. */
        val chipText: String?,
    )

    /** Navigation category or a known navigation package, and ongoing. */
    fun isNavigation(packageName: String, category: String?, ongoing: Boolean): Boolean =
        ongoing && (category == CATEGORY_NAVIGATION || packageName in NAV_PACKAGES)

    /** Null when [isNavigation] says no, or when nothing at all could be read. */
    fun parse(i: Input): Navigation? {
        if (!isNavigation(i.packageName, i.category, i.ongoing)) return null
        val title = i.title?.trim()?.takeIf { it.isNotEmpty() }
        val text = i.text?.trim()?.takeIf { it.isNotEmpty() }
        val sub = i.subText?.trim()?.takeIf { it.isNotEmpty() }
        val critical = i.shortCriticalText?.trim()?.takeIf { it.isNotEmpty() }

        val titleDistance = title?.let(::findDistance)
        val textDistance = text?.let(::findDistance)

        val distance: Found?
        val instruction: String?
        var leftover: String? = null
        when {
            // Older Maps: the title is only the distance, the text is the instruction
            titleDistance != null && titleDistance.whole -> {
                distance = titleDistance; instruction = text
            }
            // Maps today and the 16 Live Update: the title is the instruction, the text only the distance
            textDistance != null && textDistance.whole -> {
                distance = textDistance; instruction = title
            }
            // Waze: the distance sits inside the instruction; the text is another line (the arrival)
            titleDistance != null -> {
                distance = titleDistance; instruction = title; leftover = text
            }
            textDistance != null -> {
                distance = textDistance; instruction = title; leftover = null
            }
            else -> {
                distance = null; instruction = title; leftover = text
            }
        }
        val eta = sub ?: leftover
        val result = Navigation(
            distanceText = distance?.text,
            distanceMeters = distance?.meters,
            instruction = instruction,
            etaText = eta,
            chipText = critical ?: distance?.text,
        )
        return if (result.distanceText == null && result.instruction == null && result.etaText == null && result.chipText == null) null else result
    }

    private class Found(val text: String, val meters: Int?, val whole: Boolean)

    // Symbols and abbreviations only (m, km, mi, ft and the Arabic م, كم), never words. Digits are
    // ASCII here because the string was normalised first. [0-9], never \d (see Digits).
    private val DISTANCE = Regex(
        """(?<![\p{L}\p{N}])([0-9]+(?:[.,][0-9]+)?)\s*(km|mi|ft|m|كم|م)(?![\p{L}\p{N}])""",
        RegexOption.IGNORE_CASE,
    )

    private fun findDistance(original: String): Found? {
        val normalised = Digits.normalizeDigits(original)
        val m = DISTANCE.find(normalised) ?: return null
        // normalizeDigits maps one char to one char, so the same range is the original text
        val shown = original.substring(m.range.first, m.range.last + 1)
        val value = m.groupValues[1].replace(',', '.').toDoubleOrNull()
        val meters = value?.let {
            when (m.groupValues[2].lowercase()) {
                "km", "كم" -> it * 1000
                "mi" -> it * 1609.344
                "ft" -> it * 0.3048
                else -> it
            }.toInt()
        }
        val whole = m.range.first == 0 && m.range.last == original.length - 1
        return Found(shown, meters, whole)
    }
}
