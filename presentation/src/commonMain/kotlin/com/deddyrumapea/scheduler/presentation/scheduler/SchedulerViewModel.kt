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
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.repository.Schedule
import com.deddyrumapea.scheduler.domain.repository.ScheduleRepository
import com.deddyrumapea.scheduler.domain.rules.TimelineRange
import com.deddyrumapea.scheduler.presentation.tasksheet.PickerTarget
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskEditor
import com.deddyrumapea.scheduler.presentation.tasksheet.withCalendarToggled
import com.deddyrumapea.scheduler.presentation.tasksheet.withDatePicked
import com.deddyrumapea.scheduler.presentation.tasksheet.withEditor
import com.deddyrumapea.scheduler.presentation.tasksheet.withEditorCancelled
import com.deddyrumapea.scheduler.presentation.tasksheet.withEditorOpenedFor
import com.deddyrumapea.scheduler.presentation.tasksheet.withEditorSubmitted
import com.deddyrumapea.scheduler.presentation.tasksheet.withMonthShown
import com.deddyrumapea.scheduler.presentation.tasksheet.withNewDraftAround
import com.deddyrumapea.scheduler.presentation.tasksheet.withPickerToggled
import com.deddyrumapea.scheduler.presentation.tasksheet.withTimePicked
import com.deddyrumapea.scheduler.presentation.tasksheet.withTitleFocus
import com.deddyrumapea.scheduler.presentation.timeline.AccessibilityNudge
import com.deddyrumapea.scheduler.presentation.timeline.DragMode
import com.deddyrumapea.scheduler.presentation.timeline.DragOutcome
import com.deddyrumapea.scheduler.presentation.timeline.withAutoScrolledBy
import com.deddyrumapea.scheduler.presentation.timeline.withBarDragStarted
import com.deddyrumapea.scheduler.presentation.timeline.withDragCancelled
import com.deddyrumapea.scheduler.presentation.timeline.withDragEnded
import com.deddyrumapea.scheduler.presentation.timeline.withDrawStarted
import com.deddyrumapea.scheduler.presentation.timeline.withFingerDraggedBy
import com.deddyrumapea.scheduler.presentation.timeline.withNudged
import com.deddyrumapea.scheduler.presentation.undo.DeletedTask
import com.deddyrumapea.scheduler.presentation.undo.UndoWindowMillis
import com.deddyrumapea.scheduler.presentation.undo.deletionOf
import com.deddyrumapea.scheduler.presentation.undo.withDeleted
import com.deddyrumapea.scheduler.presentation.undo.withDeletionUndone
import com.deddyrumapea.scheduler.presentation.undo.withUndoOfferExpired
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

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

    fun select(id: String?) = updateAndSaveIfChanged { withSelected(id = id) }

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
        withBarDragStarted(
            mode = mode,
            task = task,
            downViewportX = downViewportX,
        )
    }

    fun startDraw(
        at: Instant,
        row: Int,
        downViewportX: Float,
    ) = updateAndSaveIfChanged {
        withDrawStarted(
            at = at,
            row = row,
            downViewportX = downViewportX,
        )
    }

    fun dragBy(
        dxPx: Float,
        pxPerMs: Double,
    ) = updateAndSaveIfChanged {
        withFingerDraggedBy(
            dxPx = dxPx,
            pxPerMs = pxPerMs,
        )
    }

    fun autoScrolled(
        dxPx: Float,
        pxPerMs: Double,
    ) = updateAndSaveIfChanged {
        withAutoScrolledBy(
            dxPx = dxPx,
            pxPerMs = pxPerMs,
        )
    }

    fun endDrag(): DragOutcome {
        val end = uiState.withDragEnded(newDraftId = newId())
        updateAndSaveIfChanged { end.state }
        return end.outcome
    }

    fun cancelDrag() = updateAndSaveIfChanged { withDragCancelled() }

    fun nudge(
        id: String,
        nudge: AccessibilityNudge,
    ) = updateAndSaveIfChanged {
        withNudged(
            id = id,
            nudge = nudge,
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

    fun startCreate(around: Instant) = updateAndSaveIfChanged {
        withNewDraftAround(
            around = around,
            draftId = newId(),
        )
    }

    fun startEdit(id: String) = updateAndSaveIfChanged { withEditorOpenedFor(taskId = id) }

    fun setTitle(title: String) = updateEditor { copy(draft = draft.copy(title = title)) }
    fun setHue(hue: TaskHue) = updateEditor { copy(draft = draft.copy(hue = hue)) }
    fun onTitleFocusChanged(focused: Boolean) = updateEditor { withTitleFocus(focused = focused) }
    fun onKeyboardChanged(up: Boolean) = updateEditor { copy(title = title.keyboardChanged(up = up)) }

    fun togglePicker(target: PickerTarget) = updateEditor {
        withPickerToggled(
            target = target,
            zone = timeZone,
        )
    }

    fun toggleCalendar() = updateEditor { withCalendarToggled(zone = timeZone) }
    fun showMonth(by: Int) = updateAndSaveIfChanged { withMonthShown(by = by) }
    fun pickDate(date: LocalDate) = updateAndSaveIfChanged { withDatePicked(date = date) }
    fun pickTime(time: Instant) = updateAndSaveIfChanged { withTimePicked(time = time) }

    fun submitEditor(): Boolean {
        val editor = uiState.editor ?: return false
        if (!editor.canSubmit) return false
        updateAndSaveIfChanged { withEditorSubmitted(reveal = revealOf(id = editor.draft.id)) }
        return true
    }

    fun cancelEditor() = updateAndSaveIfChanged { withEditorCancelled() }

    fun onRevealHandled(request: RevealRequest) = updateWithoutSaving {
        if (reveal == request) copy(reveal = null) else this
    }

    fun duplicate(id: String) {
        if (uiState.tasks.none { it.id == id }) return
        val duplicateId = newId()
        updateAndSaveIfChanged {
            withDuplicated(
                id = id,
                duplicateId = duplicateId,
                reveal = revealOf(id = duplicateId),
            )
        }
    }

    fun cycleHue(id: String) = updateAndSaveIfChanged { withHueCycled(id = id) }

    fun delete(id: String): Boolean {
        val deleted = uiState.tasks.deletionOf(id = id) ?: return false
        updateAndSaveIfChanged { withDeleted(deleted = deleted) }
        withdrawUndoAfterUndoWindow(deleted = deleted)
        return true
    }

    private fun withdrawUndoAfterUndoWindow(deleted: DeletedTask) {
        undoExpiryTimer?.cancel()
        undoExpiryTimer = viewModelScope.launch {
            delay(timeMillis = UndoWindowMillis.toLong())
            updateWithoutSaving { withUndoOfferExpired(deleted = deleted) }
        }
    }

    fun undoDelete() {
        if (uiState.undoableDeletion == null) return
        undoExpiryTimer?.cancel()
        updateAndSaveIfChanged { withDeletionUndone() }
    }

    private fun revealOf(id: String) = RevealRequest(
        taskId = id,
        uniqueRequestNumber = ++lastRevealRequestNumber,
    )

    @OptIn(ExperimentalUuidApi::class)
    private fun newId() = Uuid.random().toString()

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

    private inline fun updateEditor(crossinline block: TaskEditor.() -> TaskEditor) =
        updateAndSaveIfChanged { withEditor { block() } }

    private companion object {
        const val MillisPerMinute = 60_000L

        fun millisUntilNextMinute(current: Instant): Long =
            MillisPerMinute - current.toEpochMilliseconds() % MillisPerMinute
    }
}
