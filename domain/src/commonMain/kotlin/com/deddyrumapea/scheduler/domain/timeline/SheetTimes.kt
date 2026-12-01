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
 * The math behind the sheet's Starts and Ends pickers: a date from the calendar and a time from
 * the wheel. Changing the start moves the task (its length stays), changing the end resizes it,
 * the same as dragging the bar or its end grip. Every result is snapped and kept inside the range.
 */
object SheetTimes {

    /** Below this step the sheet shows a time wheel. At a day or more, the date is the whole choice. */
    fun hasTimeWheel(step: Duration?): Boolean = wheelStep(step) < 1.days

    /** Wheel spacing: the snap step, or five minutes with snapping off. */
    fun wheelStep(step: Duration?): Duration = step ?: FreeWheelStep

    /** Every time on [date] at [step], from local midnight up to (not including) the next one. */
    fun dayOptions(date: LocalDate, step: Duration, zone: TimeZone): List<Instant> {
        val from = date.atStartOfDayIn(zone)
        val until = date.plus(DatePeriod(days = 1)).atStartOfDayIn(zone)
        return generateSequence(from) { it + step }.takeWhile { it < until }.toList()
    }

    /** First and last calendar day the range touches. */
    fun dates(range: TimeRange, zone: TimeZone): ClosedRange<LocalDate> =
        range.start.toLocalDateTime(zone).date..(range.end - 1.milliseconds).toLocalDateTime(zone).date

    /** [time] carried over to [date], keeping its local time of day. */
    fun onDate(time: Instant, date: LocalDate, zone: TimeZone): Instant =
        LocalDateTime(date, time.toLocalDateTime(zone).time).toInstant(zone)

    /** A new start. The task keeps its length and stays inside [range]. */
    fun withStart(start: Instant, end: Instant, newStart: Instant, step: Duration?, range: TimeRange): Pair<Instant, Instant> {
        val length = end - start
        val s = TimeMath.snap(newStart, step, range.start).coerceIn(range.start, maxOf(range.start, range.end - length))
        return s to s + length
    }

    /** A new end, no earlier than the minimum length after the start and no later than the range. */
    fun withEnd(start: Instant, newEnd: Instant, step: Duration?, range: TimeRange): Instant =
        TimeMath.snap(newEnd, step, range.start).coerceIn(start + TimeMath.minDuration(step), range.end)

    private val FreeWheelStep: Duration = 5.minutes
}
