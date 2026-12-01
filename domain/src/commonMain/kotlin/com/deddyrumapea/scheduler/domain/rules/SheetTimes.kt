package com.deddyrumapea.scheduler.domain.rules

import com.deddyrumapea.scheduler.domain.model.TimeSpan
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

object SheetTimes {

    fun hasTimeWheel(step: Duration?): Boolean {
        val dateAloneIsTheWholeChoice = wheelStep(step = step) >= OneDay
        return !dateAloneIsTheWholeChoice
    }

    fun wheelStep(step: Duration?): Duration = step ?: FreeWheelStep

    fun wheelTimesOnDate(
        date: LocalDate,
        step: Duration,
        zone: TimeZone,
    ): List<Instant> {
        val midnight = date.atStartOfDayIn(timeZone = zone)
        val nextMidnightExclusive = date.plus(period = DatePeriod(days = 1)).atStartOfDayIn(timeZone = zone)
        return generateSequence(seed = midnight) { it + step }
            .takeWhile { it < nextMidnightExclusive }
            .toList()
    }

    fun calendarDaysTouched(
        range: TimeSpan,
        zone: TimeZone,
    ): ClosedRange<LocalDate> {
        val firstDate = range.start.toLocalDateTime(timeZone = zone).date
        val lastInstantInsideRange = range.end - 1.milliseconds
        val lastDate = lastInstantInsideRange.toLocalDateTime(timeZone = zone).date
        return firstDate..lastDate
    }

    fun keepingTimeOfDayOn(
        time: Instant,
        date: LocalDate,
        zone: TimeZone,
    ): Instant {
        val timeOfDayToKeep = time.toLocalDateTime(timeZone = zone).time
        return LocalDateTime(
            date = date,
            time = timeOfDayToKeep,
        ).toInstant(timeZone = zone)
    }

    fun movedToStart(
        start: Instant,
        end: Instant,
        newStart: Instant,
        step: Duration?,
        range: TimeSpan,
    ): Pair<Instant, Instant> {
        val lockedLength = end - start
        val latestStart = maxOf(range.start, range.end - lockedLength)
        val snappedStart = TimeMath.snap(
            time = newStart,
            step = step,
            calendarAlignedOrigin = range.start,
        ).coerceIn(range.start, latestStart)
        return snappedStart to snappedStart + lockedLength
    }

    fun resizedToEnd(
        start: Instant,
        newEnd: Instant,
        step: Duration?,
        range: TimeSpan,
    ): Instant {
        val shortestEndThatFitsInRange = minOf(start + TimeMath.minDuration(step = step), range.end)
        return TimeMath.snap(
            time = newEnd,
            step = step,
            calendarAlignedOrigin = range.start,
        ).coerceIn(shortestEndThatFitsInRange, range.end)
    }

    private val OneDay: Duration = 1.days
    private val FreeWheelStep: Duration = 5.minutes
}
