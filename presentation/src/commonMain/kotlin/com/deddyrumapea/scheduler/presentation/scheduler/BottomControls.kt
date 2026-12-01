package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.rules.TimeMath
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.designsystem.NewTaskButton
import com.deddyrumapea.scheduler.presentation.designsystem.Toast
import com.deddyrumapea.scheduler.presentation.designsystem.ZoomPill
import com.deddyrumapea.scheduler.presentation.timeline.DragSession
import kotlin.time.Duration

@Composable
fun BottomControls(
    browseControlsEnabled: Boolean,
    session: DragSession?,
    config: TimelineConfig,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onZoomIn: () -> Unit,
    onNewTask: () -> Unit,
    modifier: Modifier,
) {
    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = browseControlsEnabled,
            enter = fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = fadeOut(animationSpec = tween(durationMillis = 120)),
            modifier = Modifier
                .align(alignment = Alignment.BottomStart)
                .padding(
                    start = 20.dp,
                    bottom = 28.dp,
                ),
        ) {
            ZoomPill(
                percent = config.zoomPercent,
                onZoomOut = onZoomOut,
                onReset = onResetZoom,
                onZoomIn = onZoomIn,
                modifier = Modifier,
            )
        }
        AnimatedVisibility(
            visible = browseControlsEnabled,
            enter = fadeIn(animationSpec = tween(durationMillis = 180)) + scaleIn(initialScale = 0.8f),
            exit = fadeOut(animationSpec = tween(durationMillis = 120)) + scaleOut(targetScale = 0.8f),
            modifier = Modifier
                .align(alignment = Alignment.BottomEnd)
                .padding(
                    end = 20.dp,
                    bottom = 24.dp,
                ),
        ) {
            NewTaskButton(
                onClick = onNewTask,
                modifier = Modifier,
            )
        }
        AnimatedVisibility(
            visible = !browseControlsEnabled,
            enter = fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = fadeOut(animationSpec = tween(durationMillis = 150)),
            modifier = Modifier
                .align(alignment = Alignment.BottomCenter)
                .padding(bottom = 28.dp),
        ) {
            if (session != null) {
                Toast(
                    text = dragToastText(
                        session = session,
                        snap = config.snap,
                    ),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

private fun dragToastText(
    session: DragSession,
    snap: Duration?,
): String = when {
    session.isPinnedAtMinimumLength -> "Minimum length ${TimeFormat.snapToastLabel(step = TimeMath.minDuration(step = snap))}"
    snap == null -> "Snap off, free drag"
    else -> "Snapping to ${TimeFormat.snapToastLabel(step = snap)}"
}
