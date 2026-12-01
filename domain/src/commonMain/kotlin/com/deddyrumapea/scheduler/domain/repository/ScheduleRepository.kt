package com.deddyrumapea.scheduler.domain.repository

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimelineConfig

/** Everything kept between launches: the tasks in row order and the timeline settings. */
data class Schedule(val tasks: List<Task>, val config: TimelineConfig)

/**
 * Where the schedule lives. Declared here in the domain and implemented by the data layer, so
 * the presentation layer depends on this interface and never on storage.
 */
interface ScheduleRepository {
    /** The saved schedule. On the very first launch, the implementation decides what to start with. */
    suspend fun load(): Schedule

    /** Replaces everything saved with [schedule]. */
    suspend fun save(schedule: Schedule)
}
