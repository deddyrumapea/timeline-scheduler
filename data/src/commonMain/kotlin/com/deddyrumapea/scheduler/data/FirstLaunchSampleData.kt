package com.deddyrumapea.scheduler.data

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal object FirstLaunchSampleData {

    private const val SampleDayStartsHoursBeforeCurrentHour = 2

    fun tasksSurroundingNow(
        now: Instant,
        zone: TimeZone,
    ): List<Task> {
        val local = now.toLocalDateTime(timeZone = zone)
        val todayStart = local.date.atStartOfDayIn(timeZone = zone)
        val sampleDayStart = todayStart + (local.hour - SampleDayStartsHoursBeforeCurrentHour).hours
        fun sampleHour(hour: Double) = sampleDayStart + (hour * 60).toLong().minutes
        fun otherDay(
            dayOffset: Int,
            hour: Int,
        ) = todayStart + dayOffset.days + hour.hours

        return listOf(
            Task(
                id = "t1",
                title = "Write-up outline",
                start = sampleHour(hour = 0.0),
                end = sampleHour(hour = 1.5),
                hue = TaskHue.Slate,
            ),
            Task(
                id = "t2",
                title = "Design review",
                start = sampleHour(hour = 0.5),
                end = sampleHour(hour = 2.0),
                hue = TaskHue.Indigo,
            ),
            Task(
                id = "t3",
                title = "Standup",
                start = sampleHour(hour = 2.0),
                end = sampleHour(hour = 2.25),
                hue = TaskHue.Amber,
            ),
            Task(
                id = "t4",
                title = "API contract",
                start = sampleHour(hour = 1.25),
                end = sampleHour(hour = 3.75),
                hue = TaskHue.Teal,
            ),
            Task(
                id = "t5",
                title = "Snap engine",
                start = sampleHour(hour = 2.5),
                end = sampleHour(hour = 5.0),
                hue = TaskHue.Violet,
            ),
            Task(
                id = "t6",
                title = "Gesture QA",
                start = sampleHour(hour = 3.0),
                end = sampleHour(hour = 4.5),
                hue = TaskHue.Rose,
            ),
            Task(
                id = "t7",
                title = "Lunch",
                start = sampleHour(hour = 4.0),
                end = sampleHour(hour = 5.0),
                hue = TaskHue.Amber,
            ),
            Task(
                id = "t8",
                title = "Release cut",
                start = sampleHour(hour = 4.5),
                end = sampleHour(hour = 6.0),
                hue = TaskHue.Indigo,
            ),
            Task(
                id = "t9",
                title = "Sprint planning",
                start = otherDay(
                    dayOffset = -1,
                    hour = 10,
                ),
                end = otherDay(
                    dayOffset = -1,
                    hour = 12,
                ),
                hue = TaskHue.Teal,
            ),
            Task(
                id = "t10",
                title = "Accessibility pass",
                start = otherDay(
                    dayOffset = 1,
                    hour = 9,
                ),
                end = otherDay(
                    dayOffset = 1,
                    hour = 17,
                ),
                hue = TaskHue.Violet,
            ),
            Task(
                id = "t11",
                title = "Team offsite",
                start = otherDay(
                    dayOffset = 3,
                    hour = 9,
                ),
                end = otherDay(
                    dayOffset = 4,
                    hour = 18,
                ),
                hue = TaskHue.Rose,
            ),
            Task(
                id = "t12",
                title = "Beta rollout",
                start = otherDay(
                    dayOffset = 6,
                    hour = 0,
                ),
                end = otherDay(
                    dayOffset = 10,
                    hour = 0,
                ),
                hue = TaskHue.Indigo,
            ),
        )
    }
}
