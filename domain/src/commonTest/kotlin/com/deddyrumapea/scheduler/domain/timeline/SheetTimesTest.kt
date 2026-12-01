package com.deddyrumapea.scheduler.domain.timeline

import com.deddyrumapea.scheduler.domain.model.ScrollableTimeRange
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SheetTimesTest {
    private val zone = TimeZone.UTC
    private val mondayOrigin = Instant.parse(input = "2026-11-23T00:00:00Z")
    private val range = ScrollableTimeRange(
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
}
