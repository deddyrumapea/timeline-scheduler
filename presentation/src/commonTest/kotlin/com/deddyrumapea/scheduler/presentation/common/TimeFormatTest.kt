package com.deddyrumapea.scheduler.presentation.common

import com.deddyrumapea.scheduler.domain.model.TimeScale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone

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

    @Test
    fun clockTimesArePaddedToTwoDigits() {
        assertEquals(
            expected = "07:05",
            actual = TimeFormat.hhmm(
                t = LocalDateTime(
                    year = 2026,
                    month = 11,
                    day = 27,
                    hour = 7,
                    minute = 5,
                ),
            ),
        )
        assertEquals(
            expected = "Mon",
            actual = TimeFormat.dayShort(day = DayOfWeek.MONDAY),
        )
        assertEquals(
            expected = "Sep",
            actual = TimeFormat.monthShort(month = Month.SEPTEMBER),
        )
    }

    @Test
    fun axisTicksShowTheUnitOfEachScale() {
        val friday = at(hour = 9) + 30.minutes
        assertEquals(
            expected = "09:30",
            actual = TimeFormat.axisTickLabel(
                scale = TimeScale.Hour,
                time = friday,
                zone = TimeZone.UTC,
            ),
        )
        assertEquals(
            expected = "Fri 27",
            actual = TimeFormat.axisTickLabel(
                scale = TimeScale.Day,
                time = friday,
                zone = TimeZone.UTC,
            ),
        )
        assertEquals(
            expected = "27 Nov",
            actual = TimeFormat.axisTickLabel(
                scale = TimeScale.Week,
                time = friday,
                zone = TimeZone.UTC,
            ),
        )
    }

    @Test
    fun pillsShowOneFinerUnitThanTheAxis() {
        val friday = at(hour = 9) + 30.minutes
        assertEquals(
            expected = "09:30",
            actual = TimeFormat.timePillLabel(
                scale = TimeScale.Hour,
                time = friday,
                zone = TimeZone.UTC,
            ),
        )
        assertEquals(
            expected = "Fri 09:30",
            actual = TimeFormat.timePillLabel(
                scale = TimeScale.Day,
                time = friday,
                zone = TimeZone.UTC,
            ),
        )
        assertEquals(
            expected = "Fri 27",
            actual = TimeFormat.timePillLabel(
                scale = TimeScale.Week,
                time = friday,
                zone = TimeZone.UTC,
            ),
        )
    }

    @Test
    fun labelsUseTheGivenZone() {
        val lateFridayUtcIsSaturdayInJakarta = at(hour = 20)
        val jakarta = UtcOffset(hours = 7).asTimeZone()
        assertEquals(
            expected = "Sat 03:00",
            actual = TimeFormat.timePillLabel(
                scale = TimeScale.Day,
                time = lateFridayUtcIsSaturdayInJakarta,
                zone = jakarta,
            ),
        )
        assertEquals(
            expected = "28 Nov",
            actual = TimeFormat.axisTickLabel(
                scale = TimeScale.Week,
                time = lateFridayUtcIsSaturdayInJakarta,
                zone = jakarta,
            ),
        )
    }

    @Test
    fun aRangeShowsDaysOnlyWhenItCrossesMidnight() {
        assertEquals(
            expected = "09:00 - 11:30",
            actual = TimeFormat.range(
                start = at(hour = 9),
                end = at(hour = 11) + 30.minutes,
                zone = TimeZone.UTC,
            ),
        )
        assertEquals(
            expected = "Fri 22:00 - Sat 01:15",
            actual = TimeFormat.range(
                start = at(hour = 22),
                end = at(hour = 25) + 15.minutes,
                zone = TimeZone.UTC,
            ),
        )
        assertEquals(
            expected = "Fri 23:00 - Sat 00:00",
            actual = TimeFormat.range(
                start = at(hour = 23),
                end = at(hour = 24),
                zone = TimeZone.UTC,
            ),
        )
    }

    @Test
    fun aRangeOfAWeekOrMoreShowsDatesSoTheSameWeekdayIsNotAmbiguous() {
        assertEquals(
            expected = "Fri 09:00 - Thu 09:00",
            actual = TimeFormat.range(
                start = at(hour = 9),
                end = at(hour = 9) + 6.days,
                zone = TimeZone.UTC,
            ),
        )
        assertEquals(
            expected = "Fri 27 Nov 09:00 - Fri 18 Dec 10:00",
            actual = TimeFormat.range(
                start = at(hour = 9),
                end = at(hour = 10) + 21.days,
                zone = TimeZone.UTC,
            ),
        )
    }

    @Test
    fun relativeDatesNameNearbyDaysAndAddTheYearOnlyWhenItDiffers() {
        val today = LocalDate(
            year = 2026,
            month = 12,
            day = 31,
        )
        assertEquals(
            expected = "Today",
            actual = TimeFormat.relativeDate(
                date = today,
                today = today,
            ),
        )
        assertEquals(
            expected = "Tomorrow",
            actual = TimeFormat.relativeDate(
                date = LocalDate(
                    year = 2027,
                    month = 1,
                    day = 1,
                ),
                today = today,
            ),
        )
        assertEquals(
            expected = "Yesterday",
            actual = TimeFormat.relativeDate(
                date = LocalDate(
                    year = 2026,
                    month = 12,
                    day = 30,
                ),
                today = today,
            ),
        )
        assertEquals(
            expected = "Mon 28 Dec",
            actual = TimeFormat.relativeDate(
                date = LocalDate(
                    year = 2026,
                    month = 12,
                    day = 28,
                ),
                today = today,
            ),
        )
        assertEquals(
            expected = "Sat 2 Jan 2027",
            actual = TimeFormat.relativeDate(
                date = LocalDate(
                    year = 2027,
                    month = 1,
                    day = 2,
                ),
                today = today,
            ),
        )
    }

    @Test
    fun monthYearAndOverlineSpellTheDate() {
        val date = LocalDate(
            year = 2027,
            month = 2,
            day = 5,
        )
        assertEquals(
            expected = "February 2027",
            actual = TimeFormat.monthYear(date = date),
        )
        assertEquals(
            expected = "Fri 5 Feb",
            actual = TimeFormat.appBarOverline(date = date),
        )
    }

    @Test
    fun durationsDropZeroPartsAndSeconds() {
        assertEquals(
            expected = "0m",
            actual = TimeFormat.duration(d = 0.minutes),
        )
        assertEquals(
            expected = "0m",
            actual = TimeFormat.duration(d = 45.seconds),
        )
        assertEquals(
            expected = "2d",
            actual = TimeFormat.duration(d = 2.days),
        )
        assertEquals(
            expected = "1d 5m",
            actual = TimeFormat.duration(d = 1.days + 5.minutes),
        )
        assertEquals(
            expected = "1h 15m",
            actual = TimeFormat.duration(d = (-75).minutes),
        )
        assertEquals(
            expected = "0m",
            actual = TimeFormat.signedDuration(d = 30.seconds),
        )
    }

    @Test
    fun spokenDurationsSwitchToDaysAfterThirtySixHours() {
        assertEquals(
            expected = "36 hours",
            actual = TimeFormat.spokenApproxDuration(d = 36.hours - 1.minutes),
        )
        assertEquals(
            expected = "2 days",
            actual = TimeFormat.spokenApproxDuration(d = 36.hours),
        )
        assertEquals(
            expected = "1 minute",
            actual = TimeFormat.spokenApproxDuration(d = 0.minutes),
        )
    }

    @Test
    fun everySnapOptionHasAChipAndAToastLabel() {
        assertEquals(
            expected = listOf("5m", "15m", "30m", "1h", "Off"),
            actual = TimeScale.Hour.snapOptions.map { TimeFormat.snapChip(step = it) },
        )
        assertEquals(
            expected = listOf("1h", "6h", "12h", "1d", "Off"),
            actual = TimeScale.Day.snapOptions.map { TimeFormat.snapChip(step = it) },
        )
        assertEquals(
            expected = listOf("1d", "1w", "Off"),
            actual = TimeScale.Week.snapOptions.map { TimeFormat.snapChip(step = it) },
        )
        assertEquals(
            expected = listOf("5 min", "15 min", "30 min", "1 h", "1 h", "6 h", "12 h", "1 day", "1 day", "1 week"),
            actual = TimeScale.entries
                .flatMap { it.snapOptions }
                .filterNotNull()
                .map { TimeFormat.snapToastLabel(step = it) },
        )
        assertEquals(
            expected = "2 weeks",
            actual = TimeFormat.snapToastLabel(step = 14.days),
        )
        assertEquals(
            expected = "10 days",
            actual = TimeFormat.snapToastLabel(step = 10.days),
        )
    }
}
