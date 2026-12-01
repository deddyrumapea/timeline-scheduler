package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.common.rowHeight
import com.deddyrumapea.scheduler.presentation.timeline.TimelineState

private val RevealMargin = 16.dp
private val ZoomPillAndNewTaskButtonHeight = 104.dp

@Composable
fun ScrollRowsClearOfOverlays(
    viewModel: SchedulerViewModel,
    timeline: TimelineState,
    verticalScroll: ScrollState,
    sheetHeightIncludingKeyboardPx: Int,
) {
    val ui = viewModel.uiState
    val density = LocalDensity.current

    LaunchedEffect(key1 = ui.reveal) {
        val request = ui.reveal ?: return@LaunchedEffect
        scrollRowClearOfBottom(
            index = viewModel.uiState.tasks.indexOfFirst { it.id == request.taskId },
            coveredBottomPx = with(density) { ZoomPillAndNewTaskButtonHeight.toPx() },
            viewModel = viewModel,
            timeline = timeline,
            verticalScroll = verticalScroll,
            density = density,
        )
        viewModel.onRevealHandled(request = request)
    }

    LaunchedEffect(
        key1 = ui.editor?.draft?.id,
        key2 = sheetHeightIncludingKeyboardPx,
        key3 = ui.config.rowHeight,
    ) {
        val openEditor = viewModel.uiState.editor ?: return@LaunchedEffect
        scrollRowClearOfBottom(
            index = viewModel.uiState.tasksWithLiveDraft.indexOfFirst { it.id == openEditor.draft.id },
            coveredBottomPx = sheetHeightIncludingKeyboardPx.toFloat(),
            viewModel = viewModel,
            timeline = timeline,
            verticalScroll = verticalScroll,
            density = density,
        )
    }
}

private suspend fun scrollRowClearOfBottom(
    index: Int,
    coveredBottomPx: Float,
    viewModel: SchedulerViewModel,
    timeline: TimelineState,
    verticalScroll: ScrollState,
    density: Density,
) {
    if (index < 0) return
    awaitContentResize()
    val rowPx = with(density) { viewModel.uiState.config.rowHeight.toPx() }
    val marginPx = with(density) { RevealMargin.toPx() }
    val rowTop = index * rowPx
    val rowBottom = rowTop + rowPx
    val visibleHeight = timeline.viewportHeight - coveredBottomPx
    val scroll = verticalScroll.value
    val target = when {
        rowBottom > scroll + visibleHeight - marginPx -> rowBottom - visibleHeight + marginPx
        rowTop < scroll -> rowTop - marginPx
        else -> return
    }
    verticalScroll.animateScrollTo(value = target.toInt().coerceAtLeast(0))
}

private suspend fun awaitContentResize() {
    withFrameNanos { }
}
