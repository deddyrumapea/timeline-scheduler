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

private val BarVerticalInset = 6.dp
private val BarGap = 1.dp
private const val MinBarWidthPx = 2f
private val FloatingGap = 16.dp
private val ScreenMargin = 8.dp
private val ToolbarHeight = 44.dp
private val ToolbarButtonShape = RoundedCornerShape(size = 10.dp)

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
): Modifier = pointerInput(key1 = Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        val press = awaitLongPressOrCancellation(pointerId = down.id) ?: return@awaitEachGesture
        onStart(press.position.x, press.position.y)
        val completed = drag(pointerId = press.id) { change ->
            onDrag(change.positionChange().x)
            change.consume()
        }
        if (completed) onEnd() else onCancel()
    }
}

/** The bar being drawn, in the row under the finger, with its length above it. */
@Composable
internal fun DrawPreview(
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
    val left = state.timeToX(time = preview.start) + gap
    val width = with(density) {
        (state.timeToX(time = preview.end) - left - gap).coerceAtLeast(MinBarWidthPx).toDp()
    }
    val barHeight = rowHeight - BarVerticalInset * 2
    val top = with(density) { (rowHeight * session.row + BarVerticalInset).roundToPx() }
    Box(
        modifier = Modifier
            .zIndex(zIndex = 2f)
            .offset {
                IntOffset(
                    x = (left - state.scrollX).roundToInt(),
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
    FloatingLabel(
        text = TimeFormat.duration(d = preview.duration),
        centerX = { left + with(density) { width.toPx() } / 2 - state.scrollX },
        viewportWidth = { state.viewportWidth },
        barTop = top,
        barHeightPx = with(density) { barHeight.roundToPx() },
    )
}

/** A dark bubble above a bar (or below it in the first row), clamped to the screen. */
@Composable
private fun FloatingLabel(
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
            .placeAboveBar(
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

/**
 * Places content centered on a bar, above it, or below when there is no room above.
 * Reads scroll in placement only, so it follows the bar without recomposing.
 */
internal fun Modifier.placeAboveBar(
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
            val above = barTop - FloatingGap.roundToPx() - placeable.height
            val y = if (above >= 0) above else barTop + barHeightPx + FloatingGap.roundToPx()
            placeable.place(
                x = x,
                y = y,
            )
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
    val shape = RoundedCornerShape(size = 12.dp)
    Row(
        modifier = Modifier
            .zIndex(zIndex = 5f)
            .placeAboveBar(
                centerX = centerX,
                viewportWidth = viewportWidth,
                barTop = barTop,
                barHeightPx = barHeightPx,
            )
            .semantics { contentDescription = "Task actions" }
            .elevation(
                level = Elevation.Floating,
                shape = shape,
            )
            .background(
                color = colors.ink,
                shape = shape,
            )
            .height(height = ToolbarHeight)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .height(height = ToolbarHeight)
                .clip(shape = ToolbarButtonShape)
                .clickable(
                    role = Role.Button,
                    onClick = onEdit,
                )
                .padding(
                    start = 8.dp,
                    end = 10.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StrokeIcon(
                icon = Icons.Pencil,
                tint = colors.surface,
                size = 18.dp,
                modifier = Modifier,
            )
            Spacer(modifier = Modifier.width(width = 6.dp))
            BasicText(
                text = "Edit",
                style = type.labelStrong.copy(color = colors.surface),
            )
        }
        ToolbarDivider()
        ToolbarIcon(
            icon = Icons.Copy,
            description = "Duplicate",
            onClick = onDuplicate,
        )
        ToolbarIcon(
            icon = Icons.Trash,
            description = "Delete",
            onClick = onDelete,
        )
        ToolbarDivider()
        Box(
            modifier = Modifier
                .size(size = ToolbarHeight)
                .clip(shape = ToolbarButtonShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Next color",
                    onClick = onCycleHue,
                )
                .semantics { contentDescription = "Color, ${hue.name.lowercase()}" },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(size = 24.dp)
                    .background(
                        color = colors.surface,
                        shape = CircleShape,
                    )
                    .padding(all = 2.dp)
                    .background(
                        color = colors.hue(hue = hue).solid,
                        shape = CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun ToolbarIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size = ToolbarHeight)
            .clip(shape = ToolbarButtonShape)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(
            icon = icon,
            tint = SchedulerTheme.colors.surface,
            size = 20.dp,
            modifier = Modifier,
        )
    }
}

@Composable
private fun ToolbarDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 1.dp)
            .width(width = 1.dp)
            .height(height = 20.dp)
            .background(color = SchedulerTheme.colors.ink3.copy(alpha = 0.6f)),
    )
}

/**
 * A deleted bar on its way out: shrinks to its center and fades in its old row, while the rows
 * below spring up to close the gap.
 */
@Composable
internal fun ExitingBar(
    deleted: DeletedTask,
    state: TimelineState,
    rowHeight: Dp,
) {
    val density = LocalDensity.current
    val progress = remember { Animatable(initialValue = 1f) }
    LaunchedEffect(key1 = Unit) {
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 180),
        )
    }
    val alpha by rememberUpdatedState(newValue = progress.value)
    if (alpha <= 0f) return
    val task = deleted.task
    val hue = SchedulerTheme.colors.hue(hue = task.hue)
    val gap = with(density) { BarGap.toPx() }
    val left = state.timeToX(time = task.start) + gap
    val width = with(density) {
        (state.timeToX(time = task.end) - left - gap).coerceAtLeast(MinBarWidthPx).toDp()
    }
    val top = with(density) { (rowHeight * deleted.index + BarVerticalInset).roundToPx() }
    Box(
        modifier = Modifier
            .zIndex(zIndex = 1.5f)
            .offset {
                IntOffset(
                    x = (left - state.scrollX).roundToInt(),
                    y = top,
                )
            }
            .wrapContentSize(
                align = Alignment.TopStart,
                unbounded = true,
            )
            .size(
                width = width,
                height = rowHeight - BarVerticalInset * 2,
            )
            .graphicsLayer {
                scaleX = alpha
                scaleY = alpha
                this.alpha = alpha
            }
            .background(
                color = hue.bg,
                shape = RoundedCornerShape(size = 8.dp),
            ),
    )
}
