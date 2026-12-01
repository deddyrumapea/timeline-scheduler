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

data class DeletedTask(
    val task: Task,
    val index: Int,
)

/** Asks the screen to scroll a task's row into view. [seq] makes repeat requests distinct. */
data class RevealRequest(
    val taskId: String,
    val seq: Long,
)

/** The accessibility actions on a bar, for people who can't drag. */
enum class Nudge { Earlier, Later, Extend, Shorten }

data class SchedulerUiState(
    val tasks: List<Task>,
    val config: TimelineConfig,
    val range: TimeRange,
    val timeZone: TimeZone,
    val now: Instant,
    val mode: ScreenMode,
    val showSettings: Boolean,
    /** The last delete, while Undo is still offered. */
    val pendingUndo: DeletedTask?,
    val reveal: RevealRequest?,
    /** False until the saved schedule has been read. The screen shows nothing before that. */
    val loaded: Boolean,
    /** The saved schedule couldn't be read, so this session runs in memory and saves nothing. */
    val storageUnavailable: Boolean,
) {
    val editor: TaskEditor? get() = (mode as? ScreenMode.Editing)?.editor

    val session: DragSession? get() = (mode as? ScreenMode.Dragging)?.session

    val selectedId: String?
        get() = when (mode) {
            ScreenMode.Idle -> null
            is ScreenMode.Selected -> mode.taskId
            is ScreenMode.Dragging -> mode.selectedId
            is ScreenMode.Editing -> mode.editor.draft.id
        }

    /** Nothing in flight and no sheet: the toolbar and the floating buttons are live. */
    val browsing: Boolean get() = mode is ScreenMode.Idle || mode is ScreenMode.Selected

    val today: LocalDate get() = now.toLocalDateTime(timeZone = timeZone).date

    /** Committed tasks with the editor's draft in its row. */
    val visibleTasks: List<Task>
        get() {
            val editor = editor ?: return tasks
            return if (editor.isNew) {
                tasks.withInserted(
                    index = editor.index,
                    task = editor.draft,
                )
            } else {
                tasks.replacing(task = editor.draft)
            }
        }

    /** On a day or week grid the date is enough, so the sheet's pickers offer no time wheel. */
    val timePickable: Boolean get() = SheetTimes.hasTimeWheel(step = config.snap)

    val picker: PickerUi?
        get() = editor?.pickerUi(
            config = config,
            range = range,
            zone = timeZone,
        )
}

/** Clamps [index] to the list's bounds. */
private fun List<Task>.withInserted(
    index: Int,
    task: Task,
): List<Task> = toMutableList().apply {
    add(
        index.coerceIn(
            0,
            size,
        ),
        task,
    )
}

private fun List<Task>.replacing(task: Task): List<Task> = map { if (it.id == task.id) task else it }

/**
 * Owns all of the screen's state. Composables render [uiState] and call back here; they keep only
 * frame-level UI state such as animations, scroll positions and focus.
 *
 * State is held in Compose snapshot state rather than a StateFlow on purpose. A drop commits the
 * task and ends the drag in one write, so the bar never shows its old position for a frame.
 *
 * Every committed change to the tasks or the settings is written back to the [repository].
 * Drafts and drags are not saved until they are committed.
 */
