package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange

internal fun Modifier.longPressDragToDrawTask(
    onStart: (x: Float, y: Float) -> Unit,
    onDrag: (dx: Float) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
): Modifier = pointerInput(key1 = Unit) {
    awaitEachGesture {
        val downOnEmptyGrid = awaitFirstDown(requireUnconsumed = true)
        val longPress = awaitLongPressOrCancellation(pointerId = downOnEmptyGrid.id) ?: return@awaitEachGesture
        onStart(longPress.position.x, longPress.position.y)
        val completed = drag(pointerId = longPress.id) { change ->
            onDrag(change.positionChange().x)
            change.consume()
        }
        if (completed) onEnd() else onCancel()
    }
}
