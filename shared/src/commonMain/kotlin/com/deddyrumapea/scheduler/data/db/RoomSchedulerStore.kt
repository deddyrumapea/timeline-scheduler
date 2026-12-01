package com.deddyrumapea.scheduler.data.db

import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.data.SchedulerStore
import com.deddyrumapea.scheduler.data.StoredSchedule
import com.deddyrumapea.scheduler.model.Task
import com.deddyrumapea.scheduler.model.TaskHue
import com.deddyrumapea.scheduler.model.TimeScale
import com.deddyrumapea.scheduler.model.TimelineConfig
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class RoomSchedulerStore(database: SchedulerDatabase) : SchedulerStore {
    private val dao = database.scheduleDao()

    override suspend fun load(): StoredSchedule? {
        val settings = dao.settings() ?: return null
        return StoredSchedule(dao.tasks().map { it.toTask() }, settings.toConfig())
    }

    override suspend fun save(schedule: StoredSchedule) {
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
        .withUnitWidth(unitWidthDp.dp)
        .withSnap(if (snap in scale.snapOptions) snap else scale.defaultSnap)
        .withRowHeight(rowHeightDp.dp)
}

private fun TimelineConfig.toEntity() = SettingsEntity(
    timeScale = timeScale.name,
    unitWidthDp = unitWidth.value,
    snapMinutes = snap?.inWholeMinutes,
    rowHeightDp = rowHeight.value,
)
