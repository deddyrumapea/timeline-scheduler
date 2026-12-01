package com.deddyrumapea.scheduler.presentation.ui.timeline

import com.deddyrumapea.scheduler.domain.model.TimeScale

object AxisMath {

    private const val NarrowUnitWidthDp = 48f

    private fun isNarrowUnit(unitWidthDp: Float): Boolean = unitWidthDp < NarrowUnitWidthDp

    fun labelStride(unitWidthDp: Float): Int = if (isNarrowUnit(unitWidthDp = unitWidthDp)) 2 else 1

    fun minorSubdivisions(
        scale: TimeScale,
        unitWidthDp: Float,
    ): Int {
        if (!isNarrowUnit(unitWidthDp = unitWidthDp)) return scale.minorTicks
        return when (scale) {
            TimeScale.Hour, TimeScale.Day -> scale.minorTicks / 2
            TimeScale.Week -> 1
        }
    }

    fun visibleUnits(
        scrollX: Float,
        viewportWidth: Float,
        unitPx: Float,
        unitCount: Long,
    ): LongRange {
        if (unitPx <= 0f) return LongRange.EMPTY
        val firstVisibleUnit = (scrollX / unitPx).toLong().coerceAtLeast(0)
        val lastVisibleUnit = ((scrollX + viewportWidth) / unitPx).toLong().coerceAtMost(unitCount)
        return firstVisibleUnit..lastVisibleUnit
    }
}
