package com.deddyrumapea.scheduler.presentation.uitest

import com.deddyrumapea.scheduler.domain.repository.Schedule
import com.deddyrumapea.scheduler.domain.repository.ScheduleRepository

class InMemoryScheduleRepository(initial: Schedule) : ScheduleRepository {
    var stored: Schedule = initial
        private set

    override suspend fun loadOrSeed(): Schedule = stored

    override suspend fun save(schedule: Schedule) {
        stored = schedule
    }
}
