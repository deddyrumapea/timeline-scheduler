package com.deddyrumapea.scheduler.domain.timeline

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.ScrollableTimeRange
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

object TimelineRange {
    private const val UsualWeeksBack = 4
    private const val UsualWeeksAhead = 13
    private val OneWeek = 7.days

    fun around(
        now: Instant,
        zone: TimeZone,
        tasks: List<Task>,
    ): ScrollableTimeRange {
        val earliestToShow = minOf(now - OneWeek * UsualWeeksBack, tasks.minOfOrNull { it.start } ?: now)
        val latestToShow = maxOf(now + OneWeek * UsualWeeksAhead, tasks.maxOfOrNull { it.end } ?: now)
        val calendarAlignedStart = mondayMidnightOf(
            time = earliestToShow,
            zone = zone,
        )
        return ScrollableTimeRange(
            start = calendarAlignedStart,
            end = wholeWeeksEndReaching(
                weekAlignedStart = calendarAlignedStart,
                latestToShow = latestToShow,
            ),
        )
    }

    private fun wholeWeeksEndReaching(
        weekAlignedStart: Instant,
        latestToShow: Instant,
    ): Instant {
        var end = weekAlignedStart + OneWeek
        while (end < latestToShow) end += OneWeek
        return end
    }

    private fun mondayMidnightOf(
        time: Instant,
        zone: TimeZone,
    ): Instant {
        val date = time.toLocalDateTime(timeZone = zone).date
        val daysSinceMonday = date.dayOfWeek.isoDayNumber - 1
        return date.minus(
            value = daysSinceMonday,
            unit = DateTimeUnit.DAY,
        ).atStartOfDayIn(timeZone = zone)
    }
}
