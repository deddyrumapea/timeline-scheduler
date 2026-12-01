package com.deddyrumapea.scheduler.presentation.tasksheet

import com.deddyrumapea.scheduler.domain.model.TaskHue
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class TaskSheetActions(
    val onTitle: (String) -> Unit,
    val onTitleFocus: (Boolean) -> Unit,
    val onKeyboardVisibilityChange: (Boolean) -> Unit,
    val onTogglePicker: (PickerTarget) -> Unit,
    val onToggleCalendar: () -> Unit,
    val onShowMonth: (by: Int) -> Unit,
    val onPickDate: (LocalDate) -> Unit,
    val onPickTime: (Instant) -> Unit,
    val onHue: (TaskHue) -> Unit,
    val onSubmit: () -> Unit,
    val onCancel: () -> Unit,
    val onDelete: () -> Unit,
)
