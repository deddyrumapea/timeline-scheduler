package com.deddyrumapea.scheduler.presentation.tasksheet

import com.deddyrumapea.scheduler.domain.model.Task

data class TaskEditor(
    val draft: Task,
    val original: Task?,
    val draftRow: Int,
    val picker: PickerState?,
    val title: TitleInput,
) {
    val isNew: Boolean get() = original == null
    val canSubmit: Boolean get() = draft.title.isNotBlank()

    val isSheetCompact: Boolean get() = title.keepsSheetCompact
}
