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

/** The first launch (no settings row yet) gets the sample schedule and saves it straight away. */
class RoomScheduleRepository(
    database: SchedulerDatabase,
    private val clock: Clock,
    private val timeZone: TimeZone,
) : ScheduleRepository {
    private val dao: ScheduleDao = database.scheduleDao()

    override suspend fun load(): Schedule {
        val settings = dao.settings() ?: return firstLaunchSchedule().also { save(schedule = it) }
        return Schedule(
            tasks = dao.tasks().map { it.toTask() },
            config = settings.toConfig(),
        )
    }

    override suspend fun save(schedule: Schedule) {
        dao.replace(
            tasks = schedule.tasks.mapIndexed { position, task -> task.toEntity(position = position) },
            settings = schedule.config.toEntity(),
        )
    }

    private fun firstLaunchSchedule() = Schedule(
        tasks = SampleData.tasks(
            now = clock.now(),
            zone = timeZone,
        ),
        config = TimelineConfig.Default,
    )
}

private fun TaskEntity.toTask() = Task(
    id = id,
    title = title,
    start = Instant.fromEpochMilliseconds(epochMilliseconds = startMillis),
    end = Instant.fromEpochMilliseconds(epochMilliseconds = endMillis),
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
    val storedSnap = snapMinutes?.minutes
    val snap = if (storedSnap in scale.snapOptions) storedSnap else scale.defaultSnap
    return TimelineConfig.defaultFor(scale = scale)
        .withUnitWidth(widthDp = unitWidthDp)
        .withSnap(step = snap)
        .withRowHeight(heightDp = rowHeightDp)
}

private fun TimelineConfig.toEntity() = SettingsEntity(
    id = SettingsEntity.SINGLE_ROW,
    timeScale = timeScale.name,
    unitWidthDp = unitWidthDp,
    snapMinutes = snap?.inWholeMinutes,
    rowHeightDp = rowHeightDp,
)
