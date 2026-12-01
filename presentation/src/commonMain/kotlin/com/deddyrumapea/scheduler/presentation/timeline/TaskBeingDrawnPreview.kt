package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Elevation
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation
import kotlin.math.roundToInt
import kotlinx.datetime.TimeZone

internal const val MinBarWidthPx = 2f

@Composable
internal fun TaskBeingDrawnPreview(
    session: DragSession,
    state: TimelineState,
    rowHeight: Dp,
    zone: TimeZone,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val density = LocalDensity.current
    val preview = session.preview
    val gap = with(density) { BarGap.toPx() }
    val left = state.timeToContentX(time = preview.start) + gap
    val fullWidthPx = (state.timeToContentX(time = preview.end) - left - gap).coerceAtLeast(MinBarWidthPx)
    val drawnSpan = state.composedWindow.clip(
        leftPx = left,
        widthPx = fullWidthPx,
    )
    val width = with(density) { drawnSpan.widthPx.toDp() }
    val barHeight = rowHeight - BarInset * 2
    val top = with(density) { (rowHeight * session.drawRow + BarInset).roundToPx() }
    Box(
        modifier = Modifier
            .zIndex(zIndex = 2f)
            .offset {
                IntOffset(
                    x = (drawnSpan.leftPx - state.scrollX).roundToInt(),
                    y = top,
                )
            }
            .wrapContentSize(
                align = Alignment.TopStart,
                unbounded = true,
            )
            .size(
                width = width,
                height = barHeight,
            )
            .background(
                color = colors.accentSoft,
                shape = RoundedCornerShape(size = 8.dp),
            )
            .dashedBorder(
                color = colors.accent,
                width = 1.5.dp,
                radius = 8.dp,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(
            text = TimeFormat.range(
                start = preview.start,
                end = preview.end,
                zone = zone,
            ),
            style = type.timeStrong.copy(color = colors.accentInk),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .padding(horizontal = 9.dp)
                .wrapContentSize(
                    align = Alignment.CenterStart,
                    unbounded = true,
                ),
        )
    }
    InkBubbleOverBar(
        text = TimeFormat.duration(d = preview.duration),
        centerX = { left + fullWidthPx / 2 - state.scrollX },
        viewportWidth = { state.viewportWidth },
        barTop = top,
        barHeightPx = with(density) { barHeight.roundToPx() },
    )
}

@Composable
private fun InkBubbleOverBar(
    text: String,
    centerX: () -> Float,
    viewportWidth: () -> Float,
    barTop: Int,
    barHeightPx: Int,
) {
    val colors = SchedulerTheme.colors
    val shape = RoundedCornerShape(size = 10.dp)
    BasicText(
        text = text,
        style = SchedulerTheme.type.value.copy(color = colors.surface),
        modifier = Modifier
            .zIndex(zIndex = 4f)
            .placeCenteredAboveOrBelowBar(
                centerX = centerX,
                viewportWidth = viewportWidth,
                barTop = barTop,
                barHeightPx = barHeightPx,
            )
            .elevation(
                level = Elevation.Floating,
                shape = shape,
            )
            .background(
                color = colors.ink,
                shape = shape,
            )
            .padding(
                horizontal = 10.dp,
                vertical = 5.dp,
            ),
    )
}