class SchedulerViewModel(
    private val repository: ScheduleRepository,
    private val clock: Clock,
    private val timeZone: TimeZone,
) : ViewModel() {

    private val startedAt: Instant = clock.now()

    var uiState by mutableStateOf(
        value = SchedulerUiState(
            tasks = emptyList(),
            config = TimelineConfig.Default,
            range = TimelineRange.around(
                now = startedAt,
                zone = timeZone,
                tasks = emptyList(),
            ),
            timeZone = timeZone,
            now = startedAt,
            mode = ScreenMode.Idle,
            showSettings = false,
            pendingUndo = null,
            reveal = null,
            loaded = false,
            storageUnavailable = false,
        ),
    )
        private set

    /** Conflated: a burst of changes writes once, with the latest state. */
    private val saveRequests = Channel<Unit>(capacity = Channel.CONFLATED)
    private var undoTimer: Job? = null
    private var revealSeq = 0L

    init {
        viewModelScope.launch {
            // If reading fails, start empty and never save, so a bad read can't wipe what's stored.
            val loaded = runCatching { repository.load() }.getOrNull()
            val schedule = loaded ?: Schedule(
                tasks = emptyList(),
                config = TimelineConfig.Default,
            )
            uiState = uiState.copy(
                tasks = schedule.tasks,
                config = schedule.config,
                range = TimelineRange.around(
                    now = startedAt,
                    zone = timeZone,
                    tasks = schedule.tasks,
                ),
                loaded = true,
                storageUnavailable = loaded == null,
            )
            if (loaded == null) return@launch
            for (ignored in saveRequests) {
                val state = uiState
                runCatching {
                    repository.save(
                        schedule = Schedule(
                            tasks = state.tasks,
                            config = state.config,
                        ),
                    )
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                val current = clock.now()
                uiState = uiState.copy(now = current)
                delay(timeMillis = millisUntilNextMinute(current = current))
            }
        }
    }

    /** Selects a task, or clears the selection with null. */
    fun select(id: String?) = update {
        if (!browsing) {
            this
        } else {
            copy(mode = if (id == null) ScreenMode.Idle else ScreenMode.Selected(taskId = id))
        }
    }

    /** System back and the app bar's Cancel. */
    fun stepBack() {
        when (uiState.mode) {
            is ScreenMode.Dragging -> cancelDrag()
            is ScreenMode.Editing -> cancelEditor()
            is ScreenMode.Selected -> select(id = null)
            ScreenMode.Idle -> Unit
        }
    }

    fun startDrag(
        mode: DragMode,
        task: Task,
        downViewportX: Float,
    ) = update {
        if (!browsing) {
            this
        } else {
            copy(
                mode = ScreenMode.Dragging(
                    session = newDragSession(
                        mode = mode,
                        task = task,
                        downViewportX = downViewportX,
                        row = NoRow,
                    ),
                    selectedId = task.id,
                ),
            )
        }
    }

    /** Starts drawing a one-step task at [at] in [row]. */
    fun startDraw(
        at: Instant,
        row: Int,
        downViewportX: Float,
    ) = update {
        if (!browsing) return@update this
        val step = config.snap ?: TimeMath.FreeStep
        val anchor = TimeMath.snap(
            time = at,
            step = config.snap,
            origin = range.start,
        ).coerceIn(
            range.start,
            range.end - step,
        )
        val seed = Task(
            id = DrawingTaskId,
            title = "",
            start = anchor,
            end = anchor + step,
            hue = TaskHue.Indigo,
        )
        copy(
            mode = ScreenMode.Dragging(
                session = newDragSession(
                    mode = DragMode.Draw,
                    task = seed,
                    downViewportX = downViewportX,
                    row = row,
                ),
                selectedId = selectedId,
            ),
        )
    }

    /** The finger moved [dxPx]. [pxPerMs] is the current zoom. */
    fun dragBy(
        dxPx: Float,
        pxPerMs: Double,
    ) = updateDrag { session ->
        session.movedTo(
            fingerDx = session.fingerDx + dxPx,
            autoScrollDx = session.autoScrollDx,
            pxPerMs = pxPerMs,
            step = config.snap,
            range = range,
        )
    }

    /** The edge auto-scroller moved the content [dxPx] under a still finger. */
    fun autoScrolled(
        dxPx: Float,
        pxPerMs: Double,
    ) = updateDrag { session ->
        session.movedTo(
            fingerDx = session.fingerDx,
            autoScrollDx = session.autoScrollDx + dxPx,
            pxPerMs = pxPerMs,
            step = config.snap,
            range = range,
        )
    }

    /** A draw opens the sheet for the drawn task. A move or resize commits and ends in one write. */
    fun endDrag(): DragOutcome {
        val dragging = uiState.mode as? ScreenMode.Dragging ?: return DragOutcome.None
        val session = dragging.session
        if (session.mode == DragMode.Draw) {
            val rowBelow = if (session.row >= uiState.tasks.size) uiState.tasks.size else session.row + 1
            openDraft(
                start = session.preview.start,
                end = session.preview.end,
                index = rowBelow,
            )
            return DragOutcome.Drawn
        }
        val changed = session.preview != session.original
        update {
            copy(
                tasks = if (changed) tasks.replacing(task = session.preview) else tasks,
                mode = ScreenMode.Selected(taskId = session.original.id),
            )
        }
        return if (changed) DragOutcome.Committed else DragOutcome.Unchanged
    }

    fun cancelDrag() = update {
        val dragging = mode as? ScreenMode.Dragging ?: return@update this
        copy(mode = dragging.selectedId?.let { ScreenMode.Selected(taskId = it) } ?: ScreenMode.Idle)
    }

    fun nudge(
        id: String,
        nudge: Nudge,
    ) = update {
        val task = tasks.firstOrNull { it.id == id } ?: return@update this
        val step = config.snap ?: NudgeStepWithoutSnap
        val moved = when (nudge) {
            Nudge.Earlier -> TimeMath.move(
                task = task,
                delta = -step,
                step = config.snap,
                range = range,
            )
            Nudge.Later -> TimeMath.move(
                task = task,
                delta = step,
                step = config.snap,
                range = range,
            )
            Nudge.Extend -> TimeMath.resizeEnd(
                task = task,
                delta = step,
                step = config.snap,
                range = range,
            ).task
            Nudge.Shorten -> TimeMath.resizeEnd(
                task = task,
                delta = -step,
                step = config.snap,
                range = range,
            ).task
        }
        copy(
            tasks = tasks.replacing(task = moved),
            mode = if (browsing) ScreenMode.Selected(taskId = id) else mode,
        )
    }

    fun openSettings() = set { copy(showSettings = true) }
    fun closeSettings() = set { copy(showSettings = false) }
    fun setTimeScale(scale: TimeScale) = updateConfig { withTimeScale(scale = scale) }
    fun setUnitWidth(width: Dp) = updateConfig { withUnitWidth(widthDp = width.value) }
    fun setSnap(step: Duration?) = updateConfig { withSnap(step = step) }
    fun cycleSnap() = updateConfig { withSnap(step = nextSnap()) }
    fun setRowHeight(height: Dp) = updateConfig { withRowHeight(heightDp = height.value) }
    fun resetConfig() = updateConfig { TimelineConfig.Default }

    /** Opens the sheet with a snapped draft at [around], right below the selected task or at the end. */
    fun startCreate(around: Instant) {
        val state = uiState
        if (!state.browsing) return
        val length = maxOf(
            DefaultDraftLength,
            state.config.snap ?: DefaultDraftLength,
        )
        val start = TimeMath.snap(
            time = around,
            step = state.config.snap ?: TimeMath.FreeStep,
            origin = state.range.start,
        ).coerceIn(
            state.range.start,
            state.range.end - length,
        )
        val selectedIndex = state.tasks.indexOfFirst { it.id == state.selectedId }
        val index = if (selectedIndex >= 0) selectedIndex + 1 else state.tasks.size
        openDraft(
            start = start,
            end = start + length,
            index = index,
        )
    }

    fun startEdit(id: String) {
        if (!uiState.browsing) return
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return
        val task = uiState.tasks[index]
        update {
            copy(
                mode = ScreenMode.Editing(
                    editor = newEditor(
                        draft = task,
                        original = task,
                        index = index,
                    ),
                ),
            )
        }
    }

    fun setTitle(title: String) = updateEditor { copy(draft = draft.copy(title = title)) }
    fun setHue(hue: TaskHue) = updateEditor { copy(draft = draft.copy(hue = hue)) }

    /** Focusing the title closes any open picker. */
    fun onTitleFocusChanged(focused: Boolean) = updateEditor {
        copy(
            title = title.focusChanged(now = focused),
            picker = if (focused) null else picker,
        )
    }

    fun onKeyboardChanged(up: Boolean) = updateEditor { copy(title = title.keyboardChanged(up = up)) }

    /** Opens the Starts or Ends picker, or closes it if it is the one already open. */
    fun togglePicker(target: PickerTarget) = updateEditor {
        if (picker?.target == target) {
            copy(picker = null)
        } else {
            copy(
                picker = PickerState(
                    target = target,
                    calendarOpen = false,
                    month = monthOf(time = timeAt(target = target)),
                ),
            )
        }
    }

    fun toggleCalendar() = updateEditor {
        val openPicker = picker ?: return@updateEditor this
        copy(
            picker = openPicker.copy(
                calendarOpen = !openPicker.calendarOpen,
                month = monthOf(time = timeAt(target = openPicker.target)),
            ),
        )
    }

    /** Pages the calendar by [by] months, within the range. */
    fun showMonth(by: Int) {
        val ui = uiState.picker ?: return
        if ((by < 0 && !ui.canShowPreviousMonth) || (by > 0 && !ui.canShowNextMonth)) return
        updateEditor { copy(picker = picker?.shiftedMonth(by = by)) }
    }

    /** Keeps the time of day. */
    fun pickDate(date: LocalDate) {
        val ui = uiState.picker ?: return
        if (date !in ui.allowed) return
        val state = uiState
        updateEditor {
            withPicked(
                time = SheetTimes.onDate(
                    time = ui.value,
                    date = date,
                    zone = timeZone,
                ),
                target = ui.target,
                config = state.config,
                range = state.range,
            ).copy(picker = picker?.copy(calendarOpen = !ui.withWheel))
        }
    }

    fun pickTime(time: Instant) {
        val ui = uiState.picker ?: return
        val state = uiState
        updateEditor {
            withPicked(
                time = time,
                target = ui.target,
                config = state.config,
                range = state.range,
            )
        }
    }

    fun submitEditor(): Boolean {
        val editor = uiState.editor ?: return false
        if (!editor.canSubmit) return false
        val draft = editor.draft.copy(title = editor.draft.title.trim())
        update {
            copy(
                tasks = if (editor.isNew) {
                    tasks.withInserted(
                        index = editor.index,
                        task = draft,
                    )
                } else {
                    tasks.replacing(task = draft)
                },
                mode = ScreenMode.Selected(taskId = draft.id),
                reveal = revealOf(id = draft.id),
            )
        }
        return true
    }

    /** The draft lives only in the mode, so leaving it drops a new draft and restores an edited task. */
    fun cancelEditor() {
        val editor = uiState.editor ?: return
        update { copy(mode = editor.original?.let { ScreenMode.Selected(taskId = it.id) } ?: ScreenMode.Idle) }
    }

    fun onRevealHandled(request: RevealRequest) = set { if (reveal == request) copy(reveal = null) else this }

    fun duplicate(id: String) {
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return
        val duplicate = uiState.tasks[index].copy(id = newId())
        update {
            copy(
                tasks = tasks.withInserted(
                    index = index + 1,
                    task = duplicate,
                ),
                mode = ScreenMode.Selected(taskId = duplicate.id),
                reveal = revealOf(id = duplicate.id),
            )
        }
    }

    fun cycleHue(id: String) = update {
        copy(tasks = tasks.map { if (it.id == id) it.copy(hue = nextHue(hue = it.hue)) else it })
    }

    /** Offers Undo for [UndoMillis]. Deleting the task in the sheet closes the sheet. */
    fun delete(id: String): Boolean {
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return false
        val deleted = DeletedTask(
            task = uiState.tasks[index],
            index = index,
        )
        update {
            val next = when (val m = mode) {
                is ScreenMode.Editing -> if (m.editor.draft.id == id) {
                    ScreenMode.Idle
                } else {
                    ScreenMode.Editing(
                        editor = m.editor.shiftedFor(
                            changedRow = index,
                            by = -1,
                        ),
                    )
                }
                else -> ScreenMode.Idle
            }
            copy(
                tasks = tasks.filterNot { it.id == id },
                mode = next,
                pendingUndo = deleted,
            )
        }
        undoTimer?.cancel()
        undoTimer = viewModelScope.launch {
            delay(timeMillis = UndoMillis.toLong())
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
            val index = deleted.index.coerceIn(
                0,
                tasks.size,
            )
            val next = when (val m = mode) {
                is ScreenMode.Editing -> ScreenMode.Editing(
                    editor = m.editor.shiftedFor(
                        changedRow = index,
                        by = +1,
                    ),
                )
                is ScreenMode.Dragging -> m
                else -> ScreenMode.Selected(taskId = deleted.task.id)
            }
            copy(
                tasks = tasks.withInserted(
                    index = index,
                    task = deleted.task,
                ),
                mode = next,
                pendingUndo = null,
            )
        }
    }

    /**
     * A new draft's row follows a row inserted or removed at or above it, so it stays between the
     * same neighbours. An edit has no row of its own.
     */
    private fun TaskEditor.shiftedFor(
        changedRow: Int,
        by: Int,
    ): TaskEditor =
        if (isNew && changedRow < index + (if (by > 0) 1 else 0)) copy(index = index + by) else this

    private fun openDraft(
        start: Instant,
        end: Instant,
        index: Int,
    ) {
        val draft = Task(
            id = newId(),
            title = "",
            start = start,
            end = end,
            hue = hueFor(taskCount = uiState.tasks.size),
        )
        update {
            copy(
                mode = ScreenMode.Editing(
                    editor = newEditor(
                        draft = draft,
                        original = null,
                        index = index,
                    ),
                ),
            )
        }
    }

    private fun newEditor(
        draft: Task,
        original: Task?,
        index: Int,
    ) = TaskEditor(
        draft = draft,
        original = original,
        index = index,
        picker = null,
        title = TitleInput(
            focused = original == null,
            keyboardUp = false,
            keyboardSeen = false,
            hadFocus = false,
        ),
    )

    private fun newDragSession(
        mode: DragMode,
        task: Task,
        downViewportX: Float,
        row: Int,
    ) = DragSession(
        mode = mode,
        original = task,
        downViewportX = downViewportX,
        row = row,
        fingerDx = 0f,
        autoScrollDx = 0f,
        preview = task,
        hitMinimum = false,
        snapTicks = 0,
    )

    private fun monthOf(time: Instant): LocalDate =
        firstOfMonth(date = time.toLocalDateTime(timeZone = timeZone).date)

    private fun revealOf(id: String) = RevealRequest(
        taskId = id,
        seq = ++revealSeq,
    )

    @OptIn(ExperimentalUuidApi::class)
    private fun newId() = Uuid.random().toString()

    private fun hueFor(taskCount: Int): TaskHue = NewTaskHues[taskCount % NewTaskHues.size]

    private fun nextHue(hue: TaskHue): TaskHue = TaskHue.entries[(hue.ordinal + 1) % TaskHue.entries.size]

    /** Changes to the schedule or what the user is doing. Saves when tasks or settings changed. */
    private inline fun update(block: SchedulerUiState.() -> SchedulerUiState) {
        val before = uiState
        if (!before.loaded) return
        val after = before.block()
        uiState = after
        if (after.tasks != before.tasks || after.config != before.config) saveRequests.trySend(element = Unit)
    }

    /** Changes that are never saved, such as the settings sheet being open. */
    private inline fun set(block: SchedulerUiState.() -> SchedulerUiState) {
        uiState = uiState.block()
    }

    private inline fun updateConfig(block: TimelineConfig.() -> TimelineConfig) = update { copy(config = config.block()) }

    private inline fun updateEditor(crossinline block: TaskEditor.() -> TaskEditor) = update {
        val editing = mode as? ScreenMode.Editing ?: return@update this
        copy(mode = ScreenMode.Editing(editor = editing.editor.block()))
    }

    private inline fun updateDrag(crossinline block: SchedulerUiState.(DragSession) -> DragSession) = update {
        val dragging = mode as? ScreenMode.Dragging ?: return@update this
        copy(mode = dragging.copy(session = block(dragging.session)))
    }

    private companion object {
        const val NoRow = -1
        const val DrawingTaskId = "drawing"
        const val MillisPerMinute = 60_000L
        val DefaultDraftLength = 1.hours
        val NudgeStepWithoutSnap = 15.minutes

        /** Slate reads as "past", so new tasks rotate through the other hues. */
        val NewTaskHues = TaskHue.entries.filter { it != TaskHue.Slate }

        fun millisUntilNextMinute(current: Instant): Long =
            MillisPerMinute - current.toEpochMilliseconds() % MillisPerMinute
    }
}
