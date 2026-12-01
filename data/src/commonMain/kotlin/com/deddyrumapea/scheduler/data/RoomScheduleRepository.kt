package com.deddyrumapea.scheduler.data

import com.deddyrumapea.scheduler.data.db.ScheduleDao
import com.deddyrumapea.scheduler.data.db.SchedulerDatabase
import com.deddyrumapea.scheduler.data.db.SettingsEntity
import com.deddyrumapea.scheduler.data.db.TaskEntity
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.repository.Schedule
import com.deddyrumapea.scheduler.domain.repository.ScheduleRepository
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class RoomScheduleRepository(
    database: SchedulerDatabase,
    private val clock: Clock,
    private val timeZone: TimeZone,
) : ScheduleRepository {
    private val dao: ScheduleDao = database.scheduleDao()

    override suspend fun loadOrSeed(): Schedule {
        val settings = dao.settingsIfSavedBefore() ?: return seedFirstLaunchSchedule()
        return Schedule(
            tasks = dao.tasksInRowOrder().map { it.toTask() },
            config = settings.toClampedConfig(),
        )
    }

    override suspend fun save(schedule: Schedule) {
        dao.replaceEverything(
            tasks = schedule.tasks.mapIndexed { row, task -> task.toEntity(row = row) },
            settings = schedule.config.toEntity(),
        )
    }

    private suspend fun seedFirstLaunchSchedule(): Schedule {
        val sampleSchedule = Schedule(
            tasks = FirstLaunchSampleData.tasksSurroundingNow(
                now = clock.now(),
                zone = timeZone,
            ),
            config = TimelineConfig.Default,
        )
        save(schedule = sampleSchedule)
        return sampleSchedule
    }
}

private fun TaskEntity.toTask() = Task(
    id = id,
    title = title,
    start = Instant.fromEpochMilliseconds(epochMilliseconds = startMillis),
    end = Instant.fromEpochMilliseconds(epochMilliseconds = endMillis),
    hue = TaskHue.entries.firstOrNull { it.name == hue } ?: TaskHue.Indigo,
)

private fun Task.toEntity(row: Int) = TaskEntity(
    id = id,
    title = title,
    startMillis = start.toEpochMilliseconds(),
    endMillis = end.toEpochMilliseconds(),
    hue = hue.name,
    position = row,
)

private fun SettingsEntity.toClampedConfig(): TimelineConfig {
    val scale = TimeScale.entries.firstOrNull { it.name == timeScale } ?: TimeScale.Hour
    val storedSnap = snapMinutes?.minutes
    val snap = if (storedSnap in scale.snapOptions) storedSnap else scale.defaultSnap
    return TimelineConfig.defaultFor(scale = scale)
        .withUnitWidth(widthDp = unitWidthDp)
        .withSnap(step = snap)
        .withRowHeight(heightDp = rowHeightDp)
}

private fun TimelineConfig.toEntity() = SettingsEntity(
    id = SettingsEntity.SINGLE_ROW_ID,
    timeScale = timeScale.name,
    unitWidthDp = unitWidthDp,
    snapMinutes = snap?.inWholeMinutes,
    rowHeightDp = rowHeightDp,
)
