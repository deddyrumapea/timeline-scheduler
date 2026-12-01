package com.deddyrumapea.scheduler.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * The unit of the time axis and everything that changes with it. A `null` snap step means
 * snapping is off (moves still commit to the whole minute).
 */
enum class TimeScale(
    val label: String,
    val unit: Duration,
    val minorTicks: Int,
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
 * Sizes are plain dp numbers so this layer needs no UI toolkit. [snap] is also the minimum task
 * length, and `null` turns snapping off.
 */
data class TimelineConfig(
    val timeScale: TimeScale,
    val unitWidthDp: Float,
    val snap: Duration?,
    val rowHeightDp: Float,
) {
    val zoomPercent: Int get() = (unitWidthDp / timeScale.defaultUnitWidthDp * 100).toInt()

    /** Switching scale resets zoom and snap, since a 15 minute grid means nothing on a week axis. */
    fun withTimeScale(scale: TimeScale): TimelineConfig =
        if (scale == timeScale) {
            this
        } else {
            copy(
                timeScale = scale,
                unitWidthDp = scale.defaultUnitWidthDp,
                snap = scale.defaultSnap,
            )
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
