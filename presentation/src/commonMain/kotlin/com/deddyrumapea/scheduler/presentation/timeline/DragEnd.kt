package com.deddyrumapea.scheduler.presentation.timeline

import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerUiState

data class DragEnd(
    val state: SchedulerUiState,
    val outcome: DragOutcome,
)
