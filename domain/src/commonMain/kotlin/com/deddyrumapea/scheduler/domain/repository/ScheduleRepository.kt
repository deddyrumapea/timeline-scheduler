package com.deddyrumapea.scheduler.domain.repository

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimelineConfig

data class Schedule(
    val tasks: List<Task>,
    val config: TimelineConfig,
)

interface ScheduleRepository {
    suspend fun loadOrSeed(): Schedule

    suspend fun save(schedule: Schedule)
}
