package com.deddyrumapea.scheduler.presentation.scheduler

import com.deddyrumapea.scheduler.domain.model.Task

data class DeletedTask(
    val task: Task,
    val index: Int,
)
