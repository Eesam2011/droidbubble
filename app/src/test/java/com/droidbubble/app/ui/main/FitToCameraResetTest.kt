package com.droidbubble.app.ui.main

import com.droidbubble.app.island.layout.CameraGeometry
import com.droidbubble.app.island.layout.CameraSide
import com.droidbubble.app.island.layout.CutoutEdge
import com.droidbubble.app.island.layout.CutoutKind
import com.droidbubble.app.island.layout.effective
import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.model.withDefaultDimensions
import com.droidbubble.app.ui.main.DimensionBindings.Field
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * C2.4: V1.4 already shipped "Fit to camera" as a switch; this task makes reset mean "on the lens,
 * deltas 0", per row and per page.
 */
class FitToCameraResetTest {

    private val cam = CameraGeometry(CutoutKind.PUNCH_HOLE, CameraSide.CENTER, 181.3f, 23.6f, 25.3f, 0, CutoutEdge.TOP, 360f)
    private val nudged = IslandSettings(calibrationMigrated = true, topOffsetDeltaDp = 3f, horizontalOffsetDeltaDp = -4f, heightDeltaDp = 2f)

    @Test
    fun pageReset_fitsToTheCameraWithZeroDeltas() {
        val manual = nudged.copy(autoCalibrate = false, topOffsetDp = 30)
        val reset = manual.withDefaultDimensions()
        assertTrue(reset.autoCalibrate)
        assertEquals(0f, reset.topOffsetDeltaDp)
        assertEquals(0f, reset.horizontalOffsetDeltaDp)
        assertEquals(0f, reset.heightDeltaDp)
        assertTrue("the migration flag is kept", reset.calibrationMigrated)
        // On the lens: the same place a fresh calibrated install draws the pill
        assertEquals(IslandSettings(calibrationMigrated = true).effective(cam), reset.effective(cam))
    }

    @Test
    fun rowReset_zeroesOnlyThatDelta() {
        for (field in Field.entries) {
            assertEquals(0f, DimensionBindings.defaultValue(field, nudged, cam))
        }
        val s = DimensionBindings.apply(Field.TOP, nudged, cam, DimensionBindings.defaultValue(Field.TOP, nudged, cam))
        assertEquals(0f, s.topOffsetDeltaDp)
        assertEquals(-4f, s.horizontalOffsetDeltaDp)
    }

    @Test
    fun noCamera_rowResetIsTheManualDefault() {
        assertEquals(IslandSettings().heightDp.toFloat(), DimensionBindings.defaultValue(Field.HEIGHT, nudged, CameraGeometry.None))
    }
}
