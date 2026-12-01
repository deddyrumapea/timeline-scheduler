package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.presentation.common.rememberUntilExitFinishes
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme

private val SnapGuideWidth = 2.dp
private val SnapGuideDash = 6.dp
private val SnapGuideGap = 4.dp
private const val SnapGuideFadeInMillis = 90
private const val SnapGuideFadeOutMillis = 150
private const val SnappedEdgeGuidesZIndex = 1.5f

@Composable
internal fun SnappedEdgeGuides(
    state: TimelineState,
    session: DragSession?,
    liveSession: () -> DragSession?,
    draft: () -> Task?,
) {
    val accent = SchedulerTheme.colors.accent
    val lastSession = rememberUntilExitFinishes(value = session)
    val active = session != null || draft() != null
    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = if (active) SnapGuideFadeInMillis else SnapGuideFadeOutMillis),
    )
    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(zIndex = SnappedEdgeGuidesZIndex)
            .drawBehind {
                if (alpha == 0f) return@drawBehind
                val lineWidth = SnapGuideWidth.toPx()
                val dashEffect = PathEffect.dashPathEffect(
                    intervals = floatArrayOf(
                        SnapGuideDash.toPx(),
                        SnapGuideGap.toPx(),
                    ),
                )
                val currentDraft = draft()
                val edges = when {
                    liveSession() == null && currentDraft != null -> listOf(
                        currentDraft.start,
                        currentDraft.end,
                    )
                    lastSession == null -> emptyList()
                    lastSession.mode == DragMode.ResizeStart -> listOf(lastSession.preview.start)
                    lastSession.mode == DragMode.ResizeEnd -> listOf(lastSession.preview.end)
                    else -> listOf(
                        lastSession.preview.start,
                        lastSession.preview.end,
                    )
                }
                edges.forEach { edge ->
                    val edgeX = state.timeToContentX(time = edge) - state.scrollX
                    drawLine(
                        color = accent.copy(alpha = alpha),
                        start = Offset(
                            x = edgeX,
                            y = 0f,
                        ),
                        end = Offset(
                            x = edgeX,
                            y = size.height,
                        ),
                        strokeWidth = lineWidth,
                        pathEffect = dashEffect,
                    )
                }
            },
    )
}
