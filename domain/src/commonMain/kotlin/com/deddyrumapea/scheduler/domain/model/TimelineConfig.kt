package com.deddyrumapea.scheduler.domain.model

import kotlin.math.roundToInt
import kotlin.time.Duration

data class TimelineConfig(
    val timeScale: TimeScale,
    val unitWidthDp: Float,
    val snap: Duration?,
    val rowHeightDp: Float,
) {
    val zoomPercent: Int get() = (unitWidthDp / timeScale.defaultUnitWidthDp * 100).roundToInt()

    fun withTimeScale(scale: TimeScale): TimelineConfig =
        if (scale == timeScale) {
            this
        } else {
            defaultFor(scale = scale).copy(rowHeightDp = rowHeightDp)
        }

    fun withUnitWidth(widthDp: Float): TimelineConfig =
        copy(unitWidthDp = widthDp.coerceIn(MinUnitWidthDp, MaxUnitWidthDp))

    fun withRowHeight(heightDp: Float): TimelineConfig =
        copy(rowHeightDp = heightDp.coerceIn(RowHeightCompactDp, RowHeightRoomyDp))

    fun withSnap(step: Duration?): TimelineConfig = copy(snap = step)

    fun nextSnap(): Duration? {
        val options = timeScale.snapOptions
        val nextIndex = (options.indexOf(snap) + 1).mod(options.size)
        return options[nextIndex]
    }

    companion object {
        const val MinUnitWidthDp = 24f
        const val MaxUnitWidthDp = 240f
        const val RowHeightCompactDp = 40f
        const val RowHeightRegularDp = 56f
        const val RowHeightRoomyDp = 72f

        fun defaultFor(scale: TimeScale): TimelineConfig = TimelineConfig(
            timeScale = scale,
            unitWidthDp = scale.defaultUnitWidthDp,
            snap = scale.defaultSnap,
            rowHeightDp = RowHeightRegularDp,
        )

        val Default: TimelineConfig = defaultFor(scale = TimeScale.Hour)
    }
}
