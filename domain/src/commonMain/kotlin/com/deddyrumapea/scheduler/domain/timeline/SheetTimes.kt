package com.deddyrumapea.scheduler.domain.timeline

import com.deddyrumapea.scheduler.domain.model.TimeRange
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The math behind the sheet's Starts and Ends pickers. Changing the start moves the task (its
 * length stays), changing the end resizes it, the same as dragging the bar or its end grip.
 */
object SheetTimes {

    /** At a day or more, the date is the whole choice and the sheet shows no time wheel. */
    fun hasTimeWheel(step: Duration?): Boolean = wheelStep(step = step) < 1.days

    fun wheelStep(step: Duration?): Duration = step ?: FreeWheelStep

    /** From local midnight up to (not including) the next one. */
    fun dayOptions(
        date: LocalDate,
        step: Duration,
        zone: TimeZone,
    ): List<Instant> {
        val midnight = date.atStartOfDayIn(timeZone = zone)
        val nextMidnight = date.plus(period = DatePeriod(days = 1)).atStartOfDayIn(timeZone = zone)
        return generateSequence(seed = midnight) { it + step }
            .takeWhile { it < nextMidnight }
            .toList()
    }

    /** First and last calendar day the range touches. */
    fun dates(
        range: TimeRange,
        zone: TimeZone,
    ): ClosedRange<LocalDate> {
        val lastInstant = range.end - 1.milliseconds
        return range.start.toLocalDateTime(timeZone = zone).date..lastInstant.toLocalDateTime(timeZone = zone).date
    }

    /** Keeps [time]'s local time of day. */
    fun onDate(
        time: Instant,
        date: LocalDate,
        zone: TimeZone,
    ): Instant =
        LocalDateTime(
            date = date,
            time = time.toLocalDateTime(timeZone = zone).time,
        ).toInstant(timeZone = zone)

    fun withStart(
        start: Instant,
        end: Instant,
        newStart: Instant,
        step: Duration?,
        range: TimeRange,
    ): Pair<Instant, Instant> {
        val length = end - start
        val latestStart = maxOf(range.start, range.end - length)
        val snappedStart = TimeMath.snap(
            time = newStart,
            step = step,
            origin = range.start,
        ).coerceIn(range.start, latestStart)
        return snappedStart to snappedStart + length
    }

    fun withEnd(
        start: Instant,
        newEnd: Instant,
        step: Duration?,
        range: TimeRange,
    ): Instant =
        TimeMath.snap(
            time = newEnd,
            step = step,
            origin = range.start,
        ).coerceIn(start + TimeMath.minDuration(step = step), range.end)

    private val FreeWheelStep: Duration = 5.minutes
}
