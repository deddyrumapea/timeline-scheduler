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
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * [ScheduleRepository] backed by Room. The first launch (no settings row yet) gets the sample
 * schedule, anchored around the current time, and saves it straight away.
 */
class RoomScheduleRepository(
    database: SchedulerDatabase,
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ScheduleRepository {
    private val dao: ScheduleDao = database.scheduleDao()

    override suspend fun load(): Schedule {
        val settings = dao.settings()
            ?: return Schedule(SampleData.tasks(clock.now(), timeZone), TimelineConfig()).also { save(it) }
        return Schedule(dao.tasks().map { it.toTask() }, settings.toConfig())
    }

    override suspend fun save(schedule: Schedule) {
        dao.replace(schedule.tasks.mapIndexed { i, task -> task.toEntity(i) }, schedule.config.toEntity())
    }
}

private fun TaskEntity.toTask() = Task(
    id = id,
    title = title,
    start = Instant.fromEpochMilliseconds(startMillis),
    end = Instant.fromEpochMilliseconds(endMillis),
    hue = TaskHue.entries.firstOrNull { it.name == hue } ?: TaskHue.Indigo,
)

private fun Task.toEntity(position: Int) = TaskEntity(
    id = id,
    title = title,
    startMillis = start.toEpochMilliseconds(),
    endMillis = end.toEpochMilliseconds(),
    hue = hue.name,
    position = position,
)

/** Goes through the config's own setters, so a stored value from an older build is clamped. */
private fun SettingsEntity.toConfig(): TimelineConfig {
    val scale = TimeScale.entries.firstOrNull { it.name == timeScale } ?: TimeScale.Hour
    val snap = snapMinutes?.minutes
    return TimelineConfig(timeScale = scale)
        .withUnitWidth(unitWidthDp)
        .withSnap(if (snap in scale.snapOptions) snap else scale.defaultSnap)
        .withRowHeight(rowHeightDp)
}

private fun TimelineConfig.toEntity() = SettingsEntity(
    timeScale = timeScale.name,
    unitWidthDp = unitWidthDp,
    snapMinutes = snap?.inWholeMinutes,
    rowHeightDp = rowHeightDp,
)
