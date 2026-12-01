package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val FloatingGap = 16.dp
private val ScreenMargin = 8.dp

internal fun Modifier.placeCenteredAboveOrBelowBar(
    centerX: () -> Float,
    viewportWidth: () -> Float,
    barTop: Int,
    barHeightPx: Int,
): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints = Constraints())
        layout(
            width = constraints.minWidth,
            height = constraints.minHeight,
        ) {
            val margin = ScreenMargin.roundToPx()
            val maxX = (viewportWidth() - placeable.width - margin).roundToInt().coerceAtLeast(margin)
            val x = (centerX() - placeable.width / 2f).roundToInt().coerceIn(margin, maxX)
            val topWhenAbove = barTop - FloatingGap.roundToPx() - placeable.height
            val fitsAboveBar = topWhenAbove >= 0
            val topWhenBelow = barTop + barHeightPx + FloatingGap.roundToPx()
            val y = if (fitsAboveBar) topWhenAbove else topWhenBelow
            placeable.place(
                x = x,
                y = y,
            )
        }
    }
