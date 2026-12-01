package com.deddyrumapea.scheduler.presentation.undo

import com.deddyrumapea.scheduler.domain.model.Task

data class DeletedTask(
    val task: Task,
    val index: Int,
)
