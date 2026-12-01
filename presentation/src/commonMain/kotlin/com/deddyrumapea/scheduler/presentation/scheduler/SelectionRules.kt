package com.deddyrumapea.scheduler.presentation.scheduler

import com.deddyrumapea.scheduler.domain.model.TaskHue

internal fun SchedulerUiState.withSelected(id: String?): SchedulerUiState {
    if (!browseControlsEnabled) return this
    return copy(mode = if (id == null) ScreenMode.Idle else ScreenMode.Selected(taskId = id))
}

internal fun SchedulerUiState.withDuplicated(
    id: String,
    duplicateId: String,
    reveal: RevealRequest,
): SchedulerUiState {
    val index = tasks.indexOfFirst { it.id == id }
    if (index < 0) return this
    val duplicate = tasks[index].copy(id = duplicateId)
    return copy(
        tasks = tasks.withInserted(
            index = index + 1,
            task = duplicate,
        ),
        mode = ScreenMode.Selected(taskId = duplicate.id),
        reveal = reveal,
    )
}

internal fun SchedulerUiState.withHueCycled(id: String): SchedulerUiState =
    copy(tasks = tasks.map { if (it.id == id) it.copy(hue = nextHue(hue = it.hue)) else it })

private fun nextHue(hue: TaskHue): TaskHue = TaskHue.entries[(hue.ordinal + 1) % TaskHue.entries.size]
