package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimeSpan
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.repository.Schedule
import com.deddyrumapea.scheduler.domain.repository.ScheduleRepository
import com.deddyrumapea.scheduler.domain.rules.SheetTimes
import com.deddyrumapea.scheduler.domain.rules.TimeMath
import com.deddyrumapea.scheduler.domain.rules.TimelineRange
import com.deddyrumapea.scheduler.presentation.tasksheet.PickerState
import com.deddyrumapea.scheduler.presentation.tasksheet.PickerTarget
import com.deddyrumapea.scheduler.presentation.tasksheet.PickerUi
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskEditor
import com.deddyrumapea.scheduler.presentation.tasksheet.TitleInput
import com.deddyrumapea.scheduler.presentation.tasksheet.firstOfMonth
import com.deddyrumapea.scheduler.presentation.tasksheet.pickerUi
import com.deddyrumapea.scheduler.presentation.tasksheet.shiftedMonth
import com.deddyrumapea.scheduler.presentation.tasksheet.timeAt
import com.deddyrumapea.scheduler.presentation.tasksheet.withPicked
import com.deddyrumapea.scheduler.presentation.timeline.DragMode
import com.deddyrumapea.scheduler.presentation.timeline.DragOutcome
import com.deddyrumapea.scheduler.presentation.timeline.DragSession
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

const val UndoWindowMillis = 5_000

data class DeletedTask(
    val task: Task,
    val index: Int,
)

data class RevealRequest(
    val taskId: String,
    val uniqueRequestNumber: Long,
)

enum class AccessibilityNudge { Earlier, Later, Extend, Shorten }

data class SchedulerUiState(
    val tasks: List<Task>,
    val config: TimelineConfig,
    val range: TimeSpan,
    val timeZone: TimeZone,
    val now: Instant,
    val mode: ScreenMode,
    val showSettings: Boolean,
    val undoableDeletion: DeletedTask?,
    val reveal: RevealRequest?,
    val hasLoadedSchedule: Boolean,
    val runsInMemoryOnly: Boolean,
) {
    val editor: TaskEditor? get() = (mode as? ScreenMode.Editing)?.editor

    val session: DragSession? get() = (mode as? ScreenMode.Dragging)?.session

    val selectedId: String?
        get() = when (mode) {
            ScreenMode.Idle -> null
            is ScreenMode.Selected -> mode.taskId
            is ScreenMode.Dragging -> mode.highlightedTaskId
            is ScreenMode.Editing -> mode.editor.draft.id
        }

    val browseControlsEnabled: Boolean get() = mode is ScreenMode.Idle || mode is ScreenMode.Selected

    val today: LocalDate get() = now.toLocalDateTime(timeZone = timeZone).date

    val tasksWithLiveDraft: List<Task>
        get() {
            val editor = editor ?: return tasks
            return if (editor.isNew) {
                tasks.withInserted(
                    index = editor.draftRow,
                    task = editor.draft,
                )
            } else {
                tasks.replacing(task = editor.draft)
            }
        }

    val pickersOfferTimeWheel: Boolean get() = SheetTimes.hasTimeWheel(step = config.snap)

    val picker: PickerUi?
        get() = editor?.pickerUi(
            config = config,
            range = range,
            zone = timeZone,
        )
}

private fun List<Task>.withInserted(
    index: Int,
    task: Task,
): List<Task> = toMutableList().apply {
    val indexWithinBounds = index.coerceIn(
        0,
        size,
    )
    add(
        indexWithinBounds,
        task,
    )
}

