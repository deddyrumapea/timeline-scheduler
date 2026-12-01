package com.deddyrumapea.scheduler.presentation.timeline

import com.deddyrumapea.scheduler.domain.model.TimeScale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    @Test
    fun densityChangesExactlyBelowFortyEightDp() {
        assertEquals(
            expected = 1,
            actual = AxisMath.labelStride(unitWidthDp = 48f),
        )
        assertEquals(
            expected = 2,
            actual = AxisMath.labelStride(unitWidthDp = 47.9f),
        )
        assertEquals(
            expected = 4,
            actual = AxisMath.minorSubdivisions(
                scale = TimeScale.Day,
                unitWidthDp = 48f,
            ),
        )
        assertEquals(
            expected = 2,
            actual = AxisMath.minorSubdivisions(
                scale = TimeScale.Day,
                unitWidthDp = 24f,
            ),
        )
        assertEquals(
            expected = 7,
            actual = AxisMath.minorSubdivisions(
                scale = TimeScale.Week,
                unitWidthDp = 168f,
            ),
        )
    }

    @Test
    fun visibleUnitsStayInsideTheContent() {
        assertEquals(
            expected = 0L..2L,
            actual = AxisMath.visibleUnits(
                scrollX = -100f,
                viewportWidth = 300f,
                unitPx = 72f,
                unitCount = 840,
            ),
        )
        assertEquals(
            expected = 838L..840L,
            actual = AxisMath.visibleUnits(
                scrollX = 838 * 72f,
                viewportWidth = 1000f,
                unitPx = 72f,
                unitCount = 840,
            ),
            message = "the closing line at unitCount is drawn, nothing past it",
        )
    }

    @Test
    fun aViewportEndingOnAUnitLineIncludesThatLine() {
        assertEquals(
            expected = 1L..3L,
            actual = AxisMath.visibleUnits(
                scrollX = 72f,
                viewportWidth = 144f,
                unitPx = 72f,
                unitCount = 840,
            ),
        )
    }

    @Test
    fun noUnitsAreVisibleBeforeTheWidthIsKnown() {
        assertTrue(
            AxisMath.visibleUnits(
                scrollX = 0f,
                viewportWidth = 390f,
                unitPx = 0f,
                unitCount = 840,
            ).isEmpty(),
        )
        assertTrue(
            AxisMath.visibleUnits(
                scrollX = 0f,
                viewportWidth = 390f,
                unitPx = -1f,
                unitCount = 840,
            ).isEmpty(),
        )
    }
}
