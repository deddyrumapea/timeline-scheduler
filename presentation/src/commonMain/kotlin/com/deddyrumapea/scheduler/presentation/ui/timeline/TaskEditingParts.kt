package com.deddyrumapea.scheduler.presentation.ui.timeline

import androidx.compose.runtime.getValue
import com.deddyrumapea.scheduler.presentation.state.DragSession
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.presentation.state.DeletedTask
import com.deddyrumapea.scheduler.presentation.format.TimeFormat
import com.deddyrumapea.scheduler.presentation.ui.components.Icons
import com.deddyrumapea.scheduler.presentation.ui.components.StrokeIcon
import com.deddyrumapea.scheduler.presentation.ui.theme.Elevation
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.ui.theme.elevation
import kotlinx.datetime.TimeZone
import kotlin.math.roundToInt

/**
 * Long press on empty grid, then drag, to draw a new task.
 *
 * Only reacts to an unconsumed down: bars consume theirs, so pressing a bar never starts a draw.
 * Before the long press fires it consumes nothing, so the scrollables can still take the gesture.
 */
internal fun Modifier.drawToCreate(
    onStart: (x: Float, y: Float) -> Unit,
    onDrag: (dx: Float) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        val press = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
        onStart(press.position.x, press.position.y)
        val completed = drag(press.id) { change ->
            onDrag(change.positionChange().x)
            change.consume()
        }
        if (completed) onEnd() else onCancel()
    }
}

/** The bar being drawn, in the row under the finger, with its length above it. */
@Composable
internal fun DrawPreview(session: DragSession, state: TimelineState, rowHeight: Dp, zone: TimeZone) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val density = LocalDensity.current
    val p = session.preview
    val gap = with(density) { 1.dp.toPx() }
    val left = state.timeToX(p.start) + gap
    val width = with(density) { (state.timeToX(p.end) - left - gap).coerceAtLeast(2f).toDp() }
    val top = with(density) { (rowHeight * session.row + 6.dp).roundToPx() }
    Box(
        Modifier
            .zIndex(2f)
            .offset { IntOffset((left - state.scrollX).roundToInt(), top) }
            .wrapContentSize(Alignment.TopStart, unbounded = true)
            .size(width, rowHeight - 12.dp)
            .background(colors.accentSoft, RoundedCornerShape(8.dp))
            .dashedBorder(colors.accent, 1.5.dp, 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(
            TimeFormat.range(p.start, p.end, zone),
            style = type.timeStrong.copy(color = colors.accentInk),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp).wrapContentSize(Alignment.CenterStart, unbounded = true),
        )
    }
    FloatingLabel(
        text = TimeFormat.duration(p.duration),
        centerX = { left + with(density) { width.toPx() } / 2 - state.scrollX },
        viewportWidth = { state.viewportWidth },
        barTop = top,
        barHeightPx = with(density) { (rowHeight - 12.dp).roundToPx() },
    )
}

/** A dark bubble 16 dp above a bar (or below it in the first row), clamped to the screen. */
@Composable
private fun FloatingLabel(text: String, centerX: () -> Float, viewportWidth: () -> Float, barTop: Int, barHeightPx: Int) {
    val colors = SchedulerTheme.colors
    val shape = RoundedCornerShape(10.dp)
    BasicText(
        text,
        style = SchedulerTheme.type.value.copy(color = colors.surface),
        modifier = Modifier
            .zIndex(4f)
            .placeAboveBar(centerX, viewportWidth, barTop, barHeightPx)
            .elevation(Elevation.Floating, shape)
            .background(colors.ink, shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/**
 * Places content centered on a bar, 16 dp above it, or 16 dp below when there is no room above.
 * Reads scroll in placement only, so it follows the bar without recomposing.
 */
internal fun Modifier.placeAboveBar(centerX: () -> Float, viewportWidth: () -> Float, barTop: Int, barHeightPx: Int): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(Constraints())
        layout(constraints.minWidth, constraints.minHeight) {
            val margin = 8.dp.roundToPx()
            val maxX = (viewportWidth() - placeable.width - margin).roundToInt().coerceAtLeast(margin)
            val x = (centerX() - placeable.width / 2f).roundToInt().coerceIn(margin, maxX)
            val above = barTop - 16.dp.roundToPx() - placeable.height
            val y = if (above >= 0) above else barTop + barHeightPx + 16.dp.roundToPx()
            placeable.place(x, y)
        }
    }

/**
 * Edit, Duplicate, Delete and a color dot, on the selected bar. Same ink surface as the drag
 * readout so it reads as part of the same family of things that float over a bar.
 */
@Composable
internal fun SelectionToolbar(
    hue: TaskHue,
    centerX: () -> Float,
    viewportWidth: () -> Float,
    barTop: Int,
    barHeightPx: Int,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onCycleHue: () -> Unit,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .zIndex(5f)
            .placeAboveBar(centerX, viewportWidth, barTop, barHeightPx)
            .semantics { contentDescription = "Task actions" }
            .elevation(Elevation.Floating, shape)
            .background(colors.ink, shape)
            .height(44.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .height(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onEdit)
                .padding(start = 8.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StrokeIcon(Icons.Pencil, colors.surface, size = 18.dp)
            Spacer(Modifier.width(6.dp))
            BasicText("Edit", style = type.labelStrong.copy(color = colors.surface))
        }
        ToolbarDivider()
        ToolbarIcon(Icons.Copy, "Duplicate", onDuplicate)
        ToolbarIcon(Icons.Trash, "Delete", onDelete)
        ToolbarDivider()
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClickLabel = "Next color", onClick = onCycleHue)
                .semantics { contentDescription = "Color, ${hue.name.lowercase()}" },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .background(colors.surface, CircleShape)
                    .padding(2.dp)
                    .background(colors.hue(hue).solid, CircleShape),
            )
        }
    }
}

@Composable
private fun ToolbarIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(icon, SchedulerTheme.colors.surface, size = 20.dp)
    }
}

@Composable
private fun ToolbarDivider() {
    Box(Modifier.padding(horizontal = 1.dp).width(1.dp).height(20.dp).background(SchedulerTheme.colors.ink3.copy(alpha = 0.6f)))
}

/**
 * A deleted bar on its way out: shrinks to its center and fades over 180 ms in its old row, while
 * the rows below spring up to close the gap.
 */
@Composable
internal fun ExitingBar(deleted: DeletedTask, state: TimelineState, rowHeight: Dp) {
    val density = LocalDensity.current
    val progress = remember { Animatable(1f) }
    LaunchedEffect(Unit) { progress.animateTo(0f, tween(180)) }
    val alpha by rememberUpdatedState(progress.value)
    if (alpha <= 0f) return
    val task = deleted.task
    val hue = SchedulerTheme.colors.hue(task.hue)
    val gap = with(density) { 1.dp.toPx() }
    val left = state.timeToX(task.start) + gap
    val width = with(density) { (state.timeToX(task.end) - left - gap).coerceAtLeast(2f).toDp() }
    val top = with(density) { (rowHeight * deleted.index + 6.dp).roundToPx() }
    Box(
        Modifier
            .zIndex(1.5f)
            .offset { IntOffset((left - state.scrollX).roundToInt(), top) }
            .wrapContentSize(Alignment.TopStart, unbounded = true)
            .size(width, rowHeight - 12.dp)
            .graphicsLayer {
                scaleX = alpha
                scaleY = alpha
                this.alpha = alpha
            }
            .background(hue.bg, RoundedCornerShape(8.dp)),
    )
}
