package com.droidbubble.app.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Modifier

/** C2.3: each page reset changes only its own fields, and Undo puts them back exactly. */
class SettingsDefaultsTest {

    private val dimensionFields = setOf(
        "widthDp", "heightDp", "topOffsetDp", "horizontalOffsetDp", "autoCalibrate", "topOffsetDeltaDp",
        "horizontalOffsetDeltaDp", "heightDeltaDp", "isLeftCutout", "expandedScale", "animationSpeed",
    )
    private val appearanceFields = setOf(
        "islandStyle", "liquidGlassCards", "keylineMode", "outlineColorArgb", "outlineThicknessDp",
        "bubbleEffectEnabled", "alwaysShowPill", "hapticsEnabled", "showInLandscape", "blurredAlbumArtBackground",
        "expandDuration", "expandBounce", "collapseDuration", "collapseBounce", "appearDuration", "appearBounce",
        "splitDuration", "splitBounce",
    )

    /** Every field different from its default. */
    private val custom = IslandSettings(
        isEnabled = false, widthDp = 222, heightDp = 40, topOffsetDp = 20, horizontalOffsetDp = 7,
        autoCalibrate = false, topOffsetDeltaDp = 3f, horizontalOffsetDeltaDp = -2f, heightDeltaDp = 1f,
        calibrationMigrated = true, liquidGlassCards = true, isLeftCutout = true, keylineMode = KeylineMode.ALWAYS,
        outlineColorArgb = 0x11223344, outlineThicknessDp = 3f, expandedScale = 1.3f, hapticsEnabled = false,
        showCalls = false, showNotifications = true, showInLandscape = true, muteMode = true, animationSpeed = 1.5f,
        blockedPackages = setOf("a"), priorityApps = setOf("b"), bubbleEffectEnabled = false, alwaysShowPill = true,
        blurredAlbumArtBackground = true, expandDuration = 0.9f, expandBounce = 0.3f, collapseDuration = 0.8f,
        collapseBounce = 0.2f, appearDuration = 0.7f, appearBounce = 0.25f, splitDuration = 0.6f, splitBounce = 0.15f,
        featurePriorities = listOf("MEDIA", "CALL"), islandStyle = IslandSettings.STYLE_NOTCH,
        pausedUntilEpochMs = 99L,
    )

    private val fields = IslandSettings::class.java.declaredFields
        .filter { !Modifier.isStatic(it.modifiers) }
        .onEach { it.isAccessible = true }

    private fun changed(a: IslandSettings, b: IslandSettings): Set<String> =
        fields.filter { it.get(a) != it.get(b) }.map { it.name }.toSet()

    @Test
    fun dimensionsReset_touchesOnlyItsFields() {
        val reset = custom.withDefaultDimensions()
        assertEquals(dimensionFields, changed(custom, reset))
        val d = IslandSettings()
        dimensionFields.forEach { f -> assertEquals(f, prop(d, f), prop(reset, f)) }
        assertEquals("undo restores exactly", custom, reset.withDimensionsFrom(custom))
    }

    @Test
    fun appearanceReset_touchesOnlyItsFields() {
        val reset = custom.withDefaultAppearance()
        assertEquals(appearanceFields, changed(custom, reset))
        val d = IslandSettings()
        appearanceFields.forEach { f -> assertEquals(f, prop(d, f), prop(reset, f)) }
        assertEquals("undo restores exactly", custom, reset.withAppearanceFrom(custom))
    }

    private fun prop(s: IslandSettings, name: String) = fields.first { it.name == name }.get(s)
}
