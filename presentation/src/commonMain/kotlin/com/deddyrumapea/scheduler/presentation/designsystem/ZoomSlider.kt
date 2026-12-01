package com.deddyrumapea.scheduler.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Elevation
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation

@Composable
fun ZoomSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    description: String,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val onChange by rememberUpdatedState(newValue = onValueChange)
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier = modifier
            .height(height = TouchTargetSize)
            .adjustableByScreenReadersAsSlider(
                description = description,
                value = value,
                range = range,
                onValueChange = onValueChange,
            )
            .pointerInput(key1 = range) {
                fun update(x: Float) {
                    val positionFraction = (x / size.width).coerceIn(0f, 1f)
                    onChange(range.start + positionFraction * (range.endInclusive - range.start))
                }
                detectTapGestures { update(x = it.x) }
            }
            .pointerInput(
                key1 = range,
                key2 = "drag",
            ) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val positionFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    onChange(range.start + positionFraction * (range.endInclusive - range.start))
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = SliderTrackHeight)
                .background(
                    color = colors.sunken,
                    shape = CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .width(width = maxWidth * fraction)
                .height(height = SliderTrackHeight)
                .background(
                    color = colors.accent,
                    shape = CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .offset(x = maxWidth * fraction - SliderThumbSize / 2)
                .size(size = SliderThumbSize)
                .elevation(
                    level = Elevation.Low,
                    shape = CircleShape,
                )
                .background(
                    color = colors.surface,
                    shape = CircleShape,
                )
                .border(
                    width = 2.dp,
                    color = colors.accent,
                    shape = CircleShape,
                ),
        )
    }
}

private val SliderTrackHeight = 4.dp
private val SliderThumbSize = 24.dp

private fun Modifier.adjustableByScreenReadersAsSlider(
    description: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
): Modifier =
    semantics {
        contentDescription = description
        progressBarRangeInfo = ProgressBarRangeInfo(
            current = value,
            range = range,
        )
        setProgress { onValueChange(it.coerceIn(range)); true }
    }
