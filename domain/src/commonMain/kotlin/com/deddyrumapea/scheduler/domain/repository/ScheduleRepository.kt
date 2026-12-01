package com.deddyrumapea.scheduler.domain.repository

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimelineConfig

/** Everything kept between launches. Tasks are in row order. */
data class Schedule(
    val tasks: List<Task>,
    val config: TimelineConfig,
)

/**
 * Declared in the domain and implemented by the data layer, so the presentation layer depends on
 * this interface and never on storage.
 */
interface ScheduleRepository {
    /** On the very first launch, the implementation decides what to start with. */
    suspend fun load(): Schedule

    /** Replaces everything saved. */
    suspend fun save(schedule: Schedule)
}
