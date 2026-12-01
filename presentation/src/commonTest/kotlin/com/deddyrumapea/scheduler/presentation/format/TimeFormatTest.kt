package com.deddyrumapea.scheduler.presentation.format

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TimeFormatTest {

    private val origin = Instant.parse(input = "2026-11-16T00:00:00Z")
    private fun at(hour: Int) = origin + 11.days + hour.hours

    @Test
    fun durationFormatting() {
        assertEquals(
            expected = "2h 30m",
            actual = TimeFormat.duration(d = 150.minutes),
        )
        assertEquals(
            expected = "45m",
            actual = TimeFormat.duration(d = 45.minutes),
        )
        assertEquals(
            expected = "1d 6h",
            actual = TimeFormat.duration(d = 30.hours),
        )
        assertEquals(
            expected = "-1h 15m",
            actual = TimeFormat.signedDuration(d = (-75).minutes),
        )
        assertEquals(
            expected = "+45m",
            actual = TimeFormat.signedDuration(d = 45.minutes),
        )
        assertEquals(
            expected = "0m",
            actual = TimeFormat.signedDuration(d = 0.minutes),
        )
    }

    @Test
    fun approxDurationForNowButton() {
        assertEquals(
            expected = "1 minute",
            actual = TimeFormat.spokenApproxDuration(d = 10.seconds),
        )
        assertEquals(
            expected = "25 minutes",
            actual = TimeFormat.spokenApproxDuration(d = (-25).minutes),
        )
        assertEquals(
            expected = "3 hours",
            actual = TimeFormat.spokenApproxDuration(d = 2.hours + 40.minutes),
        )
        assertEquals(
            expected = "1 hour",
            actual = TimeFormat.spokenApproxDuration(d = 70.minutes),
        )
        assertEquals(
            expected = "4 days",
            actual = TimeFormat.spokenApproxDuration(d = 4.days + 3.hours),
        )
    }

    @Test
    fun clockLabelAddsDayOnlyWhenItDiffers() {
        val zone = TimeZone.UTC
        assertEquals(
            expected = "11:00",
            actual = TimeFormat.sheetChipTime(
                time = at(hour = 11),
                reference = at(hour = 9),
                zone = zone,
            ),
        )
        assertEquals(
            expected = "Sat 01:00",
            actual = TimeFormat.sheetChipTime(
                time = at(hour = 25),
                reference = at(hour = 9),
                zone = zone,
            ),
        )
    }

    @Test
    fun snapLabels() {
        assertEquals(
            expected = "15m",
            actual = TimeFormat.snapChip(step = 15.minutes),
        )
        assertEquals(
            expected = "1w",
            actual = TimeFormat.snapChip(step = 7.days),
        )
        assertEquals(
            expected = "Off",
            actual = TimeFormat.snapChip(step = null),
        )
        assertEquals(
            expected = "15 min",
            actual = TimeFormat.snapToastLabel(step = 15.minutes),
        )
        assertEquals(
            expected = "1 day",
            actual = TimeFormat.snapToastLabel(step = 1.days),
        )
    }
}
