package com.deddyrumapea.scheduler.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import com.deddyrumapea.scheduler.data.SampleData
import com.deddyrumapea.scheduler.model.Task
import com.deddyrumapea.scheduler.model.TaskHue
import com.deddyrumapea.scheduler.model.TimeRange
import com.deddyrumapea.scheduler.model.TimeScale
import com.deddyrumapea.scheduler.model.TimelineConfig
import com.deddyrumapea.scheduler.timeline.TimeMath
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

data class SchedulerUiState(
    val tasks: List<Task>,
    val config: TimelineConfig,
    val selectedId: String?,
    val range: TimeRange,
    val timeZone: TimeZone,
)

/**
 * Owns the committed data: tasks, configuration and selection.
 *
 * State is held in a Compose snapshot state rather than a StateFlow on purpose. A drop writes the
 * new task here and clears the in-flight drag in the UI within the same frame, so the bar never
 * shows its old position for a frame between the two (which would make the drop spring twitch).
 *
 * The in-flight drag itself never comes here: only the final value is committed.
 */
class SchedulerViewModel(
    clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {

    private val startedAt: Instant = clock.now()

    var uiState by mutableStateOf(
        SchedulerUiState(
            tasks = SampleData.tasks(startedAt, timeZone),
            config = TimelineConfig(),
            selectedId = null,
            range = SampleData.timelineRange(startedAt, timeZone),
            timeZone = timeZone,
        ),
    )
        private set

    private var nextId = 1

    fun select(id: String?) = update { copy(selectedId = id) }

    fun commitTask(task: Task) = update {
        copy(tasks = tasks.map { if (it.id == task.id) task else it }, selectedId = task.id)
    }

    fun setTimeScale(scale: TimeScale) = updateConfig { withTimeScale(scale) }
    fun setUnitWidth(width: Dp) = updateConfig { withUnitWidth(width) }
    fun setSnap(step: Duration?) = updateConfig { withSnap(step) }
    fun cycleSnap() = updateConfig { withSnap(nextSnap()) }
    fun setRowHeight(height: Dp) = updateConfig { withRowHeight(height) }
    fun resetConfig() = updateConfig { TimelineConfig() }

    /** Adds a one hour task (or one snap step if larger) at [around], snapped, in a new last row. */
    fun addTask(around: Instant): Task {
        val state = uiState
        val length = maxOf(1.hours, state.config.snap ?: 1.hours)
        val start = TimeMath.snap(around, state.config.snap ?: TimeMath.FreeStep, state.range.start)
            .coerceIn(state.range.start, state.range.end - length)
        val hues = TaskHue.entries.filter { it != TaskHue.Slate }
        val task = Task(
            id = "new-${nextId++}",
            title = "New task",
            start = start,
            end = start + length,
            hue = hues[(state.tasks.size) % hues.size],
        )
        update { copy(tasks = tasks + task, selectedId = task.id) }
        return task
    }

    private inline fun update(block: SchedulerUiState.() -> SchedulerUiState) {
        uiState = uiState.block()
    }

    private inline fun updateConfig(block: TimelineConfig.() -> TimelineConfig) = update { copy(config = config.block()) }
}
