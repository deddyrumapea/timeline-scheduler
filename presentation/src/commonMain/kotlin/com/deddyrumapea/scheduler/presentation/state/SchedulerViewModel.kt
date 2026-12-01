package com.deddyrumapea.scheduler.presentation.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimeRange
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.repository.Schedule
import com.deddyrumapea.scheduler.domain.repository.ScheduleRepository
import com.deddyrumapea.scheduler.domain.timeline.TimeMath
import com.deddyrumapea.scheduler.domain.timeline.TimelineRange
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * A task being created or edited in the sheet. The [draft] is shown live on the timeline.
 * [original] is null for a new task. [index] is the row the draft occupies.
 */
data class TaskEditor(val draft: Task, val original: Task?, val index: Int) {
    val isNew: Boolean get() = original == null
    val canSubmit: Boolean get() = draft.title.isNotBlank()
}

/** A deleted task and the row it came from, kept so Undo can put it back exactly. */
data class DeletedTask(val task: Task, val index: Int)

/**
 * What the user is doing with tasks, as committed state. One value, so "editing one task while
 * another is selected" can't be written down. A drag in flight is not here: it lives in the UI and
 * is layered on top as `ScreenMode`.
 */
sealed interface TaskMode {
    data object Idle : TaskMode
    data class Selected(val taskId: String) : TaskMode
    data class Editing(val editor: TaskEditor) : TaskMode
}

data class SchedulerUiState(
    val tasks: List<Task>,
    val config: TimelineConfig,
    val range: TimeRange,
    val timeZone: TimeZone,
    val mode: TaskMode = TaskMode.Idle,
    /** False until the saved schedule has been read. The screen shows nothing before that. */
    val loaded: Boolean = true,
    /** The saved schedule couldn't be read, so this session runs in memory and saves nothing. */
    val storageUnavailable: Boolean = false,
) {
    /** The open editor, if the mode is [TaskMode.Editing]. */
    val editor: TaskEditor? get() = (mode as? TaskMode.Editing)?.editor

    /** The highlighted task: the selected one, or the one being edited. */
    val selectedId: String?
        get() = when (mode) {
            TaskMode.Idle -> null
            is TaskMode.Selected -> mode.taskId
            is TaskMode.Editing -> mode.editor.draft.id
        }

    /** What the timeline shows: committed tasks with the editor's draft in its row. */
    val visibleTasks: List<Task>
        get() {
            val e = editor ?: return tasks
            return if (e.isNew) tasks.toMutableList().apply { add(e.index.coerceIn(0, size), e.draft) }
            else tasks.map { if (it.id == e.draft.id) e.draft else it }
        }
}

/**
 * Owns the committed data: tasks, configuration, selection and the open editor.
 *
 * State is held in Compose snapshot state rather than a StateFlow on purpose. A drop writes the
 * new task here and clears the in-flight drag in the UI within the same frame, so the bar never
 * shows its old position for a frame between the two (which would make the drop spring twitch).
 *
 * The in-flight drag itself never comes here: only the final value is committed.
 *
 * The schedule loads from the [repository] at start, and every committed change to the tasks or
 * the settings is written back. Drafts in the sheet are not saved until Add or Save.
 */
