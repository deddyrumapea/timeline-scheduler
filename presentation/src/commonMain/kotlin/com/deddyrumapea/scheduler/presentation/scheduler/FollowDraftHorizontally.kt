package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.deddyrumapea.scheduler.presentation.timeline.TimelineState

private const val DraftFollowAnchor = 0.3f

@Composable
fun FollowDraftHorizontally(
    viewModel: SchedulerViewModel,
    timeline: TimelineState,
) {
    val editor = viewModel.uiState.editor
    LaunchedEffect(
        key1 = editor?.draft?.start,
        key2 = editor?.draft?.end,
    ) {
        val draft = viewModel.uiState.editor?.draft ?: return@LaunchedEffect
        val draftLeft = timeline.timeToContentX(time = draft.start) - timeline.scrollX
        val draftRight = timeline.timeToContentX(time = draft.end) - timeline.scrollX
        val draftOffscreen = draftRight < 0f || draftLeft > timeline.viewportWidth
        if (draftOffscreen) {
            timeline.animateTimeToViewportFraction(
                time = draft.start,
                viewportFraction = DraftFollowAnchor,
            )
        }
    }
}
