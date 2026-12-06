package com.droidbubble.app.island.activity.privacy

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A6.1: whether the phone is showing something fullscreen, from three independent signals:
 * - the status bar is hidden (the overlay window's insets; [statusBarVisible] null when the OEM
 *   doesn't report them to overlay windows [M]),
 * - the foreground app is a game (`ApplicationInfo.category == CATEGORY_GAME`),
 * - the foreground app is the default camera.
 *
 * The game and camera signals don't depend on insets, so they hold even where insets don't
 * reach the overlay.
 */
object FullscreenDetector {

    data class Signals(
        val statusBarVisible: Boolean?,
        val foregroundIsGame: Boolean,
        val foregroundIsCamera: Boolean,
    )

    fun isFullscreen(s: Signals): Boolean =
        s.statusBarVisible == false || s.foregroundIsGame || s.foregroundIsCamera

    /**
     * Split-screen and the shade briefly hide and show the status bar; a hidden bar counts only
     * once it has stayed hidden for [settleMs] (so the island doesn't flicker), a shown bar at once.
     */
    class Debounce(private val settleMs: Long = 400L) {
        private var hiddenSince: Long? = null

        fun statusBar(visible: Boolean?, nowMs: Long): Boolean? {
            if (visible != false) {
                hiddenSince = null
                return visible
            }
            val since = hiddenSince ?: nowMs.also { hiddenSince = it }
            return if (nowMs - since >= settleMs) false else true
        }
    }
}

/**
 * A6.1: the current fullscreen state, fed by the overlay service (the island window's insets and
 * the foreground app). Main thread. The scene reads it through IslandEnv.fullscreen.
 */
object FullscreenState {
    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val debounce = FullscreenDetector.Debounce()
    private var statusBarVisible: Boolean? = null
    private var foregroundIsGame = false
    private var foregroundIsCamera = false

    /** The island window's insets changed; call again after [FullscreenDetector.Debounce] settles. */
    fun onStatusBar(visible: Boolean?, nowMs: Long) {
        statusBarVisible = debounce.statusBar(visible, nowMs)
        publish()
    }

    fun onForeground(isGame: Boolean, isCamera: Boolean) {
        foregroundIsGame = isGame
        foregroundIsCamera = isCamera
        publish()
    }

    private fun publish() {
        _isFullscreen.value = FullscreenDetector.isFullscreen(
            FullscreenDetector.Signals(statusBarVisible, foregroundIsGame, foregroundIsCamera)
        )
    }

    /** Tests only: back to "not fullscreen". */
    fun resetForTest() {
        statusBarVisible = null
        foregroundIsGame = false
        foregroundIsCamera = false
        _isFullscreen.value = false
    }
}