private fun List<Task>.replacing(task: Task): List<Task> = map { if (it.id == task.id) task else it }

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
            undoableDeletion = null,
            reveal = null,
            hasLoadedSchedule = false,
            runsInMemoryOnly = false,
        ),
    )
        private set

    private val latestStateSaveRequests = Channel<Unit>(capacity = Channel.CONFLATED)
    private var undoExpiryTimer: Job? = null
    private var lastRevealRequestNumber = 0L

    init {
        viewModelScope.launch {
            val savedSchedule = runCatching { repository.loadOrSeed() }.getOrNull()
            showLoadedSchedule(
                schedule = savedSchedule ?: Schedule(
                    tasks = emptyList(),
                    config = TimelineConfig.Default,
                ),
                runsInMemoryOnly = savedSchedule == null,
            )
            val storedScheduleIsSafeToOverwrite = savedSchedule != null
            if (storedScheduleIsSafeToOverwrite) saveLatestStateOnEachRequest()
        }
        viewModelScope.launch { refreshNowAtEveryMinuteBoundary() }
    }

    private fun showLoadedSchedule(
        schedule: Schedule,
        runsInMemoryOnly: Boolean,
    ) {
        uiState = uiState.copy(
            tasks = schedule.tasks,
            config = schedule.config,
            range = TimelineRange.around(
                now = startedAt,
                zone = timeZone,
                tasks = schedule.tasks,
            ),
            hasLoadedSchedule = true,
            runsInMemoryOnly = runsInMemoryOnly,
        )
    }

    private suspend fun saveLatestStateOnEachRequest() {
        for (ignored in latestStateSaveRequests) {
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

    private suspend fun refreshNowAtEveryMinuteBoundary() {
        while (true) {
            val current = clock.now()
            uiState = uiState.copy(now = current)
            delay(timeMillis = millisUntilNextMinute(current = current))
        }
    }

    fun select(id: String?) = updateAndSaveIfChanged {
        if (!browseControlsEnabled) {
            this
        } else {
            copy(mode = if (id == null) ScreenMode.Idle else ScreenMode.Selected(taskId = id))
        }
    }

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
    ) = updateAndSaveIfChanged {
        if (!browseControlsEnabled) {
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
                    highlightedTaskId = task.id,
                ),
            )
        }
    }

    fun startDraw(
        at: Instant,
        row: Int,
        downViewportX: Float,
    ) = updateAndSaveIfChanged {
        if (!browseControlsEnabled) return@updateAndSaveIfChanged this
        val step = config.snap ?: TimeMath.SnapOffCommitStep
        val anchor = TimeMath.snap(
            time = at,
            step = config.snap,
            calendarAlignedOrigin = range.start,
        ).coerceIn(
            range.start,
            range.end - step,
        )
        val oneStepTask = Task(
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
                    task = oneStepTask,
                    downViewportX = downViewportX,
                    row = row,
                ),
                highlightedTaskId = selectedId,
            ),
        )
    }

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

    fun endDrag(): DragOutcome {
        val dragging = uiState.mode as? ScreenMode.Dragging ?: return DragOutcome.None
        val session = dragging.session
        return if (session.mode == DragMode.Draw) {
            openSheetForDrawnTask(session = session)
        } else {
            commitMoveOrResizeAndEndDragInOneWrite(session = session)
        }
    }

    private fun openSheetForDrawnTask(session: DragSession): DragOutcome {
        val rowBelow = if (session.drawRow >= uiState.tasks.size) uiState.tasks.size else session.drawRow + 1
        openDraft(
            start = session.preview.start,
            end = session.preview.end,
            index = rowBelow,
        )
        return DragOutcome.Drawn
    }

    private fun commitMoveOrResizeAndEndDragInOneWrite(session: DragSession): DragOutcome {
        val changed = session.preview != session.original
        updateAndSaveIfChanged {
            copy(
                tasks = if (changed) tasks.replacing(task = session.preview) else tasks,
                mode = ScreenMode.Selected(taskId = session.original.id),
            )
        }
        return if (changed) DragOutcome.Committed else DragOutcome.Unchanged
    }

    fun cancelDrag() = updateAndSaveIfChanged {
        val dragging = mode as? ScreenMode.Dragging ?: return@updateAndSaveIfChanged this
        copy(mode = dragging.highlightedTaskId?.let { ScreenMode.Selected(taskId = it) } ?: ScreenMode.Idle)
    }

    fun nudge(
        id: String,
        nudge: AccessibilityNudge,
    ) = updateAndSaveIfChanged {
        val task = tasks.firstOrNull { it.id == id } ?: return@updateAndSaveIfChanged this
        val step = config.snap ?: NudgeStepWithoutSnap
        val moved = when (nudge) {
            AccessibilityNudge.Earlier -> TimeMath.move(
                task = task,
                delta = -step,
                step = config.snap,
                range = range,
            )
            AccessibilityNudge.Later -> TimeMath.move(
                task = task,
                delta = step,
                step = config.snap,
                range = range,
            )
            AccessibilityNudge.Extend -> TimeMath.resizeEnd(
                task = task,
                delta = step,
                step = config.snap,
                range = range,
            ).task
            AccessibilityNudge.Shorten -> TimeMath.resizeEnd(
                task = task,
                delta = -step,
                step = config.snap,
                range = range,
            ).task
        }
        copy(
            tasks = tasks.replacing(task = moved),
            mode = if (browseControlsEnabled) ScreenMode.Selected(taskId = id) else mode,
        )
    }

    fun openSettings() = updateWithoutSaving { copy(showSettings = true) }
    fun closeSettings() = updateWithoutSaving { copy(showSettings = false) }
    fun setTimeScale(scale: TimeScale) = updateConfig { withTimeScale(scale = scale) }
    fun setUnitWidth(width: Dp) = updateConfig { withUnitWidth(widthDp = width.value) }
    fun setSnap(step: Duration?) = updateConfig { withSnap(step = step) }
    fun cycleSnap() = updateConfig { withSnap(step = nextSnap()) }
    fun setRowHeight(height: Dp) = updateConfig { withRowHeight(heightDp = height.value) }
    fun resetConfig() = updateConfig { TimelineConfig.Default }

    fun startCreate(around: Instant) {
        val state = uiState
        if (!state.browseControlsEnabled) return
        val length = maxOf(
            DefaultDraftLength,
            state.config.snap ?: DefaultDraftLength,
        )
        val snappedStart = TimeMath.snap(
            time = around,
            step = state.config.snap ?: TimeMath.SnapOffCommitStep,
            calendarAlignedOrigin = state.range.start,
        ).coerceIn(
            state.range.start,
            state.range.end - length,
        )
        val selectedIndex = state.tasks.indexOfFirst { it.id == state.selectedId }
        val rowBelowSelectionOrAtEnd = if (selectedIndex >= 0) selectedIndex + 1 else state.tasks.size
        openDraft(
            start = snappedStart,
            end = snappedStart + length,
            index = rowBelowSelectionOrAtEnd,
        )
    }

    fun startEdit(id: String) {
        if (!uiState.browseControlsEnabled) return
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return
        val task = uiState.tasks[index]
        updateAndSaveIfChanged {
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

    fun onTitleFocusChanged(focused: Boolean) = updateEditor {
        val titleTookFocus = focused
        copy(
            title = title.focusChanged(now = focused),
            picker = if (titleTookFocus) null else picker,
        )
    }

    fun onKeyboardChanged(up: Boolean) = updateEditor { copy(title = title.keyboardChanged(up = up)) }

    fun togglePicker(target: PickerTarget) = updateEditor {
        val isAlreadyOpen = picker?.target == target
        if (isAlreadyOpen) {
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

    fun showMonth(by: Int) {
        val ui = uiState.picker ?: return
        val wouldLeaveAllowedRange = (by < 0 && !ui.canShowPreviousMonth) || (by > 0 && !ui.canShowNextMonth)
        if (wouldLeaveAllowedRange) return
        updateEditor { copy(picker = picker?.shiftedMonth(by = by)) }
    }

    fun pickDate(date: LocalDate) {
        val ui = uiState.picker ?: return
        if (date !in ui.allowed) return
        val state = uiState
        val sameTimeOfDayOnPickedDate = SheetTimes.keepingTimeOfDayOn(
            time = ui.value,
            date = date,
            zone = timeZone,
        )
        updateEditor {
            withPicked(
                time = sameTimeOfDayOnPickedDate,
                target = ui.target,
                config = state.config,
                range = state.range,
            ).copy(picker = picker?.copy(calendarOpen = !ui.showsTimeWheel))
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
        updateAndSaveIfChanged {
            copy(
                tasks = if (editor.isNew) {
                    tasks.withInserted(
                        index = editor.draftRow,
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

    fun cancelEditor() {
        val editor = uiState.editor ?: return
        val modeWithoutDraft = editor.original?.let { ScreenMode.Selected(taskId = it.id) } ?: ScreenMode.Idle
        updateAndSaveIfChanged { copy(mode = modeWithoutDraft) }
    }

    fun onRevealHandled(request: RevealRequest) = updateWithoutSaving {
        if (reveal == request) copy(reveal = null) else this
    }

    fun duplicate(id: String) {
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return
        val duplicate = uiState.tasks[index].copy(id = newId())
        updateAndSaveIfChanged {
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

    fun cycleHue(id: String) = updateAndSaveIfChanged {
        copy(tasks = tasks.map { if (it.id == id) it.copy(hue = nextHue(hue = it.hue)) else it })
    }

    fun delete(id: String): Boolean {
        val index = uiState.tasks.indexOfFirst { it.id == id }
        if (index < 0) return false
        val deleted = DeletedTask(
            task = uiState.tasks[index],
            index = index,
        )
        updateAndSaveIfChanged {
            val next = when (val m = mode) {
                is ScreenMode.Editing -> {
                    val deletedTaskIsOpenInSheet = m.editor.draft.id == id
                    if (deletedTaskIsOpenInSheet) {
                        ScreenMode.Idle
                    } else {
                        ScreenMode.Editing(
                            editor = m.editor.withDraftRowFollowing(
                                changedRow = index,
                                rowDelta = -1,
                            ),
                        )
                    }
                }
                else -> ScreenMode.Idle
            }
            copy(
                tasks = tasks.filterNot { it.id == id },
                mode = next,
                undoableDeletion = deleted,
            )
        }
        withdrawUndoAfterUndoWindow(deleted = deleted)
        return true
    }

    private fun withdrawUndoAfterUndoWindow(deleted: DeletedTask) {
        undoExpiryTimer?.cancel()
        undoExpiryTimer = viewModelScope.launch {
            delay(timeMillis = UndoWindowMillis.toLong())
            updateWithoutSaving { if (undoableDeletion == deleted) copy(undoableDeletion = null) else this }
        }
    }

    fun undoDelete() {
        val deleted = uiState.undoableDeletion ?: return
        undoExpiryTimer?.cancel()
        updateAndSaveIfChanged {
            if (tasks.any { it.id == deleted.task.id }) return@updateAndSaveIfChanged copy(undoableDeletion = null)
            val index = deleted.index.coerceIn(
                0,
                tasks.size,
            )
            val next = when (val m = mode) {
                is ScreenMode.Editing -> ScreenMode.Editing(
                    editor = m.editor.withDraftRowFollowing(
                        changedRow = index,
                        rowDelta = +1,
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
                undoableDeletion = null,
            )
        }
    }

    private fun TaskEditor.withDraftRowFollowing(
        changedRow: Int,
        rowDelta: Int,
    ): TaskEditor {
        val editedTaskHasNoRowOfItsOwn = !isNew
        if (editedTaskHasNoRowOfItsOwn) return this
        val isInsertion = rowDelta > 0
        val changeIsAtOrAboveDraft = if (isInsertion) changedRow <= draftRow else changedRow < draftRow
        return if (changeIsAtOrAboveDraft) copy(draftRow = draftRow + rowDelta) else this
    }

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
        updateAndSaveIfChanged {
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
    ): TaskEditor {
        val newTaskOpensWithTitleFocused = original == null
        return TaskEditor(
            draft = draft,
            original = original,
            draftRow = index,
            picker = null,
            title = TitleInput(
                focused = newTaskOpensWithTitleFocused,
                keyboardUp = false,
                keyboardShownSinceFocus = false,
                hasHadFocus = false,
            ),
        )
    }

    private fun newDragSession(
        mode: DragMode,
        task: Task,
        downViewportX: Float,
        row: Int,
    ) = DragSession(
        mode = mode,
        original = task,
        downViewportX = downViewportX,
        drawRow = row,
        fingerDx = 0f,
        autoScrollDx = 0f,
        preview = task,
        isPinnedAtMinimumLength = false,
        snapStepsCrossed = 0,
    )

    private fun monthOf(time: Instant): LocalDate =
        firstOfMonth(date = time.toLocalDateTime(timeZone = timeZone).date)

    private fun revealOf(id: String) = RevealRequest(
        taskId = id,
        uniqueRequestNumber = ++lastRevealRequestNumber,
    )

    @OptIn(ExperimentalUuidApi::class)
    private fun newId() = Uuid.random().toString()

    private fun hueFor(taskCount: Int): TaskHue = NewTaskHues[taskCount % NewTaskHues.size]

    private fun nextHue(hue: TaskHue): TaskHue = TaskHue.entries[(hue.ordinal + 1) % TaskHue.entries.size]

    private inline fun updateAndSaveIfChanged(block: SchedulerUiState.() -> SchedulerUiState) {
        val before = uiState
        if (!before.hasLoadedSchedule) return
        val after = before.block()
        uiState = after
        val scheduleChanged = after.tasks != before.tasks || after.config != before.config
        if (scheduleChanged) latestStateSaveRequests.trySend(element = Unit)
    }

    private inline fun updateWithoutSaving(block: SchedulerUiState.() -> SchedulerUiState) {
        uiState = uiState.block()
    }

    private inline fun updateConfig(block: TimelineConfig.() -> TimelineConfig) =
        updateAndSaveIfChanged { copy(config = config.block()) }

    private inline fun updateEditor(crossinline block: TaskEditor.() -> TaskEditor) = updateAndSaveIfChanged {
        val editing = mode as? ScreenMode.Editing ?: return@updateAndSaveIfChanged this
        copy(mode = ScreenMode.Editing(editor = editing.editor.block()))
    }

    private inline fun updateDrag(crossinline block: SchedulerUiState.(DragSession) -> DragSession) =
        updateAndSaveIfChanged {
            val dragging = mode as? ScreenMode.Dragging ?: return@updateAndSaveIfChanged this
            copy(mode = dragging.copy(session = block(dragging.session)))
        }

    private companion object {
        const val NoRow = -1
        const val DrawingTaskId = "drawing"
        const val MillisPerMinute = 60_000L
        val DefaultDraftLength = 1.hours
        val NudgeStepWithoutSnap = 15.minutes
        val HueThatReadsAsPast = TaskHue.Slate
        val NewTaskHues = TaskHue.entries.filter { it != HueThatReadsAsPast }

        fun millisUntilNextMinute(current: Instant): Long =
            MillisPerMinute - current.toEpochMilliseconds() % MillisPerMinute
    }
}
