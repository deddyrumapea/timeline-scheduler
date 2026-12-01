package com.deddyrumapea.scheduler.domain.repository

interface ScheduleRepository {
    suspend fun loadOrSeed(): Schedule

    suspend fun save(schedule: Schedule)
}
