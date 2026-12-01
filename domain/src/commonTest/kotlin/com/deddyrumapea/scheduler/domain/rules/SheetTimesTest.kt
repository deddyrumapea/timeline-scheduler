package com.deddyrumapea.scheduler.domain.rules

import com.deddyrumapea.scheduler.domain.model.TimeSpan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone

class SheetTimesTest {
    private val zone = TimeZone.UTC
    private val mondayOrigin = Instant.parse(input = "2026-11-23T00:00:00Z")
    private val range = TimeSpan(
        start = mondayOrigin,
        end = mondayOrigin + 35.days,
    )
    private val december15 = LocalDate(
        year = 2026,
        month = 12,
        day = 15,
    )

    private fun at(iso: String) = Instant.parse(input = iso)

    @Test
    fun dayOptionsCoverTheWholeDay() {
        val options = SheetTimes.wheelTimesOnDate(
            date = december15,
            step = 15.minutes,
            zone = zone,
        )
        assertEquals(
            expected = 96,
            actual = options.size,
        )
        assertEquals(
            expected = at(iso = "2026-12-15T00:00:00Z"),
            actual = options.first(),
        )
        assertEquals(
            expected = at(iso = "2026-12-15T23:45:00Z"),
            actual = options.last(),
        )
    }

    @Test
    fun wheelOnlyBelowADay() {
        assertTrue(actual = SheetTimes.hasTimeWheel(step = 15.minutes))
        assertTrue(actual = SheetTimes.hasTimeWheel(step = null))
        assertFalse(actual = SheetTimes.hasTimeWheel(step = 1.days))
    }

    @Test
    fun anotherDayKeepsTheTimeOfDay() {
        val moved = SheetTimes.keepingTimeOfDayOn(
            time = at(iso = "2026-11-30T09:30:00Z"),
            date = december15,
            zone = zone,
        )
        assertEquals(
            expected = at(iso = "2026-12-15T09:30:00Z"),
            actual = moved,
        )
    }

    @Test
    fun newStartKeepsLengthAndStaysInRange() {
        val (start, end) = SheetTimes.movedToStart(
            start = at(iso = "2026-11-30T09:00:00Z"),
            end = at(iso = "2026-11-30T11:00:00Z"),
            newStart = at(iso = "2026-12-15T14:07:00Z"),
            step = 15.minutes,
            range = range,
        )
        assertEquals(
            expected = at(iso = "2026-12-15T14:00:00Z"),
            actual = start,
        )
        assertEquals(
            expected = 2.hours,
            actual = end - start,
        )

        val (lateStart, lateEnd) = SheetTimes.movedToStart(
            start = start,
            end = end,
            newStart = range.end,
            step = 15.minutes,
            range = range,
        )
        assertEquals(
            expected = range.end,
            actual = lateEnd,
        )
        assertEquals(
            expected = range.end - 2.hours,
            actual = lateStart,
        )
    }

    @Test
    fun newEndRespectsTheMinimumLength() {
        val start = at(iso = "2026-11-30T09:00:00Z")
        assertEquals(
            expected = start + 15.minutes,
            actual = SheetTimes.resizedToEnd(
                start = start,
                newEnd = start - 1.hours,
                step = 15.minutes,
                range = range,
            ),
        )
        assertEquals(
            expected = at(iso = "2026-12-01T10:00:00Z"),
            actual = SheetTimes.resizedToEnd(
                start = start,
                newEnd = at(iso = "2026-12-01T10:00:00Z"),
                step = 15.minutes,
                range = range,
            ),
        )
    }

    @Test
    fun everyUtcDayHasTheSameWheelForEachStep() {
        listOf(
            december15,
            LocalDate(
                year = 2026,
                month = 3,
                day = 29,
            ),
            LocalDate(
                year = 2026,
                month = 10,
                day = 25,
            ),
        ).forEach { date ->
            assertEquals(
                expected = 24,
                actual = SheetTimes.wheelTimesOnDate(
                    date = date,
                    step = 1.hours,
                    zone = zone,
                ).size,
            )
        }
        val fiveMinuteWheel = SheetTimes.wheelTimesOnDate(
            date = december15,
            step = SheetTimes.wheelStep(step = null),
            zone = zone,
        )
        assertEquals(
            expected = 288,
            actual = fiveMinuteWheel.size,
        )
        assertEquals(
            expected = at(iso = "2026-12-15T23:55:00Z"),
            actual = fiveMinuteWheel.last(),
        )
    }

    @Test
    fun aWholeDayStepLeavesOnlyMidnight() {
        assertEquals(
            expected = listOf(at(iso = "2026-12-15T00:00:00Z")),
            actual = SheetTimes.wheelTimesOnDate(
                date = december15,
                step = 1.days,
                zone = zone,
            ),
        )
    }

    @Test
    fun theWheelFollowsLocalMidnightInOtherZones() {
        val jakarta = UtcOffset(hours = 7).asTimeZone()
        val options = SheetTimes.wheelTimesOnDate(
            date = december15,
            step = 6.hours,
            zone = jakarta,
        )
        assertEquals(
            expected = listOf(
                at(iso = "2026-12-14T17:00:00Z"),
                at(iso = "2026-12-14T23:00:00Z"),
                at(iso = "2026-12-15T05:00:00Z"),
                at(iso = "2026-12-15T11:00:00Z"),
            ),
            actual = options,
        )
    }

