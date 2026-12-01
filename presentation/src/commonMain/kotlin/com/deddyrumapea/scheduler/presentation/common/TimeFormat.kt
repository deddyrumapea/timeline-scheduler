package com.deddyrumapea.scheduler.presentation.common

import com.deddyrumapea.scheduler.domain.model.TimeScale
import kotlin.math.absoluteValue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

object TimeFormat {

    private const val MinutesPerHour = 60
    private const val MinutesPerDay = 24 * MinutesPerHour
    private const val DaysPerWeek = 7
    private const val ShortNameLength = 3
    private const val HoursBeforeCountingInDays = 36

    fun hhmm(t: LocalDateTime): String = "${t.hour.twoDigits()}:${t.minute.twoDigits()}"

    fun dayShort(day: DayOfWeek): String = day.name.take(ShortNameLength).capitalized()

    fun monthShort(month: Month): String = month.name.take(ShortNameLength).capitalized()

    fun axisTickLabel(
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

    fun timePillLabel(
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

    fun range(
        start: Instant,
        end: Instant,
        zone: TimeZone,
    ): String {
        val localStart = start.toLocalDateTime(timeZone = zone)
        val localEnd = end.toLocalDateTime(timeZone = zone)
        val spansAWeekOrMore = localEnd.date.toEpochDays() - localStart.date.toEpochDays() >= DaysPerWeek
        return when {
            localStart.date == localEnd.date -> "${hhmm(t = localStart)} - ${hhmm(t = localEnd)}"
            spansAWeekOrMore -> "${dateAndTime(local = localStart)} - ${dateAndTime(local = localEnd)}"
            else -> "${dayAndTime(local = localStart)} - ${dayAndTime(local = localEnd)}"
        }
    }

    private fun dateAndTime(local: LocalDateTime): String = "${appBarOverline(date = local.date)} ${hhmm(t = local)}"

    fun sheetChipTime(
        time: Instant,
        reference: Instant,
        zone: TimeZone,
    ): String {
        val local = time.toLocalDateTime(timeZone = zone)
        val sameDay = local.date == reference.toLocalDateTime(timeZone = zone).date
        return if (sameDay) hhmm(t = local) else dayAndTime(local = local)
    }

    fun relativeDate(
        date: LocalDate,
        today: LocalDate,
    ): String = when (date.toEpochDays() - today.toEpochDays()) {
        0L -> "Today"
        1L -> "Tomorrow"
        -1L -> "Yesterday"
        else -> appBarOverline(date = date) + if (date.year != today.year) " ${date.year}" else ""
    }

    fun monthYear(date: LocalDate): String = date.month.name.capitalized() + " ${date.year}"

    fun appBarOverline(date: LocalDate): String =
        "${dayShort(day = date.dayOfWeek)} ${date.day} ${monthShort(month = date.month)}"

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

    fun signedDuration(d: Duration): String = when {
        d.isNegative() -> "-${duration(d = d)}"
        d.inWholeMinutes == 0L -> "0m"
        else -> "+${duration(d = d)}"
    }

    fun spokenApproxDuration(d: Duration): String {
        val minutes = d.inWholeMinutes.absoluteValue
        return when {
            minutes < MinutesPerHour -> plural(
                count = minutes.coerceAtLeast(1),
                word = "minute",
            )
            minutes < HoursBeforeCountingInDays * MinutesPerHour -> plural(
                count = (minutes + MinutesPerHour / 2) / MinutesPerHour,
                word = "hour",
            )
            else -> plural(
                count = (minutes + MinutesPerDay / 2) / MinutesPerDay,
                word = "day",
            )
        }
    }

    fun snapChip(step: Duration?): String = when {
        step == null -> "Off"
        step.isWholeWeeks() -> "${step.inWholeDays / DaysPerWeek}w"
        step >= 1.days -> "${step.inWholeDays}d"
        step >= 1.hours -> "${step.inWholeHours}h"
        else -> "${step.inWholeMinutes}m"
    }

    fun snapToastLabel(step: Duration): String = when {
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
