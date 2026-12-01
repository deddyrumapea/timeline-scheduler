package com.deddyrumapea.scheduler.presentation.ui.timeline

import com.deddyrumapea.scheduler.domain.model.TimeScale

/** Pure geometry of the time axis: which units are on screen and how dense the ticks are. */
object AxisMath {

    /** Header labels every unit, or every second unit once units get narrower than 48 dp. */
    fun labelStride(unitWidthDp: Float): Int = if (unitWidthDp < 48f) 2 else 1

    /**
     * Minor ticks per major unit. They thin out as the zoom shrinks so they never turn into a
     * solid smear: 15 min becomes 30 min, 6 h becomes 12 h, days in a week disappear.
     */
    fun minorSubdivisions(scale: TimeScale, unitWidthDp: Float): Int {
        if (unitWidthDp >= 48f) return scale.minorTicks
        return when (scale) {
            TimeScale.Hour, TimeScale.Day -> scale.minorTicks / 2
            TimeScale.Week -> 1
        }
    }

    /** Indices of the major units that intersect the visible window `[scrollX, scrollX + width]`. */
    fun visibleUnits(scrollX: Float, viewportWidth: Float, unitPx: Float, unitCount: Long): LongRange {
        if (unitPx <= 0f) return LongRange.EMPTY
        val first = (scrollX / unitPx).toLong().coerceAtLeast(0)
        val last = ((scrollX + viewportWidth) / unitPx).toLong().coerceAtMost(unitCount)
        return first..last
    }
}
