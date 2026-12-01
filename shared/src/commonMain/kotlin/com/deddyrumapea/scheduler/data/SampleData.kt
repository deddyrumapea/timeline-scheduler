package com.deddyrumapea.scheduler.data

import com.deddyrumapea.scheduler.model.Task
import com.deddyrumapea.scheduler.model.TaskHue
import com.deddyrumapea.scheduler.model.TimeRange
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

object SampleData {

    /**
     * About four months: from the Monday four weeks back to thirteen weeks ahead, local midnight,
     * widened to whole weeks around any saved task outside that. Anchoring on a Monday makes day
     * and week snapping line up with the calendar.
     */
    fun timelineRange(now: Instant, zone: TimeZone, tasks: List<Task> = emptyList()): TimeRange {
        val start = mondayOf(minOf(now - (WeeksBack * 7).days, tasks.minOfOrNull { it.start } ?: now), zone)
        val lastEnd = maxOf(now + (WeeksAhead * 7).days, tasks.maxOfOrNull { it.end } ?: now)
        var end = start + 7.days
        while (end < lastEnd) end += 7.days
        return TimeRange(start, end)
    }

    private fun mondayOf(time: Instant, zone: TimeZone): Instant {
        val date = time.toLocalDateTime(zone).date
        val monday: LocalDate = date.minus(date.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
        return monday.atStartOfDayIn(zone)
    }

    private const val WeeksBack = 4
    private const val WeeksAhead = 13

    /**
     * The design's sample day, shifted so it is always around "now": the block starts two hours
     * before the current hour. That way the first launch always shows past, current and upcoming
     * work no matter when the app is opened. A few tasks on other days give Day and Week content.
     */
    fun tasks(now: Instant, zone: TimeZone): List<Task> {
        val local = now.toLocalDateTime(zone)
        val todayStart = local.date.atStartOfDayIn(zone)
        val base = todayStart + (local.hour - 2).hours
        fun at(hour: Double) = base + (hour * 60).toLong().minutes
        fun day(offset: Int, hour: Int) = todayStart + offset.days + hour.hours

        return listOf(
            Task("t1", "Write-up outline", at(0.0), at(1.5), TaskHue.Slate),
            Task("t2", "Design review", at(0.5), at(2.0), TaskHue.Indigo),
            Task("t3", "Standup", at(2.0), at(2.25), TaskHue.Amber),
            Task("t4", "API contract", at(1.25), at(3.75), TaskHue.Teal),
            Task("t5", "Snap engine", at(2.5), at(5.0), TaskHue.Violet),
            Task("t6", "Gesture QA", at(3.0), at(4.5), TaskHue.Rose),
            Task("t7", "Lunch", at(4.0), at(5.0), TaskHue.Amber),
            Task("t8", "Release cut", at(4.5), at(6.0), TaskHue.Indigo),
            Task("t9", "Sprint planning", day(-1, 10), day(-1, 12), TaskHue.Teal),
            Task("t10", "Accessibility pass", day(1, 9), day(1, 17), TaskHue.Violet),
            Task("t11", "Team offsite", day(3, 9), day(4, 18), TaskHue.Rose),
            Task("t12", "Beta rollout", day(6, 0), day(10, 0), TaskHue.Indigo),
        )
    }
}
