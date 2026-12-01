package com.deddyrumapea.scheduler.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deddyrumapea.scheduler.data.SampleData
import com.deddyrumapea.scheduler.data.SchedulerStore
import com.deddyrumapea.scheduler.data.StoredSchedule
import com.deddyrumapea.scheduler.model.Task
import com.deddyrumapea.scheduler.model.TaskHue
import com.deddyrumapea.scheduler.model.TimeRange
import com.deddyrumapea.scheduler.model.TimeScale
import com.deddyrumapea.scheduler.model.TimelineConfig
import com.deddyrumapea.scheduler.timeline.TimeMath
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

data class SchedulerUiState(
    val tasks: List<Task>,
    val config: TimelineConfig,
    val selectedId: String?,
    val range: TimeRange,
    val timeZone: TimeZone,
    val editor: TaskEditor? = null,
    /** False until the saved schedule has been read. The screen shows nothing before that. */
    val loaded: Boolean = true,
) {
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
 * With a [store], the schedule loads from it at start and every committed change to the tasks or
 * the settings is written back. Drafts in the sheet are not saved until Add or Save. The first
 * launch seeds the sample data. Without a store (tests, previews) the sample data loads at once.
 */
class SchedulerViewModel(
    clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
    private val store: SchedulerStore? = null,
) : ViewModel() {

    private val startedAt: Instant = clock.now()

    var uiState by mutableStateOf(
        if (store == null) sampleState()
        else SchedulerUiState(
            tasks = emptyList(),
            config = TimelineConfig(),
            selectedId = null,
            range = SampleData.timelineRange(startedAt, timeZone),
            timeZone = timeZone,
            loaded = false,
        ),
    )
        private set

    /** Conflated: a burst of changes writes once, with the latest state. */
    private val saves = Channel<Unit>(Channel.CONFLATED)

    init {
        if (store != null) {
            viewModelScope.launch {
                val stored = runCatching { store.load() }.getOrNull()
                uiState = if (stored == null) {
                    sampleState().also { saves.trySend(Unit) }
                } else {
                    SchedulerUiState(
                        tasks = stored.tasks,
                        config = stored.config,
                        selectedId = null,
                        range = SampleData.timelineRange(startedAt, timeZone, stored.tasks),
                        timeZone = timeZone,
                    )
                }
                for (ignored in saves) {
                    val state = uiState
                    runCatching { store.save(StoredSchedule(state.tasks, state.config)) }
                }
            }
        }
    }

    private fun sampleState(): SchedulerUiState {
        val tasks = SampleData.tasks(startedAt, timeZone)
        return SchedulerUiState(
            tasks = tasks,
            config = TimelineConfig(),
            selectedId = null,
            range = SampleData.timelineRange(startedAt, timeZone, tasks),
            timeZone = timeZone,
        )
    }

    fun select(id: String?) = update { copy(selectedId = id) }

    fun commitTask(task: Task) = update {
        copy(tasks = tasks.map { if (it.id == task.id) task else it }, selectedId = task.id)
    }

    // Configuration

    fun setTimeScale(scale: TimeScale) = updateConfig { withTimeScale(scale) }
    fun setUnitWidth(width: Dp) = updateConfig { withUnitWidth(width) }
    fun setSnap(step: Duration?) = updateConfig { withSnap(step) }
    fun cycleSnap() = updateConfig { withSnap(nextSnap()) }
    fun setRowHeight(height: Dp) = updateConfig { withRowHeight(height) }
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
        update { copy(editor = TaskEditor(task, task, index), selectedId = id) }
    }

    /** Live edits from the sheet. The timeline shows them immediately. */
    fun updateDraft(transform: Task.() -> Task) {
        val editor = uiState.editor ?: return
        update { copy(editor = editor.copy(draft = editor.draft.transform())) }
    }

    /** Add or Save. Ignored while the title is blank. */
    fun submitEditor(): Boolean {
        val editor = uiState.editor ?: return false
        if (!editor.canSubmit) return false
        val draft = editor.draft.copy(title = editor.draft.title.trim())
        update {
            val list = if (editor.isNew) tasks.toMutableList().apply { add(editor.index.coerceIn(0, size), draft) }
            else tasks.map { if (it.id == draft.id) draft else it }
            copy(tasks = list, editor = null, selectedId = draft.id)
        }
        return true
    }

    /** Cancel or swipe down: a new draft disappears, an edited task returns to how it was. */
    fun cancelEditor() {
        val editor = uiState.editor ?: return
        update { copy(editor = null, selectedId = if (editor.isNew) null else editor.original?.id) }
    }

    // Duplicate, recolor, delete

    fun duplicate(id: String) {
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return
        val copy = uiState.tasks[index].copy(id = newId())
        update { copy(tasks = tasks.toMutableList().apply { add(index + 1, copy) }, selectedId = copy.id) }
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
            copy(
                tasks = tasks.filterNot { it.id == id },
                selectedId = null,
                editor = editor?.takeIf { it.draft.id != id },
            )
        }
        return deleted
    }

    fun restore(deleted: DeletedTask) = update {
        if (tasks.any { it.id == deleted.task.id }) return@update this
        copy(
            tasks = tasks.toMutableList().apply { add(deleted.index.coerceIn(0, size), deleted.task) },
            selectedId = deleted.task.id,
        )
    }

    private fun openDraft(start: Instant, end: Instant, index: Int) {
        val draft = Task(id = newId(), title = "", start = start, end = end, hue = hueFor(uiState.tasks.size))
        update { copy(editor = TaskEditor(draft, original = null, index = index), selectedId = draft.id) }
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
        if (store != null && (after.tasks != before.tasks || after.config != before.config)) saves.trySend(Unit)
    }

    private inline fun updateConfig(block: TimelineConfig.() -> TimelineConfig) = update { copy(config = config.block()) }

    private companion object {
        /** Slate reads as "past", so new tasks rotate through the other hues. */
        val ColorHues = TaskHue.entries.filter { it != TaskHue.Slate }
    }
}
