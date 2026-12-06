package com.droidbubble.app.sources

import org.junit.Assert.assertEquals
import org.junit.Test

/** A7.9: the callback and the notification merge; the notification owns a recording it found. */
class ScreenRecordingDetectorTest {
    @Test
    fun merge() {
        assertEquals(ScreenRecordingDetector.Decision(true, false), ScreenRecordingDetector.merge(callbackVisible = true, notificationRecording = true))
        assertEquals(ScreenRecordingDetector.Decision(true, true), ScreenRecordingDetector.merge(callbackVisible = true, notificationRecording = false))
        assertEquals(ScreenRecordingDetector.Decision(true, false), ScreenRecordingDetector.merge(callbackVisible = false, notificationRecording = true))
        assertEquals(ScreenRecordingDetector.Decision(false, false), ScreenRecordingDetector.merge(callbackVisible = null, notificationRecording = false))
    }
}
