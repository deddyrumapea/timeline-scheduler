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

/** The span of time the timeline can scroll across. */
object TimelineRange {
    private const val WeeksBack = 4
    private const val WeeksAhead = 13

    /**
     * About four months: from the Monday four weeks back to thirteen weeks ahead, local midnight,
     * widened to whole weeks around any task outside that. Anchoring on a Monday makes day and
     * week snapping line up with the calendar.
     */
    fun around(now: Instant, zone: TimeZone, tasks: List<Task> = emptyList()): TimeRange {
        val start = mondayOf(minOf(now - (WeeksBack * 7).days, tasks.minOfOrNull { it.start } ?: now), zone)
        val lastEnd = maxOf(now + (WeeksAhead * 7).days, tasks.maxOfOrNull { it.end } ?: now)
        var end = start + 7.days
        while (end < lastEnd) end += 7.days
        return TimeRange(start, end)
    }

    private fun mondayOf(time: Instant, zone: TimeZone): Instant {
        val date = time.toLocalDateTime(zone).date
        return date.minus(date.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY).atStartOfDayIn(zone)
    }
}
