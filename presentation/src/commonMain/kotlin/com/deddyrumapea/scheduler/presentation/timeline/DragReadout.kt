package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Elevation
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation
import kotlin.math.roundToInt

private val ReadoutBarGap = 16.dp
private val ReadoutEdgeMargin = 8.dp
private const val DragReadoutZIndex = 4f

@Composable
internal fun DragReadout(
    session: DragSession,
    centerX: () -> Float,
    viewportWidth: () -> Float,
    barTop: Int,
    barHeightPx: Int,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val readoutText = dragReadoutText(session = session)
    val shape = RoundedCornerShape(size = 10.dp)
    Row(
        modifier = Modifier
            .zIndex(zIndex = DragReadoutZIndex)
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints = Constraints())
                layout(
                    width = constraints.minWidth,
                    height = constraints.minHeight,
                ) {
                    val margin = ReadoutEdgeMargin.roundToPx()
                    val x = (centerX() - placeable.width / 2f).roundToInt()
                        .coerceIn(
                            margin,
                            (viewportWidth() - placeable.width - margin).roundToInt().coerceAtLeast(margin),
                        )
                    val yAboveBar = barTop - ReadoutBarGap.roundToPx() - placeable.height
                    val y = if (yAboveBar >= 0) yAboveBar else barTop + barHeightPx + ReadoutBarGap.roundToPx()
                    placeable.place(
                        x = x,
                        y = y,
                    )
                }
            }
            .elevation(
                level = Elevation.Floating,
                shape = shape,
            )
            .background(
                color = colors.ink,
                shape = shape,
            )
            .height(height = 32.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = readoutText.newValue,
            style = type.value.copy(
                fontSize = 12.sp,
                color = colors.surface,
            ),
        )
        Spacer(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .width(width = 1.dp)
                .height(height = 14.dp)
                .background(color = colors.ink3),
        )
        BasicText(
            text = readoutText.change,
            style = type.caption.copy(color = colors.surface),
        )
    }
}

private class DragReadoutText(
    val newValue: String,
    val change: String,
)

private fun dragReadoutText(session: DragSession): DragReadoutText {
    val preview = session.preview
    val original = session.original
    return when (session.mode) {
        DragMode.Move -> DragReadoutText(
            newValue = TimeFormat.signedDuration(d = preview.start - original.start),
            change = "${TimeFormat.duration(d = preview.duration)} long",
        )
        else -> {
            val durationChange = preview.duration - original.duration
            DragReadoutText(
                newValue = TimeFormat.duration(d = preview.duration),
                change = when {
                    durationChange.isPositive() -> "${TimeFormat.duration(d = durationChange)} longer"
                    durationChange.isNegative() -> "${TimeFormat.duration(d = durationChange)} shorter"
                    else -> "No change"
                },
            )
        }
    }
}
