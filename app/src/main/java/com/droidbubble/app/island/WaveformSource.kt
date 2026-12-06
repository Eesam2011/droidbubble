package com.droidbubble.app.island

/**
 * A9.1: what drives the recorder waveform.
 *
 * - [MIC]: today's own AudioRecord level history (MicLevelMeter), which shows Droidbubble in
 *   Android's mic indicator and can silence a privacy-sensitive recorder.
 * - [MOVING]: the existing synthetic wobble, moving because another app is recording.
 * - [STILL]: the same bars at rest (paused, or nobody is using the mic).
 */
enum class WaveformSource { MIC, MOVING, STILL }

object WaveformSourceRule {
    /**
     * [active]: the recording is running (the card's own state). [withoutMic]:
     * IslandFlags.waveformWithoutMic. [micSignalKnown]: the A7.8 recording callback is registered
     * (IslandFlags.systemSources), so [otherAppRecording] means something; without it the card's
     * own state decides alone, as the wobble always did.
     */
    fun pick(active: Boolean, withoutMic: Boolean, micSignalKnown: Boolean, otherAppRecording: Boolean, micHasSignal: Boolean): WaveformSource =
        when {
            !active -> WaveformSource.STILL
            !withoutMic -> if (micHasSignal) WaveformSource.MIC else WaveformSource.MOVING
            !micSignalKnown || otherAppRecording -> WaveformSource.MOVING
            else -> WaveformSource.STILL
        }
}
