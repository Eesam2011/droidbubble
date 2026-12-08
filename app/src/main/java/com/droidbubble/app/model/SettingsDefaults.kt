package com.droidbubble.app.model

/** C2.3: the single source of defaults is [IslandSettings]'s own constructor. */
private val DEFAULTS = IslandSettings()

/**
 * C2.3: the Dimensions page back to its defaults: "Fit to camera" on with zero fine-tune deltas
 * (V1), the manual size and offsets, the camera side, the expanded scale and the animation
 * speed. Nothing else changes (the V1 migration flag included).
 */
fun IslandSettings.withDefaultDimensions(): IslandSettings = copy(
    widthDp = DEFAULTS.widthDp,
    heightDp = DEFAULTS.heightDp,
    topOffsetDp = DEFAULTS.topOffsetDp,
    horizontalOffsetDp = DEFAULTS.horizontalOffsetDp,
    autoCalibrate = DEFAULTS.autoCalibrate,
    topOffsetDeltaDp = DEFAULTS.topOffsetDeltaDp,
    horizontalOffsetDeltaDp = DEFAULTS.horizontalOffsetDeltaDp,
    heightDeltaDp = DEFAULTS.heightDeltaDp,
    isLeftCutout = DEFAULTS.isLeftCutout,
    expandedScale = DEFAULTS.expandedScale,
    animationSpeed = DEFAULTS.animationSpeed,
)

/**
 * C2.3: the Appearance page back to its defaults: style, glass cards, the keyline, the toggles on
 * the page and the motion curves. Mute Mode, though shown there, is a behaviour and stays.
 */
fun IslandSettings.withDefaultAppearance(): IslandSettings = copy(
    islandStyle = DEFAULTS.islandStyle,
    liquidGlassCards = DEFAULTS.liquidGlassCards,
    keylineMode = DEFAULTS.keylineMode,
    outlineColorArgb = DEFAULTS.outlineColorArgb,
    outlineThicknessDp = DEFAULTS.outlineThicknessDp,
    bubbleEffectEnabled = DEFAULTS.bubbleEffectEnabled,
    alwaysShowPill = DEFAULTS.alwaysShowPill,
    hapticsEnabled = DEFAULTS.hapticsEnabled,
    showInLandscape = DEFAULTS.showInLandscape,
    blurredAlbumArtBackground = DEFAULTS.blurredAlbumArtBackground,
    expandDuration = DEFAULTS.expandDuration,
    expandBounce = DEFAULTS.expandBounce,
    collapseDuration = DEFAULTS.collapseDuration,
    collapseBounce = DEFAULTS.collapseBounce,
    appearDuration = DEFAULTS.appearDuration,
    appearBounce = DEFAULTS.appearBounce,
    splitDuration = DEFAULTS.splitDuration,
    splitBounce = DEFAULTS.splitBounce,
)

/** C2.3: a slider row's default, for the per-row Reset button. */
object SliderDefaults {
    val widthDp get() = DEFAULTS.widthDp.toFloat()
    val expandedScale get() = DEFAULTS.expandedScale
    val animationSpeed get() = DEFAULTS.animationSpeed
}

/** C2.3 Undo: this settings with the Dimensions page's fields taken from [before]. */
fun IslandSettings.withDimensionsFrom(before: IslandSettings): IslandSettings = copy(
    widthDp = before.widthDp,
    heightDp = before.heightDp,
    topOffsetDp = before.topOffsetDp,
    horizontalOffsetDp = before.horizontalOffsetDp,
    autoCalibrate = before.autoCalibrate,
    topOffsetDeltaDp = before.topOffsetDeltaDp,
    horizontalOffsetDeltaDp = before.horizontalOffsetDeltaDp,
    heightDeltaDp = before.heightDeltaDp,
    isLeftCutout = before.isLeftCutout,
    expandedScale = before.expandedScale,
    animationSpeed = before.animationSpeed,
)

/** C2.3 Undo: this settings with the Appearance page's fields taken from [before]. */
fun IslandSettings.withAppearanceFrom(before: IslandSettings): IslandSettings = copy(
    islandStyle = before.islandStyle,
    liquidGlassCards = before.liquidGlassCards,
    keylineMode = before.keylineMode,
    outlineColorArgb = before.outlineColorArgb,
    outlineThicknessDp = before.outlineThicknessDp,
    bubbleEffectEnabled = before.bubbleEffectEnabled,
    alwaysShowPill = before.alwaysShowPill,
    hapticsEnabled = before.hapticsEnabled,
    showInLandscape = before.showInLandscape,
    blurredAlbumArtBackground = before.blurredAlbumArtBackground,
    expandDuration = before.expandDuration,
    expandBounce = before.expandBounce,
    collapseDuration = before.collapseDuration,
    collapseBounce = before.collapseBounce,
    appearDuration = before.appearDuration,
    appearBounce = before.appearBounce,
    splitDuration = before.splitDuration,
    splitBounce = before.splitBounce,
)
