package com.deddyrumapea.scheduler.presentation.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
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
import com.deddyrumapea.scheduler.domain.timeline.SheetTimes
import com.deddyrumapea.scheduler.domain.timeline.TimeMath
import com.deddyrumapea.scheduler.domain.timeline.TimelineRange
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** How long Undo stays offered after a delete. The undo bar's countdown line runs for the same time. */
const val UndoMillis = 5_000

/** A deleted task and the row it came from, kept so Undo can put it back exactly. */
data class DeletedTask(val task: Task, val index: Int)

/** Asks the screen to scroll a task's row into view. [seq] makes repeat requests distinct. */
data class RevealRequest(val taskId: String, val seq: Long)

/** The accessibility actions on a bar, for people who can't drag. */
enum class Nudge { Earlier, Later, Extend, Shorten }

data class SchedulerUiState(
    val tasks: List<Task>,
    val config: TimelineConfig,
    val range: TimeRange,
    val timeZone: TimeZone,
    val now: Instant,
    val mode: ScreenMode = ScreenMode.Idle,
    val showSettings: Boolean = false,
    /** The last delete, while Undo is still offered. */
    val pendingUndo: DeletedTask? = null,
    val reveal: RevealRequest? = null,
    /** False until the saved schedule has been read. The screen shows nothing before that. */
    val loaded: Boolean = true,
    /** The saved schedule couldn't be read, so this session runs in memory and saves nothing. */
    val storageUnavailable: Boolean = false,
) {
    /** The open editor, if the mode is [ScreenMode.Editing]. */
    val editor: TaskEditor? get() = (mode as? ScreenMode.Editing)?.editor

    /** The drag in flight, if the mode is [ScreenMode.Dragging]. */
    val session: DragSession? get() = (mode as? ScreenMode.Dragging)?.session

    /** The highlighted task: the selected one, the one being dragged, or the one being edited. */
    val selectedId: String?
        get() = when (mode) {
            ScreenMode.Idle -> null
            is ScreenMode.Selected -> mode.taskId
            is ScreenMode.Dragging -> mode.selectedId
            is ScreenMode.Editing -> mode.editor.draft.id
        }

    /** Nothing in flight and no sheet: the toolbar and the floating buttons are live. */
    val browsing: Boolean get() = mode is ScreenMode.Idle || mode is ScreenMode.Selected

    val today: LocalDate get() = now.toLocalDateTime(timeZone).date

    /** What the timeline shows: committed tasks with the editor's draft in its row. */
    val visibleTasks: List<Task>
        get() {
            val e = editor ?: return tasks
            return if (e.isNew) tasks.toMutableList().apply { add(e.index.coerceIn(0, size), e.draft) }
            else tasks.map { if (it.id == e.draft.id) e.draft else it }
        }

    /** Whether the sheet's pickers offer a time wheel. On a day or week grid the date is enough. */
    val timePickable: Boolean get() = SheetTimes.hasTimeWheel(config.snap)

    /** The open Starts or Ends picker, ready to draw. */
    val picker: PickerUi? get() = editor?.pickerUi(config, range, timeZone)
}

/**
 * Owns all of the screen's state: the schedule, what the user is doing ([ScreenMode], including a
 * drag in flight and the task sheet's pickers), the settings sheet, undo and the clock. Composables
 * render [uiState] and call back here; they keep only frame-level UI state such as animations,
 * scroll positions and focus.
 *
 * State is held in Compose snapshot state rather than a StateFlow on purpose. A drop commits the
 * task and ends the drag in one write, so the bar never shows its old position for a frame.
 *
 * The schedule loads from the [repository] at start, and every committed change to the tasks or
 * the settings is written back. Drafts and drags are not saved until they are committed.
 */
