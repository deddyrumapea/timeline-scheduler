package com.deddyrumapea.scheduler.presentation.ui.timeline

import com.deddyrumapea.scheduler.domain.model.TimeScale
import kotlin.test.Test
import kotlin.test.assertEquals

class AxisMathTest {

    @Test
    fun tickDensityStepsWithZoom() {
        assertEquals(1, AxisMath.labelStride(72f))
        assertEquals(2, AxisMath.labelStride(40f))
        assertEquals(4, AxisMath.minorSubdivisions(TimeScale.Hour, 72f))
        assertEquals(2, AxisMath.minorSubdivisions(TimeScale.Hour, 30f))
        assertEquals(1, AxisMath.minorSubdivisions(TimeScale.Week, 30f))
    }

    @Test
    fun visibleUnitsCoverViewport() {
        assertEquals(2L..7L, AxisMath.visibleUnits(scrollX = 150f, viewportWidth = 390f, unitPx = 72f, unitCount = 840))
        assertEquals(0L..1L, AxisMath.visibleUnits(scrollX = 0f, viewportWidth = 100f, unitPx = 72f, unitCount = 840))
    }
}
