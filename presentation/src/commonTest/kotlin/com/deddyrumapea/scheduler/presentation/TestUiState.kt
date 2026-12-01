package com.deddyrumapea.scheduler.presentation

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.rules.TimelineRange
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerUiState
import com.deddyrumapea.scheduler.presentation.scheduler.ScreenMode
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

private val FridayMorning = Instant.parse(input = "2026-11-27T10:40:00Z")

internal fun testUiState(
    tasks: List<Task>,
    mode: ScreenMode,
    config: TimelineConfig,
): SchedulerUiState = SchedulerUiState(
    tasks = tasks,
    config = config,
    range = TimelineRange.around(
        now = FridayMorning,
        zone = TimeZone.UTC,
        tasks = tasks,
    ),
    timeZone = TimeZone.UTC,
    now = FridayMorning,
    mode = mode,
    showSettings = false,
    undoableDeletion = null,
    reveal = null,
    hasLoadedSchedule = true,
    runsInMemoryOnly = false,
)
