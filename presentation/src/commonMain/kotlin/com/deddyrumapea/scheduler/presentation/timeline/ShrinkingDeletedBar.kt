package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.undo.DeletedTask
import kotlin.math.roundToInt

@Composable
internal fun ShrinkingDeletedBar(
    deleted: DeletedTask,
    state: TimelineState,
    rowHeight: Dp,
) {
    val density = LocalDensity.current
    val remainingFraction = remember { Animatable(initialValue = 1f) }
    LaunchedEffect(key1 = Unit) {
        remainingFraction.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 180),
        )
    }
    val scaleAndAlpha by rememberUpdatedState(newValue = remainingFraction.value)
    val hasFullyExited = scaleAndAlpha <= 0f
    if (hasFullyExited) return
    val task = deleted.task
    val hue = SchedulerTheme.colors.hue(hue = task.hue)
    val gap = with(density) { BarGap.toPx() }
    val left = state.timeToContentX(time = task.start) + gap
    val drawnSpan = state.composedWindow.clip(
        leftPx = left,
        widthPx = (state.timeToContentX(time = task.end) - left - gap).coerceAtLeast(MinBarWidthPx),
    )
    val width = with(density) { drawnSpan.widthPx.toDp() }
    val topInFormerRow = with(density) { (rowHeight * deleted.index + BarInset).roundToPx() }
    Box(
        modifier = Modifier
            .zIndex(zIndex = 1.5f)
            .offset {
                IntOffset(
                    x = (drawnSpan.leftPx - state.scrollX).roundToInt(),
                    y = topInFormerRow,
                )
            }
            .wrapContentSize(
                align = Alignment.TopStart,
                unbounded = true,
            )
            .size(
                width = width,
                height = rowHeight - BarInset * 2,
            )
            .graphicsLayer {
                scaleX = scaleAndAlpha
                scaleY = scaleAndAlpha
                alpha = scaleAndAlpha
            }
            .background(
                color = hue.restTint,
                shape = RoundedCornerShape(size = 8.dp),
            ),
    )
}
