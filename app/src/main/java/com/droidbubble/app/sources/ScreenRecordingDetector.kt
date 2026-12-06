package com.droidbubble.app.sources

/**
 * A7.9: the platform's screen-recording callback (API 35+) merged with the recorder's
 * notification (A4.4's words are the fallback). The callback reports whether OUR windows are
 * being captured, so it says yes for a full-screen recording while the island is up and no for a
 * single-app one [M]; the notification path keeps the stop controls either way.
 */
object ScreenRecordingDetector {

    /** What the island should show. [notificationRecording]: the listener found a recorder's notification. */
    data class Decision(val recording: Boolean, val fromCallback: Boolean)

    fun merge(callbackVisible: Boolean?, notificationRecording: Boolean): Decision = when {
        notificationRecording -> Decision(recording = true, fromCallback = false)
        callbackVisible == true -> Decision(recording = true, fromCallback = true)
        else -> Decision(recording = false, fromCallback = false)
    }
}
