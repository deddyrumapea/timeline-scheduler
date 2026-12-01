package com.deddyrumapea.scheduler.presentation.uitest

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

class SampleTasks(
    now: Instant,
    zone: TimeZone,
) {
    val currentHourStart: Instant = now.toLocalDateTime(timeZone = zone).let { local ->
        LocalDateTime(
            date = local.date,
            time = LocalTime(
                hour = local.hour,
                minute = 0,
            ),
        ).toInstant(timeZone = zone)
    }

    val all: List<Task> = listOf(
        task(
            id = "outline",
            title = WriteUpOutline,
            startMinutesFromHour = -120,
            lengthMinutes = 90,
            hue = TaskHue.Teal,
        ),
        task(
            id = "review",
            title = DesignReview,
            startMinutesFromHour = -30,
            lengthMinutes = 90,
            hue = TaskHue.Indigo,
        ),
        task(
            id = "standup",
            title = Standup,
            startMinutesFromHour = 60,
            lengthMinutes = 15,
            hue = TaskHue.Amber,
        ),
        task(
            id = "contract",
            title = ApiContract,
            startMinutesFromHour = 90,
            lengthMinutes = 120,
            hue = TaskHue.Teal,
        ),
        task(
            id = "sync",
            title = TeamSync,
            startMinutesFromHour = 120,
            lengthMinutes = 60,
            hue = TaskHue.Rose,
        ),
    )

    fun minutesFromHour(minutes: Int): Instant = currentHourStart + minutes.minutes

    private fun task(
        id: String,
        title: String,
        startMinutesFromHour: Int,
        lengthMinutes: Int,
        hue: TaskHue,
    ): Task {
        val start = minutesFromHour(minutes = startMinutesFromHour)
        return Task(
            id = id,
            title = title,
            start = start,
            end = start + lengthMinutes.minutes,
            hue = hue,
        )
    }

    companion object {
        const val WriteUpOutline = "Write-up outline"
        const val DesignReview = "Design review"
        const val Standup = "Standup"
        const val ApiContract = "API contract"
        const val TeamSync = "Team sync"
    }
}
