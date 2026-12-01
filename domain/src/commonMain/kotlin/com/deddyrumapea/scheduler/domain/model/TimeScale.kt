package com.deddyrumapea.scheduler.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

val SnapOff: Duration? = null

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
        snapOptions = listOf(5.minutes, 15.minutes, 30.minutes, 1.hours, SnapOff),
        defaultSnap = 15.minutes,
    ),
    Day(
        label = "Day",
        unit = 1.days,
        minorTicks = 4,
        defaultUnitWidthDp = 96f,
        snapOptions = listOf(1.hours, 6.hours, 12.hours, 1.days, SnapOff),
        defaultSnap = 1.hours,
    ),
    Week(
        label = "Week",
        unit = 7.days,
        minorTicks = 7,
        defaultUnitWidthDp = 168f,
        snapOptions = listOf(1.days, 7.days, SnapOff),
        defaultSnap = 1.days,
    ),
}
