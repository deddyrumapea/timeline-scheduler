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

    fun hhmm(t: LocalDateTime): String = "${t.hour.pad()}:${t.minute.pad()}"

    fun dayShort(day: DayOfWeek): String = day.name.take(3).lowercase().replaceFirstChar { it.uppercase() }

    fun monthShort(month: Month): String = month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }

    /** Header tick label: `08:00`, `Mon 23`, `23 Nov`. */
    fun axisLabel(scale: TimeScale, time: Instant, zone: TimeZone): String {
        val t = time.toLocalDateTime(zone)
        return when (scale) {
            TimeScale.Hour -> hhmm(t)
            TimeScale.Day -> "${dayShort(t.dayOfWeek)} ${t.day}"
            TimeScale.Week -> "${t.day} ${monthShort(t.month)}"
        }
    }

    /** Label for a time pill on the axis (now, or a dragged edge). */
    fun pillLabel(scale: TimeScale, time: Instant, zone: TimeZone): String {
        val t = time.toLocalDateTime(zone)
        return when (scale) {
            TimeScale.Hour -> hhmm(t)
            TimeScale.Day -> "${dayShort(t.dayOfWeek)} ${hhmm(t)}"
            TimeScale.Week -> "${dayShort(t.dayOfWeek)} ${t.day}"
        }
    }

    /** `09:15 - 11:45` within a day, `Mon 09:15 - Tue 11:45` across days. */
    fun range(start: Instant, end: Instant, zone: TimeZone): String {
        val s = start.toLocalDateTime(zone)
        val e = end.toLocalDateTime(zone)
        return if (s.date == e.date) "${hhmm(s)} - ${hhmm(e)}"
        else "${dayShort(s.dayOfWeek)} ${hhmm(s)} - ${dayShort(e.dayOfWeek)} ${hhmm(e)}"
    }

    /** `11:00` on the same day as [reference], `Sat 11:00` on any other day. For the sheet's time chips. */
    fun clock(time: Instant, reference: Instant, zone: TimeZone): String {
        val t = time.toLocalDateTime(zone)
        return if (t.date == reference.toLocalDateTime(zone).date) hhmm(t) else "${dayShort(t.dayOfWeek)} ${hhmm(t)}"
    }

    /** `Today`, `Tomorrow`, `Yesterday`, or `Fri 27 Nov` (with the year when it is not this year). */
    fun relativeDate(date: LocalDate, today: LocalDate): String = when (date.toEpochDays() - today.toEpochDays()) {
        0L -> "Today"
        1L -> "Tomorrow"
        -1L -> "Yesterday"
        else -> overline(date) + if (date.year != today.year) " ${date.year}" else ""
    }

    /** `December 2026`, the calendar's header. */
    fun monthYear(date: LocalDate): String =
        date.month.name.lowercase().replaceFirstChar { it.uppercase() } + " ${date.year}"

    /** `Fri 27 Nov`, the app bar overline. */
    fun overline(date: LocalDate): String = "${dayShort(date.dayOfWeek)} ${date.day} ${monthShort(date.month)}"

    /** `2h 30m`, `45m`, `1d 6h`. Sign is dropped; see [signedDuration]. */
    fun duration(d: Duration): String {
        val total = d.inWholeMinutes.absoluteValue
        val days = total / (24 * 60)
        val hours = (total % (24 * 60)) / 60
        val minutes = total % 60
        val parts = buildList {
            if (days > 0) add("${days}d")
            if (hours > 0) add("${hours}h")
            if (minutes > 0) add("${minutes}m")
        }
        return if (parts.isEmpty()) "0m" else parts.joinToString(" ")
    }

    /** `-1h 15m`, `+45m`, `0m`. */
    fun signedDuration(d: Duration): String = when {
        d.isNegative() -> "-${duration(d)}"
        d.inWholeMinutes == 0L -> "0m"
        else -> "+${duration(d)}"
    }

    /** Spoken distance for the now button: `25 minutes`, `3 hours`, `4 days`. Sign is dropped. */
    fun approxDuration(d: Duration): String {
        val minutes = d.inWholeMinutes.absoluteValue
        return when {
            minutes < 60 -> plural(minutes.coerceAtLeast(1), "minute")
            minutes < 36 * 60 -> plural((minutes + 30) / 60, "hour")
            else -> plural((minutes + 12 * 60) / (24 * 60), "day")
        }
    }

    /** Compact snap label for chips: `15m`, `1h`, `1d`, `1w`, `Off`. */
    fun snapChip(step: Duration?): String = when {
        step == null -> "Off"
        step >= 7.days && step.inWholeDays % 7 == 0L -> "${step.inWholeDays / 7}w"
        step >= 1.days -> "${step.inWholeDays}d"
        step >= 1.hours -> "${step.inWholeHours}h"
        else -> "${step.inWholeMinutes}m"
    }

    /** Long snap label for the toast: `15 min`, `1 h`, `1 day`, `1 week`. */
    fun snapLong(step: Duration): String = when {
        step >= 7.days && step.inWholeDays % 7 == 0L -> plural(step.inWholeDays / 7, "week")
        step >= 1.days -> plural(step.inWholeDays, "day")
        step >= 1.hours -> "${step.inWholeHours} h"
        else -> "${step.inWholeMinutes} min"
    }

    private fun plural(n: Long, word: String) = if (n == 1L) "1 $word" else "$n ${word}s"

    private fun Int.pad() = toString().padStart(2, '0')
}
