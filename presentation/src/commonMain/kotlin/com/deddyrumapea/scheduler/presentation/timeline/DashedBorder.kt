package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val DashLength = 5.dp
private const val DashGapRatio = 0.7f

fun Modifier.dashedBorder(
    color: Color,
    width: Dp,
    radius: Dp,
): Modifier = drawBehind {
    val strokeWidth = width.toPx()
    val dashLength = DashLength.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(
            x = strokeWidth / 2,
            y = strokeWidth / 2,
        ),
        size = Size(
            width = size.width - strokeWidth,
            height = size.height - strokeWidth,
        ),
        cornerRadius = CornerRadius(x = radius.toPx()),
        style = Stroke(
            width = strokeWidth,
            pathEffect = PathEffect.dashPathEffect(
                intervals = floatArrayOf(
                    dashLength,
                    dashLength * DashGapRatio,
                ),
            ),
        ),
    )
}
