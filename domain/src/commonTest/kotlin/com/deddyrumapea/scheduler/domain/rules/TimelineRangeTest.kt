package com.deddyrumapea.scheduler.domain.rules

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimeSpan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toLocalDateTime

class TimelineRangeTest {

    private val fridayMorning = Instant.parse(input = "2026-11-27T10:40:00Z")
    private val oneWeek = 7.days

    private fun at(iso: String) = Instant.parse(input = iso)

    private fun task(
        start: Instant,
        end: Instant,
    ) = Task(
        id = "far",
        title = "Far away",
        start = start,
        end = end,
        hue = TaskHue.Violet,
    )

    private fun assertStartsOnMondayMidnight(
        range: TimeSpan,
        zone: TimeZone,
    ) {
        val localStart = range.start.toLocalDateTime(timeZone = zone)
        assertEquals(
            expected = DayOfWeek.MONDAY,
            actual = localStart.dayOfWeek,
        )
        assertEquals(
            expected = LocalTime(
                hour = 0,
                minute = 0,
            ),
            actual = localStart.time,
        )
    }

    private fun assertWholeWeeks(range: TimeSpan) {
        assertEquals(
            expected = 0L,
            actual = range.length.inWholeMilliseconds % oneWeek.inWholeMilliseconds,
        )
    }

    @Test
    fun withoutTasksItSpansFourWeeksBackToThirteenAheadInWholeWeeksFromAMonday() {
        val range = TimelineRange.around(
            now = fridayMorning,
            zone = TimeZone.UTC,
            tasks = emptyList(),
        )
        assertEquals(
            expected = TimeSpan(
                start = at(iso = "2026-10-26T00:00:00Z"),
                end = at(iso = "2027-03-01T00:00:00Z"),
            ),
            actual = range,
        )
        assertTrue(range.start <= fridayMorning - oneWeek * 4)
        assertTrue(range.end >= fridayMorning + oneWeek * 13)
        assertWholeWeeks(range = range)
    }

    @Test
    fun theMondayIsTheLocalMondayOfTheGivenZone() {
        val tokyo = UtcOffset(hours = 9).asTimeZone()
        val sundayEveningUtcIsMondayInTokyo = at(iso = "2026-11-29T20:00:00Z")
        val range = TimelineRange.around(
            now = sundayEveningUtcIsMondayInTokyo,
            zone = tokyo,
            tasks = emptyList(),
        )
        assertStartsOnMondayMidnight(
            range = range,
            zone = tokyo,
        )
        assertEquals(
            expected = at(iso = "2026-11-01T15:00:00Z"),
            actual = range.start,
        )
        assertWholeWeeks(range = range)
    }

    @Test
    fun aMondayMidnightStartIsKeptAsIs() {
        val mondayMidnight = at(iso = "2026-11-30T00:00:00Z")
        val range = TimelineRange.around(
            now = mondayMidnight + oneWeek * 4,
            zone = TimeZone.UTC,
            tasks = emptyList(),
        )
        assertEquals(
            expected = mondayMidnight,
            actual = range.start,
        )
    }

    @Test
    fun anOldTaskWidensTheStartBackToItsMonday() {
        val wednesdayLongAgo = at(iso = "2026-06-10T09:00:00Z")
        val range = TimelineRange.around(
            now = fridayMorning,
            zone = TimeZone.UTC,
            tasks = listOf(
                task(
                    start = wednesdayLongAgo,
                    end = wednesdayLongAgo + 2.hours,
                ),
            ),
        )
        assertEquals(
            expected = at(iso = "2026-06-08T00:00:00Z"),
            actual = range.start,
        )
        assertTrue(range.end >= fridayMorning + oneWeek * 13)
        assertWholeWeeks(range = range)
    }

    @Test
    fun aFarFutureTaskWidensTheEndByWholeWeeksJustPastIt() {
        val farEnd = at(iso = "2027-08-04T12:00:00Z")
        val range = TimelineRange.around(
            now = fridayMorning,
            zone = TimeZone.UTC,
            tasks = listOf(
                task(
                    start = farEnd - 3.days,
                    end = farEnd,
                ),
            ),
        )
        assertEquals(
            expected = at(iso = "2026-10-26T00:00:00Z"),
            actual = range.start,
        )
        assertTrue(range.end >= farEnd)
        assertTrue(range.end - oneWeek < farEnd)
        assertWholeWeeks(range = range)
    }

    @Test
    fun aTaskEndingExactlyOnAWeekBoundaryAddsNoExtraWeek() {
        val boundary = at(iso = "2027-06-07T00:00:00Z")
        val range = TimelineRange.around(
            now = fridayMorning,
            zone = TimeZone.UTC,
            tasks = listOf(
                task(
                    start = boundary - 1.days,
                    end = boundary,
                ),
            ),
        )
        assertEquals(
            expected = boundary,
            actual = range.end,
        )
    }

    @Test
    fun everyTaskFitsInsideTheRange() {
        val tasks = listOf(
            task(
                start = at(iso = "2025-12-31T23:00:00Z"),
                end = at(iso = "2026-01-01T01:00:00Z"),
            ),
            task(
                start = at(iso = "2028-02-28T10:00:00Z"),
                end = at(iso = "2028-03-01T10:00:00Z"),
            ),
        )
        val range = TimelineRange.around(
            now = fridayMorning,
            zone = TimeZone.UTC,
            tasks = tasks,
        )
        tasks.forEach {
            assertTrue(it.start >= range.start && it.end <= range.end)
        }
        assertStartsOnMondayMidnight(
            range = range,
            zone = TimeZone.UTC,
        )
        assertWholeWeeks(range = range)
    }
}
