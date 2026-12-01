package com.deddyrumapea.scheduler.presentation.tasksheet

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.rules.SheetTimes
import com.deddyrumapea.scheduler.domain.rules.TimeMath
import com.deddyrumapea.scheduler.presentation.scheduler.RevealRequest
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerUiState
import com.deddyrumapea.scheduler.presentation.scheduler.ScreenMode
import com.deddyrumapea.scheduler.presentation.scheduler.replacing
import com.deddyrumapea.scheduler.presentation.scheduler.withInserted
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private val DefaultDraftLength = 1.hours
private val HueThatReadsAsPast = TaskHue.Slate
private val NewTaskHues = TaskHue.entries.filter { it != HueThatReadsAsPast }

internal fun SchedulerUiState.withNewDraftAround(
    around: Instant,
    draftId: String,
): SchedulerUiState {
    if (!browseControlsEnabled) return this
    val length = maxOf(
        DefaultDraftLength,
        config.snap ?: DefaultDraftLength,
    )
    val snappedStart = TimeMath.snap(
        time = around,
        step = config.snap ?: TimeMath.SnapOffCommitStep,
        calendarAlignedOrigin = range.start,
    ).coerceIn(
        range.start,
        range.end - length,
    )
    val selectedIndex = tasks.indexOfFirst { it.id == selectedId }
    val rowBelowSelectionOrAtEnd = if (selectedIndex >= 0) selectedIndex + 1 else tasks.size
    return withDraftOpened(
        start = snappedStart,
        end = snappedStart + length,
        row = rowBelowSelectionOrAtEnd,
        draftId = draftId,
    )
}

internal fun SchedulerUiState.withDrawnDraft(
    start: Instant,
    end: Instant,
    drawnRow: Int,
    draftId: String,
): SchedulerUiState {
    val rowBelow = if (drawnRow >= tasks.size) tasks.size else drawnRow + 1
    return withDraftOpened(
        start = start,
        end = end,
        row = rowBelow,
        draftId = draftId,
    )
}

internal fun SchedulerUiState.withEditorOpenedFor(taskId: String): SchedulerUiState {
    if (!browseControlsEnabled) return this
    val index = tasks.indexOfFirst { it.id == taskId }
    if (index < 0) return this
    val task = tasks[index]
    return copy(
        mode = ScreenMode.Editing(
            editor = newEditor(
                draft = task,
                original = task,
                row = index,
            ),
        ),
    )
}

internal inline fun SchedulerUiState.withEditor(block: TaskEditor.() -> TaskEditor): SchedulerUiState {
    val editing = mode as? ScreenMode.Editing ?: return this
    return copy(mode = ScreenMode.Editing(editor = editing.editor.block()))
}

internal fun TaskEditor.withTitleFocus(focused: Boolean): TaskEditor {
    val titleTookFocus = focused
    return copy(
        title = title.focusChanged(now = focused),
        picker = if (titleTookFocus) null else picker,
    )
}

internal fun TaskEditor.withPickerToggled(
    target: PickerTarget,
    zone: TimeZone,
): TaskEditor {
    val isAlreadyOpen = picker?.target == target
    return if (isAlreadyOpen) {
        copy(picker = null)
    } else {
        copy(
            picker = PickerState(
                target = target,
                calendarOpen = false,
                month = monthOf(
                    time = timeAt(target = target),
                    zone = zone,
                ),
            ),
        )
    }
}

internal fun TaskEditor.withCalendarToggled(zone: TimeZone): TaskEditor {
    val openPicker = picker ?: return this
    return copy(
        picker = openPicker.copy(
            calendarOpen = !openPicker.calendarOpen,
            month = monthOf(
                time = timeAt(target = openPicker.target),
                zone = zone,
            ),
        ),
    )
}

internal fun SchedulerUiState.withMonthShown(by: Int): SchedulerUiState {
    val shownPicker = picker ?: return this
    val wouldLeaveAllowedRange = (by < 0 && !shownPicker.canShowPreviousMonth) || (by > 0 && !shownPicker.canShowNextMonth)
    if (wouldLeaveAllowedRange) return this
    return withEditor { copy(picker = picker?.shiftedMonth(by = by)) }
}

internal fun SchedulerUiState.withDatePicked(date: LocalDate): SchedulerUiState {
    val shownPicker = picker ?: return this
    if (date !in shownPicker.allowed) return this
    val state = this
    val sameTimeOfDayOnPickedDate = SheetTimes.keepingTimeOfDayOn(
        time = shownPicker.value,
        date = date,
        zone = timeZone,
    )
    return withEditor {
        withPicked(
            time = sameTimeOfDayOnPickedDate,
            target = shownPicker.target,
            config = state.config,
            range = state.range,
        ).copy(picker = picker?.copy(calendarOpen = !shownPicker.showsTimeWheel))
    }
}

internal fun SchedulerUiState.withTimePicked(time: Instant): SchedulerUiState {
    val shownPicker = picker ?: return this
    val state = this
    return withEditor {
        withPicked(
            time = time,
            target = shownPicker.target,
            config = state.config,
            range = state.range,
        )
    }
}

internal fun SchedulerUiState.withEditorSubmitted(reveal: RevealRequest): SchedulerUiState {
    val openEditor = editor ?: return this
    if (!openEditor.canSubmit) return this
    val draft = openEditor.draft.copy(title = openEditor.draft.title.trim())
    return copy(
        tasks = if (openEditor.isNew) {
            tasks.withInserted(
                index = openEditor.draftRow,
                task = draft,
            )
        } else {
            tasks.replacing(task = draft)
        },
        mode = ScreenMode.Selected(taskId = draft.id),
        reveal = reveal,
    )
}

internal fun SchedulerUiState.withEditorCancelled(): SchedulerUiState {
    val openEditor = editor ?: return this
    val modeWithoutDraft = openEditor.original?.let { ScreenMode.Selected(taskId = it.id) } ?: ScreenMode.Idle
    return copy(mode = modeWithoutDraft)
}

private fun SchedulerUiState.withDraftOpened(
    start: Instant,
    end: Instant,
    row: Int,
    draftId: String,
): SchedulerUiState {
    val draft = Task(
        id = draftId,
        title = "",
        start = start,
        end = end,
        hue = NewTaskHues[tasks.size % NewTaskHues.size],
    )
    return copy(
        mode = ScreenMode.Editing(
            editor = newEditor(
                draft = draft,
                original = null,
                row = row,
            ),
        ),
    )
}

private fun newEditor(
    draft: Task,
    original: Task?,
    row: Int,
): TaskEditor {
    val newTaskOpensWithTitleFocused = original == null
    return TaskEditor(
        draft = draft,
        original = original,
        draftRow = row,
        picker = null,
        title = TitleInput(
            focused = newTaskOpensWithTitleFocused,
            keyboardUp = false,
            keyboardShownSinceFocus = false,
            hasHadFocus = false,
        ),
    )
}

private fun monthOf(
    time: Instant,
    zone: TimeZone,
): LocalDate = firstOfMonth(date = time.toLocalDateTime(timeZone = zone).date)
