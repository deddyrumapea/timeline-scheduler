package com.deddyrumapea.scheduler.presentation

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val QuarterHourAlignedStart = Instant.parse(input = "2026-11-27T10:30:00Z")

internal fun testTasks(count: Int): List<Task> = List(size = count) { i ->
    Task(
        id = "t$i",
        title = "Task $i",
        start = QuarterHourAlignedStart + (i * 30).minutes,
        end = QuarterHourAlignedStart + (i * 30 + 60).minutes,
        hue = TaskHue.entries[i % 5],
    )
}
