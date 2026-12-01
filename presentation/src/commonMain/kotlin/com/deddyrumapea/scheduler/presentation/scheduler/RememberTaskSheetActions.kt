package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskSheetActions

@Composable
fun rememberTaskSheetActions(viewModel: SchedulerViewModel): TaskSheetActions {
    val haptics = LocalHapticFeedback.current
    return remember(key1 = viewModel) {
        TaskSheetActions(
            onTitle = viewModel::setTitle,
            onTitleFocus = viewModel::onTitleFocusChanged,
            onKeyboardVisibilityChange = viewModel::onKeyboardChanged,
            onTogglePicker = viewModel::togglePicker,
            onToggleCalendar = viewModel::toggleCalendar,
            onShowMonth = viewModel::showMonth,
            onPickDate = viewModel::pickDate,
            onPickTime = viewModel::pickTime,
            onHue = viewModel::setHue,
            onSubmit = {
                if (viewModel.submitEditor()) {
                    haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.Confirm)
                }
            },
            onCancel = viewModel::cancelEditor,
            onDelete = {
                viewModel.uiState.editor?.let {
                    if (viewModel.delete(id = it.draft.id)) {
                        haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.Confirm)
                    }
                }
            },
        )
    }
}
