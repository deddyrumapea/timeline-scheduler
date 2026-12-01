package com.deddyrumapea.scheduler.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone

class FirstLaunchSampleDataTest {

    private val fridayMorning = Instant.parse(input = "2026-11-27T10:40:00Z")

    @Test
    fun theSampleHasPastCurrentAndUpcomingTasks() {
        val tasks = FirstLaunchSampleData.tasksSurroundingNow(
            now = fridayMorning,
            zone = TimeZone.UTC,
        )
        assertTrue(tasks.any { it.end <= fridayMorning })
        assertTrue(tasks.any { it.start <= fridayMorning && it.end > fridayMorning })
        assertTrue(tasks.any { it.start > fridayMorning })
    }

    @Test
    fun everySampleTaskHasAUniqueIdATitleAndAPositiveLength() {
        val tasks = FirstLaunchSampleData.tasksSurroundingNow(
            now = fridayMorning,
            zone = TimeZone.UTC,
        )
        assertEquals(
            expected = tasks.size,
            actual = tasks.map { it.id }.toSet().size,
        )
        tasks.forEach {
            assertTrue(
                actual = it.title.isNotBlank() && it.end > it.start,
                message = it.id,
            )
        }
    }

    @Test
    fun theSampleDayStartsTwoHoursBeforeTheCurrentLocalHour() {
        val first = FirstLaunchSampleData.tasksSurroundingNow(
            now = fridayMorning,
            zone = TimeZone.UTC,
        ).first()
        assertEquals(
            expected = Instant.parse(input = "2026-11-27T08:00:00Z"),
            actual = first.start,
        )
        val india = UtcOffset(
            hours = 5,
            minutes = 30,
        ).asTimeZone()
        val firstInIndia = FirstLaunchSampleData.tasksSurroundingNow(
            now = fridayMorning,
            zone = india,
        ).first()
        assertEquals(
            expected = Instant.parse(input = "2026-11-27T08:30:00Z"),
            actual = firstInIndia.start,
        )
    }

    @Test
    fun justAfterMidnightTheSampleStillCoversNow() {
        val justAfterMidnight = Instant.parse(input = "2026-11-27T00:30:00Z")
        val tasks = FirstLaunchSampleData.tasksSurroundingNow(
            now = justAfterMidnight,
            zone = TimeZone.UTC,
        )
        assertEquals(
            expected = Instant.parse(input = "2026-11-26T22:00:00Z"),
            actual = tasks.first().start,
        )
        assertTrue(tasks.any { it.start <= justAfterMidnight && it.end > justAfterMidnight })
    }
}
