package com.deddyrumapea.scheduler.domain.timeline

import com.deddyrumapea.scheduler.domain.model.TimeRange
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
    private val origin = Instant.parse("2026-11-23T00:00:00Z") // a Monday
    private val range = TimeRange(origin, origin + 35.days)
    private fun at(s: String) = Instant.parse(s)

    @Test
    fun dayOptionsCoverTheWholeDay() {
        val options = SheetTimes.dayOptions(LocalDate(2026, 12, 15), 15.minutes, zone)
        assertEquals(96, options.size)
        assertEquals(at("2026-12-15T00:00:00Z"), options.first())
        assertEquals(at("2026-12-15T23:45:00Z"), options.last())
    }

    @Test
    fun wheelOnlyBelowADay() {
        assertTrue(SheetTimes.hasTimeWheel(15.minutes))
        assertTrue(SheetTimes.hasTimeWheel(null))
        assertFalse(SheetTimes.hasTimeWheel(1.days))
    }

    @Test
    fun anotherDayKeepsTheTimeOfDay() {
        val moved = SheetTimes.onDate(at("2026-11-30T09:30:00Z"), LocalDate(2026, 12, 15), zone)
        assertEquals(at("2026-12-15T09:30:00Z"), moved)
    }

    @Test
    fun newStartKeepsLengthAndStaysInRange() {
        val (s, e) = SheetTimes.withStart(at("2026-11-30T09:00:00Z"), at("2026-11-30T11:00:00Z"), at("2026-12-15T14:07:00Z"), 15.minutes, range)
        assertEquals(at("2026-12-15T14:00:00Z"), s)
        assertEquals(2.hours, e - s)
        val (late, lateEnd) = SheetTimes.withStart(s, e, range.end, 15.minutes, range)
        assertEquals(range.end, lateEnd)
        assertEquals(range.end - 2.hours, late)
    }

    @Test
    fun newEndRespectsTheMinimumLength() {
        val start = at("2026-11-30T09:00:00Z")
        assertEquals(start + 15.minutes, SheetTimes.withEnd(start, start - 1.hours, 15.minutes, range))
        assertEquals(at("2026-12-01T10:00:00Z"), SheetTimes.withEnd(start, at("2026-12-01T10:00:00Z"), 15.minutes, range))
    }
}
