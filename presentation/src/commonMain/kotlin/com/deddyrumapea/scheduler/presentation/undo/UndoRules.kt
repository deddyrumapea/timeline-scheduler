package com.deddyrumapea.scheduler.presentation.undo

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerUiState
import com.deddyrumapea.scheduler.presentation.scheduler.ScreenMode
import com.deddyrumapea.scheduler.presentation.scheduler.withInserted
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskEditor

internal fun List<Task>.deletionOf(id: String): DeletedTask? {
    val index = indexOfFirst { it.id == id }
    if (index < 0) return null
    return DeletedTask(
        task = this[index],
        index = index,
    )
}

internal fun SchedulerUiState.withDeleted(deleted: DeletedTask): SchedulerUiState {
    val id = deleted.task.id
    val next = when (val m = mode) {
        is ScreenMode.Editing -> {
            val deletedTaskIsOpenInSheet = m.editor.draft.id == id
            if (deletedTaskIsOpenInSheet) {
                ScreenMode.Idle
            } else {
                ScreenMode.Editing(
                    editor = m.editor.withDraftRowFollowing(
                        changedRow = deleted.index,
                        rowDelta = -1,
                    ),
                )
            }
        }
        else -> ScreenMode.Idle
    }
    return copy(
        tasks = tasks.filterNot { it.id == id },
        mode = next,
        undoableDeletion = deleted,
    )
}

internal fun SchedulerUiState.withDeletionUndone(): SchedulerUiState {
    val deleted = undoableDeletion ?: return this
    if (tasks.any { it.id == deleted.task.id }) return copy(undoableDeletion = null)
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
    return copy(
        tasks = tasks.withInserted(
            index = index,
            task = deleted.task,
        ),
        mode = next,
        undoableDeletion = null,
    )
}

internal fun SchedulerUiState.withUndoOfferExpired(deleted: DeletedTask): SchedulerUiState =
    if (undoableDeletion == deleted) copy(undoableDeletion = null) else this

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
