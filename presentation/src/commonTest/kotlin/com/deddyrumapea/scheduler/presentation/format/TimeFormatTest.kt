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

    private val origin = Instant.parse("2026-11-16T00:00:00Z")
    private fun at(h: Int, m: Int = 0) = origin + 11.days + h.hours + m.minutes

    @Test
    fun durationFormatting() {
        assertEquals("2h 30m", TimeFormat.duration(150.minutes))
        assertEquals("45m", TimeFormat.duration(45.minutes))
        assertEquals("1d 6h", TimeFormat.duration(30.hours))
        assertEquals("-1h 15m", TimeFormat.signedDuration((-75).minutes))
        assertEquals("+45m", TimeFormat.signedDuration(45.minutes))
        assertEquals("0m", TimeFormat.signedDuration(0.minutes))
    }

    @Test
    fun approxDurationForNowButton() {
        assertEquals("1 minute", TimeFormat.approxDuration(10.seconds))
        assertEquals("25 minutes", TimeFormat.approxDuration((-25).minutes))
        assertEquals("3 hours", TimeFormat.approxDuration(2.hours + 40.minutes))
        assertEquals("1 hour", TimeFormat.approxDuration(70.minutes))
        assertEquals("4 days", TimeFormat.approxDuration(4.days + 3.hours))
    }

    @Test
    fun clockLabelAddsDayOnlyWhenItDiffers() {
        val zone = TimeZone.UTC
        assertEquals("11:00", TimeFormat.clock(at(11), at(9), zone))
        assertEquals("Sat 01:00", TimeFormat.clock(at(25), at(9), zone))
    }

    @Test
    fun snapLabels() {
        assertEquals("15m", TimeFormat.snapChip(15.minutes))
        assertEquals("1w", TimeFormat.snapChip(7.days))
        assertEquals("Off", TimeFormat.snapChip(null))
        assertEquals("15 min", TimeFormat.snapLong(15.minutes))
        assertEquals("1 day", TimeFormat.snapLong(1.days))
    }
}
