package com.deddyrumapea.scheduler.presentation.ui.timeline

import com.deddyrumapea.scheduler.domain.model.TimeScale
import kotlin.test.Test
import kotlin.test.assertEquals

class AxisMathTest {

    @Test
    fun tickDensityStepsWithZoom() {
        assertEquals(
            expected = 1,
            actual = AxisMath.labelStride(unitWidthDp = 72f),
        )
        assertEquals(
            expected = 2,
            actual = AxisMath.labelStride(unitWidthDp = 40f),
        )
        assertEquals(
            expected = 4,
            actual = AxisMath.minorSubdivisions(
                scale = TimeScale.Hour,
                unitWidthDp = 72f,
            ),
        )
        assertEquals(
            expected = 2,
            actual = AxisMath.minorSubdivisions(
                scale = TimeScale.Hour,
                unitWidthDp = 30f,
            ),
        )
        assertEquals(
            expected = 1,
            actual = AxisMath.minorSubdivisions(
                scale = TimeScale.Week,
                unitWidthDp = 30f,
            ),
        )
    }

    @Test
    fun visibleUnitsCoverViewport() {
        assertEquals(
            expected = 2L..7L,
            actual = AxisMath.visibleUnits(
                scrollX = 150f,
                viewportWidth = 390f,
                unitPx = 72f,
                unitCount = 840,
            ),
        )
        assertEquals(
            expected = 0L..1L,
            actual = AxisMath.visibleUnits(
                scrollX = 0f,
                viewportWidth = 100f,
                unitPx = 72f,
                unitCount = 840,
            ),
        )
    }
}