class SchedulerViewModel(
    private val repository: ScheduleRepository,
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {

    private val startedAt: Instant = clock.now()

    var uiState by mutableStateOf(
        SchedulerUiState(
            tasks = emptyList(),
            config = TimelineConfig(),
            range = TimelineRange.around(startedAt, timeZone),
            timeZone = timeZone,
            now = startedAt,
            loaded = false,
        ),
    )
        private set

    /** Conflated: a burst of changes writes once, with the latest state. */
    private val saves = Channel<Unit>(Channel.CONFLATED)
    private var undoTimer: Job? = null
    private var revealSeq = 0L

    init {
        viewModelScope.launch {
            // If reading fails, start empty and never save, so a bad read can't wipe what's stored.
            val loaded = runCatching { repository.load() }.getOrNull()
            val schedule = loaded ?: Schedule(emptyList(), TimelineConfig())
            uiState = uiState.copy(
                tasks = schedule.tasks,
                config = schedule.config,
                range = TimelineRange.around(startedAt, timeZone, schedule.tasks),
                loaded = true,
                storageUnavailable = loaded == null,
            )
            if (loaded == null) return@launch
            for (ignored in saves) {
                val state = uiState
                runCatching { repository.save(Schedule(state.tasks, state.config)) }
            }
        }
        // The clock ticks on each minute boundary, so the now line and past states stay current.
        viewModelScope.launch {
            while (true) {
                val current = clock.now()
                uiState = uiState.copy(now = current)
                delay(60_000 - current.toEpochMilliseconds() % 60_000)
            }
        }
    }

    // Selection

    /** Selects a task, or clears the selection with null. Only while browsing. */
    fun select(id: String?) = update {
        if (!browsing) this else copy(mode = if (id == null) ScreenMode.Idle else ScreenMode.Selected(id))
    }

    /** System back and the app bar's Cancel: drop a drag, cancel the sheet, or clear the selection. */
    fun stepBack() {
        when (uiState.mode) {
            is ScreenMode.Dragging -> cancelDrag()
            is ScreenMode.Editing -> cancelEditor()
            is ScreenMode.Selected -> select(null)
            ScreenMode.Idle -> Unit
        }
    }

    // Dragging

    /** A long press on a bar or a grip. The bar becomes selected. Ignored unless browsing. */
    fun startDrag(mode: DragMode, task: Task, downViewportX: Float) = update {
        if (!browsing) this
        else copy(mode = ScreenMode.Dragging(DragSession(mode, task, downViewportX), selectedId = task.id))
    }

    /** A long press on empty grid in [row] at [at]: starts drawing a one-step task there. */
    fun startDraw(at: Instant, row: Int, downViewportX: Float) = update {
        if (!browsing) return@update this
        val step = config.snap ?: TimeMath.FreeStep
        val anchor = TimeMath.snap(at, config.snap, range.start).coerceIn(range.start, range.end - step)
        val seed = Task("drawing", "", anchor, anchor + step, TaskHue.Indigo)
        copy(mode = ScreenMode.Dragging(DragSession(DragMode.Draw, seed, downViewportX, row), selectedId = selectedId))
    }

    /** The finger moved [dxPx]. [pxPerMs] is the current zoom. */
    fun dragBy(dxPx: Float, pxPerMs: Double) = updateDrag { s ->
        s.movedTo(s.fingerDx + dxPx, s.autoScrollDx, pxPerMs, config.snap, range)
    }

    /** The edge auto-scroller moved the content [dxPx] under a still finger. */
    fun autoScrolled(dxPx: Float, pxPerMs: Double) = updateDrag { s ->
        s.movedTo(s.fingerDx, s.autoScrollDx + dxPx, pxPerMs, config.snap, range)
    }

    /**
     * The finger lifted. A move or resize commits if it changed anything; a draw opens the sheet
     * for the drawn task. Commit and end happen in one write.
     */
    fun endDrag(): DragOutcome {
        val dragging = uiState.mode as? ScreenMode.Dragging ?: return DragOutcome.None
        val s = dragging.session
        if (s.mode == DragMode.Draw) {
            val index = if (s.row >= uiState.tasks.size) uiState.tasks.size else s.row + 1
            openDraft(s.preview.start, s.preview.end, index)
            return DragOutcome.Drawn
        }
        val changed = s.preview != s.original
        update {
            copy(
                tasks = if (changed) tasks.map { if (it.id == s.preview.id) s.preview else it } else tasks,
                mode = ScreenMode.Selected(s.original.id),
            )
        }
        return if (changed) DragOutcome.Committed else DragOutcome.Unchanged
    }

    /** Back, Cancel or a lost gesture: the bar springs back, the selection is what it was. */
    fun cancelDrag() = update {
        val dragging = mode as? ScreenMode.Dragging ?: return@update this
        copy(mode = dragging.selectedId?.let { ScreenMode.Selected(it) } ?: ScreenMode.Idle)
    }

    /** One snap step (or 15 minutes with snap off) at a time, for accessibility actions. */
    fun nudge(id: String, nudge: Nudge) = update {
        val task = tasks.firstOrNull { it.id == id } ?: return@update this
        val step = config.snap ?: 15.minutes
        val moved = when (nudge) {
            Nudge.Earlier -> TimeMath.move(task, -step, config.snap, range)
            Nudge.Later -> TimeMath.move(task, step, config.snap, range)
            Nudge.Extend -> TimeMath.resizeEnd(task, step, config.snap, range).task
            Nudge.Shorten -> TimeMath.resizeEnd(task, -step, config.snap, range).task
        }
        copy(tasks = tasks.map { if (it.id == id) moved else it }, mode = if (browsing) ScreenMode.Selected(id) else mode)
    }

    // Configuration

    fun openSettings() = set { copy(showSettings = true) }
    fun closeSettings() = set { copy(showSettings = false) }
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
        if (!state.browsing) return
        val length = maxOf(1.hours, state.config.snap ?: 1.hours)
        val start = TimeMath.snap(around, state.config.snap ?: TimeMath.FreeStep, state.range.start)
            .coerceIn(state.range.start, state.range.end - length)
        val selectedIndex = state.tasks.indexOfFirst { it.id == state.selectedId }
        val index = if (selectedIndex >= 0) selectedIndex + 1 else state.tasks.size
        openDraft(start, start + length, index)
    }

    fun startEdit(id: String) {
        if (!uiState.browsing) return
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return
        val task = uiState.tasks[index]
        update { copy(mode = ScreenMode.Editing(TaskEditor(task, task, index))) }
    }

    fun setTitle(title: String) = updateEditor { copy(draft = draft.copy(title = title)) }
    fun setHue(hue: TaskHue) = updateEditor { copy(draft = draft.copy(hue = hue)) }

    /** Focusing the title closes any open picker. */
    fun onTitleFocusChanged(focused: Boolean) = updateEditor {
        copy(title = title.focusChanged(focused), picker = if (focused) null else picker)
    }

    fun onKeyboardChanged(up: Boolean) = updateEditor { copy(title = title.keyboardChanged(up)) }

    /** Opens the Starts or Ends picker, or closes it if it is the one already open. */
    fun togglePicker(target: PickerTarget) = updateEditor {
        if (picker?.target == target) copy(picker = null)
        else {
            val value = if (target == PickerTarget.End) draft.end else draft.start
            copy(picker = PickerState(target, calendarOpen = false, month = firstOfMonth(value.toLocalDateTime(timeZone).date)))
        }
    }

    /** Flips between the time wheel and the calendar. The calendar opens on the picked day's month. */
    fun toggleCalendar() = updateEditor {
        val p = picker ?: return@updateEditor this
        val value = if (p.target == PickerTarget.End) draft.end else draft.start
        copy(picker = p.copy(calendarOpen = !p.calendarOpen, month = firstOfMonth(value.toLocalDateTime(timeZone).date)))
    }

    /** Pages the calendar by [by] months, within the range. */
    fun showMonth(by: Int) {
        val ui = uiState.picker ?: return
        if ((by < 0 && !ui.canShowPreviousMonth) || (by > 0 && !ui.canShowNextMonth)) return
        updateEditor { copy(picker = picker?.shiftedMonth(by)) }
    }

    /** A day from the calendar. Keeps the time of day; with a wheel, goes back to the wheel. */
    fun pickDate(date: LocalDate) {
        val ui = uiState.picker ?: return
        if (date !in ui.allowed) return
        val state = uiState
        updateEditor {
            withPicked(SheetTimes.onDate(ui.value, date, timeZone), ui.target, state.config, state.range)
                .copy(picker = picker?.copy(calendarOpen = !ui.withWheel))
        }
    }

    /** A time from the wheel. */
    fun pickTime(time: Instant) {
        val ui = uiState.picker ?: return
        val state = uiState
        updateEditor { withPicked(time, ui.target, state.config, state.range) }
    }

    /** Add or Save. Ignored while the title is blank. */
    fun submitEditor(): Boolean {
        val editor = uiState.editor ?: return false
        if (!editor.canSubmit) return false
        val draft = editor.draft.copy(title = editor.draft.title.trim())
        update {
            val list = if (editor.isNew) tasks.toMutableList().apply { add(editor.index.coerceIn(0, size), draft) }
            else tasks.map { if (it.id == draft.id) draft else it }
            copy(tasks = list, mode = ScreenMode.Selected(draft.id), reveal = revealOf(draft.id))
        }
        return true
    }

    /** Cancel or swipe down: a new draft disappears, an edited task returns to how it was. */
    fun cancelEditor() {
        val editor = uiState.editor ?: return
        update { copy(mode = editor.original?.let { ScreenMode.Selected(it.id) } ?: ScreenMode.Idle) }
    }

    /** The screen scrolled to the requested row. */
    fun onRevealHandled(request: RevealRequest) = set { if (reveal == request) copy(reveal = null) else this }

    // Duplicate, recolor, delete

    fun duplicate(id: String) {
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return
        val copy = uiState.tasks[index].copy(id = newId())
        update {
            copy(tasks = tasks.toMutableList().apply { add(index + 1, copy) }, mode = ScreenMode.Selected(copy.id), reveal = revealOf(copy.id))
        }
    }

    fun cycleHue(id: String) = update {
        copy(tasks = tasks.map { if (it.id == id) it.copy(hue = nextHue(it.hue)) else it })
    }

    /**
     * Removes the task and offers Undo for [UndoMillis]. A newer delete replaces the offer.
     * Deleting the task in the sheet closes the sheet.
     */
    fun delete(id: String): Boolean {
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return false
        val deleted = DeletedTask(uiState.tasks[index], index)
        update {
            val next = when (val m = mode) {
                // Deleting a row above a new draft moves the draft's row up with it.
                is ScreenMode.Editing -> if (m.editor.draft.id == id) ScreenMode.Idle else ScreenMode.Editing(m.editor.shiftedFor(index, -1))
                else -> ScreenMode.Idle
            }
            copy(tasks = tasks.filterNot { it.id == id }, mode = next, pendingUndo = deleted)
        }
        undoTimer?.cancel()
        undoTimer = viewModelScope.launch {
            delay(UndoMillis.toLong())
            set { if (pendingUndo == deleted) copy(pendingUndo = null) else this }
        }
        return true
    }

    /** Puts the last deleted task back in its row and selects it, unless the sheet is open. */
    fun undoDelete() {
        val deleted = uiState.pendingUndo ?: return
        undoTimer?.cancel()
        update {
            if (tasks.any { it.id == deleted.task.id }) return@update copy(pendingUndo = null)
            val index = deleted.index.coerceIn(0, tasks.size)
            val next = when (val m = mode) {
                // A new draft below the restored row keeps its place relative to the rows around it.
                is ScreenMode.Editing -> ScreenMode.Editing(m.editor.shiftedFor(index, +1))
                is ScreenMode.Dragging -> m
                else -> ScreenMode.Selected(deleted.task.id)
            }
            copy(tasks = tasks.toMutableList().apply { add(index, deleted.task) }, mode = next, pendingUndo = null)
        }
    }

    /** A new draft's row follows a row inserted or removed at or above it. An edit has no row of its own. */
    private fun TaskEditor.shiftedFor(changedRow: Int, by: Int): TaskEditor =
        if (isNew && changedRow < index + (if (by > 0) 1 else 0)) copy(index = index + by) else this

    private fun openDraft(start: Instant, end: Instant, index: Int) {
        val draft = Task(id = newId(), title = "", start = start, end = end, hue = hueFor(uiState.tasks.size))
        update { copy(mode = ScreenMode.Editing(TaskEditor(draft, original = null, index = index))) }
    }

    private fun revealOf(id: String) = RevealRequest(id, ++revealSeq)

    @OptIn(ExperimentalUuidApi::class)
    private fun newId() = Uuid.random().toString()

    private fun hueFor(n: Int): TaskHue = ColorHues[n % ColorHues.size]

    private fun nextHue(hue: TaskHue): TaskHue = TaskHue.entries[(hue.ordinal + 1) % TaskHue.entries.size]

    /** Changes to the schedule or what the user is doing. Saves when tasks or settings changed. */
    private inline fun update(block: SchedulerUiState.() -> SchedulerUiState) {
        val before = uiState
        if (!before.loaded) return
        val after = before.block()
        uiState = after
        if (after.tasks != before.tasks || after.config != before.config) saves.trySend(Unit)
    }

    /** Changes that are never saved, such as the settings sheet being open. */
    private inline fun set(block: SchedulerUiState.() -> SchedulerUiState) {
        uiState = uiState.block()
    }

    private inline fun updateConfig(block: TimelineConfig.() -> TimelineConfig) = update { copy(config = config.block()) }

    private inline fun updateEditor(crossinline block: TaskEditor.() -> TaskEditor) = update {
        val m = mode as? ScreenMode.Editing ?: return@update this
        copy(mode = ScreenMode.Editing(m.editor.block()))
    }

    private inline fun updateDrag(crossinline block: SchedulerUiState.(DragSession) -> DragSession) = update {
        val m = mode as? ScreenMode.Dragging ?: return@update this
        copy(mode = m.copy(session = block(m.session)))
    }

    private companion object {
        /** Slate reads as "past", so new tasks rotate through the other hues. */
        val ColorHues = TaskHue.entries.filter { it != TaskHue.Slate }
    }
}
