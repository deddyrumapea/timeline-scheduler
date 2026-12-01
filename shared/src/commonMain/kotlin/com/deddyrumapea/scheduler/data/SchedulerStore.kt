package com.deddyrumapea.scheduler.data

import com.deddyrumapea.scheduler.model.Task
import com.deddyrumapea.scheduler.model.TimelineConfig

/** What the app keeps between launches: the tasks in row order and the timeline settings. */
data class StoredSchedule(val tasks: List<Task>, val config: TimelineConfig)

/** Persistence seen from the view model. The Room implementation is [RoomSchedulerStore]. */
interface SchedulerStore {
    /** The saved schedule, or null on the very first launch (nothing has ever been saved). */
    suspend fun load(): StoredSchedule?

    /** Replaces everything saved with [schedule]. */
    suspend fun save(schedule: StoredSchedule)
}
