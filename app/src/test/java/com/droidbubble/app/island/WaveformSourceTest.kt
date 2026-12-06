package com.droidbubble.app.island

import org.junit.Assert.assertEquals
import org.junit.Test

/** A9.1: what drives the recorder waveform, with and without our own microphone capture. */
class WaveformSourceTest {

    private fun pick(active: Boolean, withoutMic: Boolean, known: Boolean = true, other: Boolean = false, mic: Boolean = false) =
        WaveformSourceRule.pick(active, withoutMic, known, other, mic)

    @Test
    fun switchOff_isTodaysBehaviour() {
        assertEquals(WaveformSource.MIC, pick(active = true, withoutMic = false, mic = true))
        assertEquals(WaveformSource.MOVING, pick(active = true, withoutMic = false, mic = false))
        assertEquals(WaveformSource.STILL, pick(active = false, withoutMic = false, mic = true))
    }

    @Test
    fun switchOn_neverUsesTheMic_andMovesWhileAnotherAppRecords() {
        assertEquals(WaveformSource.MOVING, pick(active = true, withoutMic = true, other = true, mic = true))
        assertEquals(WaveformSource.STILL, pick(active = true, withoutMic = true, other = false))
        // Paused: still, whatever the mic says
        assertEquals(WaveformSource.STILL, pick(active = false, withoutMic = true, other = true))
    }

    @Test
    fun switchOn_withoutTheRecordingCallback_followsTheCard() {
        assertEquals(WaveformSource.MOVING, pick(active = true, withoutMic = true, known = false, other = false))
    }
}
