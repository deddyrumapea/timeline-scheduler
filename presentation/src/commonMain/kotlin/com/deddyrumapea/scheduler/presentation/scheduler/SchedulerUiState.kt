package com.deddyrumapea.scheduler.presentation.scheduler

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimeSpan
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.rules.SheetTimes
import com.deddyrumapea.scheduler.presentation.tasksheet.PickerUi
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskEditor
import com.deddyrumapea.scheduler.presentation.tasksheet.pickerUi
import com.deddyrumapea.scheduler.presentation.timeline.DragSession
import com.deddyrumapea.scheduler.presentation.undo.DeletedTask
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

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

internal fun List<Task>.withInserted(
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

internal fun List<Task>.replacing(task: Task): List<Task> = map { if (it.id == task.id) task else it }