class SchedulerViewModel(
    private val repository: ScheduleRepository,
    clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {

    private val startedAt: Instant = clock.now()

    var uiState by mutableStateOf(
        SchedulerUiState(
            tasks = emptyList(),
            config = TimelineConfig(),
            range = TimelineRange.around(startedAt, timeZone),
            timeZone = timeZone,
            loaded = false,
        ),
    )
        private set

    /** Conflated: a burst of changes writes once, with the latest state. */
    private val saves = Channel<Unit>(Channel.CONFLATED)

    init {
        viewModelScope.launch {
            // If reading fails, start empty and never save, so a bad read can't wipe what's stored.
            val loaded = runCatching { repository.load() }.getOrNull()
            val schedule = loaded ?: Schedule(emptyList(), TimelineConfig())
            uiState = SchedulerUiState(
                tasks = schedule.tasks,
                config = schedule.config,
                range = TimelineRange.around(startedAt, timeZone, schedule.tasks),
                timeZone = timeZone,
                storageUnavailable = loaded == null,
            )
            if (loaded == null) return@launch
            for (ignored in saves) {
                val state = uiState
                runCatching { repository.save(Schedule(state.tasks, state.config)) }
            }
        }
    }

    /** Selects a task, or clears the selection with null. Ignored while the sheet is open. */
    fun select(id: String?) = update {
        if (mode is TaskMode.Editing) this else copy(mode = if (id == null) TaskMode.Idle else TaskMode.Selected(id))
    }

    /** A drop or an accessibility action. The task stays selected. */
    fun commitTask(task: Task) = update {
        copy(tasks = tasks.map { if (it.id == task.id) task else it }, mode = if (mode is TaskMode.Editing) mode else TaskMode.Selected(task.id))
    }

    // Configuration

    fun setTimeScale(scale: TimeScale) = updateConfig { withTimeScale(scale) }
    fun setUnitWidth(width: Dp) = updateConfig { withUnitWidth(width.value) }
    fun setSnap(step: Duration?) = updateConfig { withSnap(step) }
    fun cycleSnap() = updateConfig { withSnap(nextSnap()) }
    fun setRowHeight(height: Dp) = updateConfig { withRowHeight(height.value) }
    fun resetConfig() = updateConfig { TimelineConfig() }

    // Create and edit

    /**
     * Opens the sheet with a draft at [around], snapped, one hour (or one snap step if longer).
     * The draft's row goes right below the selected task, or at the end.
     */
    fun startCreate(around: Instant) {
        val state = uiState
        val length = maxOf(1.hours, state.config.snap ?: 1.hours)
        val start = TimeMath.snap(around, state.config.snap ?: TimeMath.FreeStep, state.range.start)
            .coerceIn(state.range.start, state.range.end - length)
        val selectedIndex = state.tasks.indexOfFirst { it.id == state.selectedId }
        val index = if (selectedIndex >= 0) selectedIndex + 1 else state.tasks.size
        openDraft(start, start + length, index)
    }

    /** Opens the sheet for a bar drawn on the grid. Drawing in a row inserts the new row below it. */
    fun startCreateDrawn(start: Instant, end: Instant, row: Int) {
        val index = if (row >= uiState.tasks.size) uiState.tasks.size else row + 1
        openDraft(start, end, index)
    }

    fun startEdit(id: String) {
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return
        val task = uiState.tasks[index]
        update { copy(mode = TaskMode.Editing(TaskEditor(task, task, index))) }
    }

    /** Live edits from the sheet. The timeline shows them immediately. */
    fun updateDraft(transform: Task.() -> Task) {
        val editor = uiState.editor ?: return
        update { copy(mode = TaskMode.Editing(editor.copy(draft = editor.draft.transform()))) }
    }

    /** Add or Save. Ignored while the title is blank. */
    fun submitEditor(): Boolean {
        val editor = uiState.editor ?: return false
        if (!editor.canSubmit) return false
        val draft = editor.draft.copy(title = editor.draft.title.trim())
        update {
            val list = if (editor.isNew) tasks.toMutableList().apply { add(editor.index.coerceIn(0, size), draft) }
            else tasks.map { if (it.id == draft.id) draft else it }
            copy(tasks = list, mode = TaskMode.Selected(draft.id))
        }
        return true
    }

    /** Cancel or swipe down: a new draft disappears, an edited task returns to how it was. */
    fun cancelEditor() {
        val editor = uiState.editor ?: return
        update { copy(mode = editor.original?.let { TaskMode.Selected(it.id) } ?: TaskMode.Idle) }
    }

    // Duplicate, recolor, delete

    fun duplicate(id: String) {
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return
        val copy = uiState.tasks[index].copy(id = newId())
        update { copy(tasks = tasks.toMutableList().apply { add(index + 1, copy) }, mode = TaskMode.Selected(copy.id)) }
    }

    fun cycleHue(id: String) = update {
        copy(tasks = tasks.map { if (it.id == id) it.copy(hue = nextHue(it.hue)) else it })
    }

    /** Removes the task and returns what Undo needs. Closes the editor if it was editing this task. */
    fun delete(id: String): DeletedTask? {
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return null
        val deleted = DeletedTask(uiState.tasks[index], index)
        update {
            val next = when (val m = mode) {
                // Deleting a row above a new draft moves the draft's row up with it.
                is TaskMode.Editing -> if (m.editor.draft.id == id) TaskMode.Idle else TaskMode.Editing(m.editor.shiftedFor(index, -1))
                else -> TaskMode.Idle
            }
            copy(tasks = tasks.filterNot { it.id == id }, mode = next)
        }
        return deleted
    }

    /** Undo. Puts the task back in its row and selects it, unless the sheet is open. */
    fun restore(deleted: DeletedTask) = update {
        if (tasks.any { it.id == deleted.task.id }) return@update this
        val index = deleted.index.coerceIn(0, tasks.size)
        val next = when (val m = mode) {
            // A new draft below the restored row keeps its place relative to the rows around it.
            is TaskMode.Editing -> TaskMode.Editing(m.editor.shiftedFor(index, +1))
            else -> TaskMode.Selected(deleted.task.id)
        }
        copy(tasks = tasks.toMutableList().apply { add(index, deleted.task) }, mode = next)
    }

    /** A new draft's row follows a row inserted or removed at or above it. An edit has no row of its own. */
    private fun TaskEditor.shiftedFor(changedRow: Int, by: Int): TaskEditor =
        if (isNew && changedRow < index + (if (by > 0) 1 else 0)) copy(index = index + by) else this

    private fun openDraft(start: Instant, end: Instant, index: Int) {
        val draft = Task(id = newId(), title = "", start = start, end = end, hue = hueFor(uiState.tasks.size))
        update { copy(mode = TaskMode.Editing(TaskEditor(draft, original = null, index = index))) }
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun newId() = Uuid.random().toString()

    private fun hueFor(n: Int): TaskHue = ColorHues[n % ColorHues.size]

    private fun nextHue(hue: TaskHue): TaskHue = TaskHue.entries[(hue.ordinal + 1) % TaskHue.entries.size]

    private inline fun update(block: SchedulerUiState.() -> SchedulerUiState) {
        val before = uiState
        if (!before.loaded) return
        val after = before.block()
        uiState = after
        if (after.tasks != before.tasks || after.config != before.config) saves.trySend(Unit)
    }

    private inline fun updateConfig(block: TimelineConfig.() -> TimelineConfig) = update { copy(config = config.block()) }

    private companion object {
        /** Slate reads as "past", so new tasks rotate through the other hues. */
        val ColorHues = TaskHue.entries.filter { it != TaskHue.Slate }
    }
}
