package com.deddyrumapea.scheduler.presentation.ui.timeline

import com.deddyrumapea.scheduler.domain.model.TimeScale

/** Pure geometry of the time axis: which units are on screen and how dense the ticks are. */
object AxisMath {

    private const val NarrowUnitWidthDp = 48f

    fun labelStride(unitWidthDp: Float): Int = if (unitWidthDp < NarrowUnitWidthDp) 2 else 1

    /** Minor ticks thin out on narrow units so they never turn into a solid smear. */
    fun minorSubdivisions(
        scale: TimeScale,
        unitWidthDp: Float,
    ): Int {
        if (unitWidthDp >= NarrowUnitWidthDp) return scale.minorTicks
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
        val first = (scrollX / unitPx).toLong().coerceAtLeast(0)
        val last = ((scrollX + viewportWidth) / unitPx).toLong().coerceAtMost(unitCount)
        return first..last
    }
}