    @Test
    fun wheelStepIsTheSnapOrFiveMinutesWhenSnapIsOff() {
        assertEquals(
            expected = 5.minutes,
            actual = SheetTimes.wheelStep(step = null),
        )
        assertEquals(
            expected = 6.hours,
            actual = SheetTimes.wheelStep(step = 6.hours),
        )
        assertTrue(actual = SheetTimes.hasTimeWheel(step = 12.hours))
        assertFalse(actual = SheetTimes.hasTimeWheel(step = 7.days))
    }

    @Test
    fun calendarDaysTouchedStopsBeforeAnEndAtMidnight() {
        val endsAtMidnight = SheetTimes.calendarDaysTouched(
            range = TimeSpan(
                start = at(iso = "2026-12-14T22:00:00Z"),
                end = at(iso = "2026-12-16T00:00:00Z"),
            ),
            zone = zone,
        )
        assertEquals(
            expected = LocalDate(
                year = 2026,
                month = 12,
                day = 14,
            )..december15,
            actual = endsAtMidnight,
        )
        assertEquals(
            expected = december15,
            actual = SheetTimes.calendarDaysTouched(
                range = TimeSpan(
                    start = at(iso = "2026-12-15T00:00:00Z"),
                    end = at(iso = "2026-12-16T00:00:00.001Z"),
                ),
                zone = zone,
            ).start,
        )
        assertEquals(
            expected = LocalDate(
                year = 2026,
                month = 12,
                day = 16,
            ),
            actual = SheetTimes.calendarDaysTouched(
                range = TimeSpan(
                    start = at(iso = "2026-12-15T00:00:00Z"),
                    end = at(iso = "2026-12-16T00:00:00.001Z"),
                ),
                zone = zone,
            ).endInclusive,
        )
    }

    @Test
    fun calendarDaysTouchedUsesTheLocalDates() {
        val jakarta = UtcOffset(hours = 7).asTimeZone()
        assertEquals(
            expected = december15..december15,
            actual = SheetTimes.calendarDaysTouched(
                range = TimeSpan(
                    start = at(iso = "2026-12-14T17:00:00Z"),
                    end = at(iso = "2026-12-15T17:00:00Z"),
                ),
                zone = jakarta,
            ),
        )
    }

    @Test
    fun anotherDayKeepsTheLocalTimeOfDayInOtherZones() {
        val jakarta = UtcOffset(hours = 7).asTimeZone()
        assertEquals(
            expected = at(iso = "2026-12-14T18:30:00Z"),
            actual = SheetTimes.keepingTimeOfDayOn(
                time = at(iso = "2026-11-30T18:30:00Z"),
                date = december15,
                zone = jakarta,
            ),
        )
    }

    @Test
    fun aNewStartBeforeTheRangeIsPulledToTheRangeStart() {
        val (start, end) = SheetTimes.movedToStart(
            start = at(iso = "2026-11-30T09:00:00Z"),
            end = at(iso = "2026-11-30T11:00:00Z"),
            newStart = range.start - 3.days,
            step = 15.minutes,
            range = range,
        )
        assertEquals(
            expected = range.start,
            actual = start,
        )
        assertEquals(
            expected = range.start + 2.hours,
            actual = end,
        )
    }

    @Test
    fun aNewStartWithSnapOffLandsOnAWholeMinute() {
        val (start, end) = SheetTimes.movedToStart(
            start = at(iso = "2026-11-30T09:00:00Z"),
            end = at(iso = "2026-11-30T09:45:00Z"),
            newStart = at(iso = "2026-12-02T13:07:10Z"),
            step = null,
            range = range,
        )
        assertEquals(
            expected = at(iso = "2026-12-02T13:07:00Z"),
            actual = start,
        )
        assertEquals(
            expected = 45.minutes,
            actual = end - start,
        )
    }

    @Test
    fun aTaskLongerThanTheRangeStartsAtTheRangeStart() {
        val (start, end) = SheetTimes.movedToStart(
            start = range.start,
            end = range.start + 50.days,
            newStart = range.start + 2.days,
            step = 1.days,
            range = range,
        )
        assertEquals(
            expected = range.start,
            actual = start,
        )
        assertEquals(
            expected = 50.days,
            actual = end - start,
        )
    }

    @Test
    fun aNewEndPastTheRangeStopsAtTheRangeEnd() {
        assertEquals(
            expected = range.end,
            actual = SheetTimes.resizedToEnd(
                start = at(iso = "2026-11-30T09:00:00Z"),
                newEnd = range.end + 10.days,
                step = 15.minutes,
                range = range,
            ),
        )
        val start = at(iso = "2026-11-30T09:00:00Z")
        assertEquals(
            expected = start + 1.minutes,
            actual = SheetTimes.resizedToEnd(
                start = start,
                newEnd = start,
                step = null,
                range = range,
            ),
        )
    }

    @Test
    fun aNewEndForATaskTooCloseToTheRangeEndForOneStepStopsAtTheRangeEnd() {
        val lastDayStart = range.end - 1.days
        assertEquals(
            expected = range.end,
            actual = SheetTimes.resizedToEnd(
                start = lastDayStart,
                newEnd = range.end,
                step = 7.days,
                range = range,
            ),
        )
        assertEquals(
            expected = range.end,
            actual = SheetTimes.resizedToEnd(
                start = lastDayStart,
                newEnd = lastDayStart,
                step = 7.days,
                range = range,
            ),
        )
    }
}
