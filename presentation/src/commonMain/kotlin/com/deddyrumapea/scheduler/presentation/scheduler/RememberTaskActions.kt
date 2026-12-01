package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.deddyrumapea.scheduler.presentation.timeline.TaskActions
import com.deddyrumapea.scheduler.presentation.timeline.TimelineState

@Composable
fun rememberTaskActions(
    viewModel: SchedulerViewModel,
    timeline: TimelineState,
): TaskActions {
    val haptics = LocalHapticFeedback.current
    return remember(
        key1 = viewModel,
        key2 = timeline,
    ) {
        TaskActions(
            onSelect = viewModel::select,
            onEdit = viewModel::startEdit,
            onDuplicate = {
                viewModel.duplicate(id = it)
                haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.Confirm)
            },
            onDelete = {
                if (viewModel.delete(id = it)) {
                    haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.Confirm)
                }
            },
            onCycleHue = viewModel::cycleHue,
            onNudge = viewModel::nudge,
            onStartBarDrag = viewModel::startDrag,
            onStartDrawOnEmptyGrid = viewModel::startDraw,
            onDragBy = {
                viewModel.dragBy(
                    dxPx = it,
                    pxPerMs = timeline.pxPerMs,
                )
            },
            onAutoScrolled = {
                viewModel.autoScrolled(
                    dxPx = it,
                    pxPerMs = timeline.pxPerMs,
                )
            },
            onEndDrag = viewModel::endDrag,
            onCancelDrag = viewModel::cancelDrag,
        )
    }
}
