package com.deddyrumapea.scheduler.model

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
    val defaultUnitWidth: Dp,
    val snapOptions: List<Duration?>,
    val defaultSnap: Duration?,
) {
    Hour(
        label = "Hour",
        unit = 1.hours,
        minorTicks = 4,
        defaultUnitWidth = 72.dp,
        snapOptions = listOf(5.minutes, 15.minutes, 30.minutes, 1.hours, null),
        defaultSnap = 15.minutes,
    ),
    Day(
        label = "Day",
        unit = 1.days,
        minorTicks = 4,
        defaultUnitWidth = 96.dp,
        snapOptions = listOf(1.hours, 6.hours, 12.hours, 1.days, null),
        defaultSnap = 1.hours,
    ),
    Week(
        label = "Week",
        unit = 7.days,
        minorTicks = 7,
        defaultUnitWidth = 168.dp,
        snapOptions = listOf(1.days, 7.days, null),
        defaultSnap = 1.days,
    ),
}

/**
 * Everything the user can configure about the timeline, as one immutable value.
 *
 * @param unitWidth zoom: how much horizontal space one [TimeScale.unit] occupies.
 * @param snap grid step for move and resize, also the minimum task length. `null` turns snapping off.
 */
data class TimelineConfig(
    val timeScale: TimeScale = TimeScale.Hour,
    val unitWidth: Dp = timeScale.defaultUnitWidth,
    val snap: Duration? = timeScale.defaultSnap,
    val rowHeight: Dp = RowHeightRegular,
) {
    /** Zoom relative to the scale's default width, for the zoom pill. */
    val zoomPercent: Int get() = (unitWidth / timeScale.defaultUnitWidth * 100).toInt()

    /** Switching scale resets zoom and snap, since a 15 minute grid means nothing on a week axis. */
    fun withTimeScale(scale: TimeScale): TimelineConfig =
        if (scale == timeScale) this
        else copy(timeScale = scale, unitWidth = scale.defaultUnitWidth, snap = scale.defaultSnap)

    fun withUnitWidth(width: Dp): TimelineConfig = copy(unitWidth = width.coerceIn(MinUnitWidth, MaxUnitWidth))

    fun withRowHeight(height: Dp): TimelineConfig = copy(rowHeight = height.coerceIn(RowHeightCompact, RowHeightRoomy))

    fun withSnap(step: Duration?): TimelineConfig = copy(snap = step)

    /** Next snap option in the scale's list, wrapping around. Used by the toolbar chip. */
    fun nextSnap(): Duration? {
        val options = timeScale.snapOptions
        val index = options.indexOf(snap)
        return options[(index + 1).mod(options.size)]
    }

    companion object {
        val MinUnitWidth = 24.dp
        val MaxUnitWidth = 240.dp
        val RowHeightCompact = 40.dp
        val RowHeightRegular = 56.dp
        val RowHeightRoomy = 72.dp

        /** Below this row height the time range line inside a bar is hidden. */
        val RangeLineMinRowHeight = 52.dp
    }
}
