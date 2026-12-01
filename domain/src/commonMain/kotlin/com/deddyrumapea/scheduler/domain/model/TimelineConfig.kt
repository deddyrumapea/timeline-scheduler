package com.deddyrumapea.scheduler.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * The unit of the time axis. Each scale owns everything that changes with it: the major unit,
 * how many minor ticks sit inside one unit, its default zoom and which snap steps make sense.
 * A `null` snap step means snapping is off (moves still commit to the whole minute).
 */
enum class TimeScale(
    val label: String,
    val unit: Duration,
    val minorTicks: Int,
    /** Default zoom, in dp per [unit]. */
    val defaultUnitWidthDp: Float,
    val snapOptions: List<Duration?>,
    val defaultSnap: Duration?,
) {
    Hour(
        label = "Hour",
        unit = 1.hours,
        minorTicks = 4,
        defaultUnitWidthDp = 72f,
        snapOptions = listOf(5.minutes, 15.minutes, 30.minutes, 1.hours, null),
        defaultSnap = 15.minutes,
    ),
    Day(
        label = "Day",
        unit = 1.days,
        minorTicks = 4,
        defaultUnitWidthDp = 96f,
        snapOptions = listOf(1.hours, 6.hours, 12.hours, 1.days, null),
        defaultSnap = 1.hours,
    ),
    Week(
        label = "Week",
        unit = 7.days,
        minorTicks = 7,
        defaultUnitWidthDp = 168f,
        snapOptions = listOf(1.days, 7.days, null),
        defaultSnap = 1.days,
    ),
}

/**
 * Everything the user can configure about the timeline, as one immutable value.
 *
 * Sizes are plain dp numbers, so this layer needs no UI toolkit. The presentation layer reads
 * them as `Dp`.
 *
 * @param unitWidthDp zoom: how much horizontal space one [TimeScale.unit] occupies, in dp.
 * @param snap grid step for move and resize, also the minimum task length. `null` turns snapping off.
 */
data class TimelineConfig(
    val timeScale: TimeScale = TimeScale.Hour,
    val unitWidthDp: Float = timeScale.defaultUnitWidthDp,
    val snap: Duration? = timeScale.defaultSnap,
    val rowHeightDp: Float = RowHeightRegularDp,
) {
    /** Zoom relative to the scale's default width, for the zoom pill. */
    val zoomPercent: Int get() = (unitWidthDp / timeScale.defaultUnitWidthDp * 100).toInt()

    /** Switching scale resets zoom and snap, since a 15 minute grid means nothing on a week axis. */
    fun withTimeScale(scale: TimeScale): TimelineConfig =
        if (scale == timeScale) this
        else copy(timeScale = scale, unitWidthDp = scale.defaultUnitWidthDp, snap = scale.defaultSnap)

    fun withUnitWidth(widthDp: Float): TimelineConfig = copy(unitWidthDp = widthDp.coerceIn(MinUnitWidthDp, MaxUnitWidthDp))

    fun withRowHeight(heightDp: Float): TimelineConfig = copy(rowHeightDp = heightDp.coerceIn(RowHeightCompactDp, RowHeightRoomyDp))

    fun withSnap(step: Duration?): TimelineConfig = copy(snap = step)

    /** Next snap option in the scale's list, wrapping around. Used by the toolbar chip. */
    fun nextSnap(): Duration? {
        val options = timeScale.snapOptions
        val index = options.indexOf(snap)
        return options[(index + 1).mod(options.size)]
    }

    companion object {
        const val MinUnitWidthDp = 24f
        const val MaxUnitWidthDp = 240f
        const val RowHeightCompactDp = 40f
        const val RowHeightRegularDp = 56f
        const val RowHeightRoomyDp = 72f
    }
}
