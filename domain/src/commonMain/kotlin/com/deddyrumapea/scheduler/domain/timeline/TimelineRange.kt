package com.deddyrumapea.scheduler.domain.timeline

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimeRange
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

object TimelineRange {
    private const val WeeksBack = 4
    private const val WeeksAhead = 13
    private val OneWeek = 7.days

    /**
     * Anchored on a local Monday midnight so day and week snapping line up with the calendar,
     * and widened to whole weeks around any task outside the usual span.
     */
    fun around(
        now: Instant,
        zone: TimeZone,
        tasks: List<Task>,
    ): TimeRange {
        val earliest = minOf(now - OneWeek * WeeksBack, tasks.minOfOrNull { it.start } ?: now)
        val latest = maxOf(now + OneWeek * WeeksAhead, tasks.maxOfOrNull { it.end } ?: now)
        val start = mondayOf(
            time = earliest,
            zone = zone,
        )
        var end = start + OneWeek
        while (end < latest) end += OneWeek
        return TimeRange(
            start = start,
            end = end,
        )
    }

    private fun mondayOf(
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
