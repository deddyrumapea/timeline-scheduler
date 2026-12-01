package com.deddyrumapea.scheduler.presentation.format

import com.deddyrumapea.scheduler.domain.model.TimeScale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.absoluteValue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Every string the timeline shows for a time or a length. English only, like the design. */
object TimeFormat {

    private const val MinutesPerHour = 60
    private const val MinutesPerDay = 24 * MinutesPerHour
    private const val DaysPerWeek = 7
    private const val ShortNameLength = 3

    fun hhmm(t: LocalDateTime): String = "${t.hour.twoDigits()}:${t.minute.twoDigits()}"

    fun dayShort(day: DayOfWeek): String = day.name.take(ShortNameLength).capitalized()

    fun monthShort(month: Month): String = month.name.take(ShortNameLength).capitalized()

    /** Header tick label: `08:00`, `Mon 23`, `23 Nov`. */
    fun axisLabel(
        scale: TimeScale,
        time: Instant,
        zone: TimeZone,
    ): String {
        val local = time.toLocalDateTime(timeZone = zone)
        return when (scale) {
            TimeScale.Hour -> hhmm(t = local)
            TimeScale.Day -> "${dayShort(day = local.dayOfWeek)} ${local.day}"
            TimeScale.Week -> "${local.day} ${monthShort(month = local.month)}"
        }
    }

    /** Label for a time pill on the axis (now, or a dragged edge). */
    fun pillLabel(
        scale: TimeScale,
        time: Instant,
        zone: TimeZone,
    ): String {
        val local = time.toLocalDateTime(timeZone = zone)
        return when (scale) {
            TimeScale.Hour -> hhmm(t = local)
            TimeScale.Day -> "${dayShort(day = local.dayOfWeek)} ${hhmm(t = local)}"
            TimeScale.Week -> "${dayShort(day = local.dayOfWeek)} ${local.day}"
        }
    }

    /** `09:15 - 11:45` within a day, `Mon 09:15 - Tue 11:45` across days. */
    fun range(
        start: Instant,
        end: Instant,
        zone: TimeZone,
    ): String {
        val localStart = start.toLocalDateTime(timeZone = zone)
        val localEnd = end.toLocalDateTime(timeZone = zone)
        return if (localStart.date == localEnd.date) {
            "${hhmm(t = localStart)} - ${hhmm(t = localEnd)}"
        } else {
            "${dayAndTime(local = localStart)} - ${dayAndTime(local = localEnd)}"
        }
    }

    /** `11:00` on the same day as [reference], `Sat 11:00` on any other day. For the sheet's time chips. */
    fun clock(
        time: Instant,
        reference: Instant,
        zone: TimeZone,
    ): String {
        val local = time.toLocalDateTime(timeZone = zone)
        val sameDay = local.date == reference.toLocalDateTime(timeZone = zone).date
        return if (sameDay) hhmm(t = local) else dayAndTime(local = local)
    }

    /** `Today`, `Tomorrow`, `Yesterday`, or `Fri 27 Nov` (with the year when it is not this year). */
    fun relativeDate(
        date: LocalDate,
        today: LocalDate,
    ): String = when (date.toEpochDays() - today.toEpochDays()) {
        0L -> "Today"
        1L -> "Tomorrow"
        -1L -> "Yesterday"
        else -> overline(date = date) + if (date.year != today.year) " ${date.year}" else ""
    }

    /** `December 2026`, the calendar's header. */
    fun monthYear(date: LocalDate): String = date.month.name.capitalized() + " ${date.year}"

    /** `Fri 27 Nov`, the app bar overline. */
    fun overline(date: LocalDate): String =
        "${dayShort(day = date.dayOfWeek)} ${date.day} ${monthShort(month = date.month)}"

    /** `2h 30m`, `45m`, `1d 6h`. Sign is dropped; see [signedDuration]. */
    fun duration(d: Duration): String {
        val totalMinutes = d.inWholeMinutes.absoluteValue
        val days = totalMinutes / MinutesPerDay
        val hours = (totalMinutes % MinutesPerDay) / MinutesPerHour
        val minutes = totalMinutes % MinutesPerHour
        val parts = buildList {
            if (days > 0) add("${days}d")
            if (hours > 0) add("${hours}h")
            if (minutes > 0) add("${minutes}m")
        }
        return if (parts.isEmpty()) "0m" else parts.joinToString(" ")
    }

    /** `-1h 15m`, `+45m`, `0m`. */
    fun signedDuration(d: Duration): String = when {
        d.isNegative() -> "-${duration(d = d)}"
        d.inWholeMinutes == 0L -> "0m"
        else -> "+${duration(d = d)}"
    }

    /** Spoken distance for the now button: `25 minutes`, `3 hours`, `4 days`. Sign is dropped. */
    fun approxDuration(d: Duration): String {
        val minutes = d.inWholeMinutes.absoluteValue
        return when {
            minutes < MinutesPerHour -> plural(
                count = minutes.coerceAtLeast(1),
                word = "minute",
            )
            minutes < 36 * MinutesPerHour -> plural(
                count = (minutes + MinutesPerHour / 2) / MinutesPerHour,
                word = "hour",
            )
            else -> plural(
                count = (minutes + MinutesPerDay / 2) / MinutesPerDay,
                word = "day",
            )
        }
    }

    /** Compact snap label for chips: `15m`, `1h`, `1d`, `1w`, `Off`. */
    fun snapChip(step: Duration?): String = when {
        step == null -> "Off"
        step.isWholeWeeks() -> "${step.inWholeDays / DaysPerWeek}w"
        step >= 1.days -> "${step.inWholeDays}d"
        step >= 1.hours -> "${step.inWholeHours}h"
        else -> "${step.inWholeMinutes}m"
    }

    /** Long snap label for the toast: `15 min`, `1 h`, `1 day`, `1 week`. */
    fun snapLong(step: Duration): String = when {
        step.isWholeWeeks() -> plural(
            count = step.inWholeDays / DaysPerWeek,
            word = "week",
        )
        step >= 1.days -> plural(
            count = step.inWholeDays,
            word = "day",
        )
        step >= 1.hours -> "${step.inWholeHours} h"
        else -> "${step.inWholeMinutes} min"
    }

    private fun dayAndTime(local: LocalDateTime): String = "${dayShort(day = local.dayOfWeek)} ${hhmm(t = local)}"

    private fun Duration.isWholeWeeks(): Boolean = this >= DaysPerWeek.days && inWholeDays % DaysPerWeek == 0L

    private fun plural(
        count: Long,
        word: String,
    ) = if (count == 1L) "1 $word" else "$count ${word}s"

    private fun String.capitalized() = lowercase().replaceFirstChar { it.uppercase() }

    private fun Int.twoDigits() = toString().padStart(
        length = 2,
        padChar = '0',
    )
}
