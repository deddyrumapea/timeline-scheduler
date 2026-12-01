package com.deddyrumapea.scheduler.presentation.ui.timeline

import androidx.compose.runtime.getValue
import com.deddyrumapea.scheduler.presentation.state.DragMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.presentation.ui.theme.Elevation
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.ui.theme.elevation

enum class BarState { Rest, Pressed, Selected, Moving, Resizing, Draft }

private val BarShape = RoundedCornerShape(size = 8.dp)
private val CompactWidth = 64.dp
private val CompactLabelGap = 8.dp
private val MinVisibleLabelWidth = 48.dp
private val GripInset = 6.dp
private const val UntitledPlaceholder = "Untitled"
private const val MovingScale = 1.03f
private const val PressedScale = 0.98f
private const val DimmedAlpha = 0.45f
private const val PlaceholderAlpha = 0.6f

/**
 * Pure visuals for one bar: no gestures. The parent sizes it to the bar's width and row.
 *
 * @param visibleLeft how many pixels of the bar's left part are scrolled off screen, read in
 * layout so the label can pin to the visible edge without recomposing on every scroll frame.
 */
@Composable
fun TaskBar(
    title: String,
    range: String,
    hue: TaskHue,
    width: Dp,
    state: BarState,
    activeEdge: DragMode?,
    showRange: Boolean,
    dimmed: Boolean,
    visibleLeft: () -> Int,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val hueColors = colors.hue(hue = hue)
    val solid = state == BarState.Selected || state == BarState.Moving || state == BarState.Resizing
    val compact = width < CompactWidth
    val showGrips = (state == BarState.Selected || state == BarState.Resizing) && !compact
    val isUntitled = title.isBlank()
    val displayTitle = title.ifBlank { UntitledPlaceholder }

    val lift by animateFloatAsState(
        targetValue = when (state) {
            BarState.Moving -> MovingScale
            BarState.Pressed -> PressedScale
            else -> 1f
        },
        animationSpec = tween(durationMillis = if (state == BarState.Moving) 120 else 180),
    )
    val dimAlpha by animateFloatAsState(
        targetValue = if (dimmed) DimmedAlpha else 1f,
        animationSpec = tween(durationMillis = 150),
    )

    Box(modifier = modifier.alpha(alpha = dimAlpha)) {
        val bg = if (solid) hueColors.solid else hueColors.bg
        val fg = if (solid) colors.onSolid else hueColors.fg
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = lift
                    scaleY = lift
                    translationY = if (state == BarState.Moving) -4.dp.toPx() else 0f
                }
                .then(
                    other = when (state) {
                        BarState.Moving -> Modifier.elevation(
                            level = Elevation.Drag,
                            shape = BarShape,
                        )
                        BarState.Selected, BarState.Resizing -> Modifier.elevation(
                            level = Elevation.Floating,
                            shape = BarShape,
                        )
                        else -> Modifier
                    },
                )
                .background(
                    color = bg,
                    shape = BarShape,
                )
                .then(
                    other = if (state == BarState.Draft) {
                        Modifier.dashedBorder(
                            color = hueColors.solid,
                            width = 1.5.dp,
                            radius = 8.dp,
                        )
                    } else {
                        Modifier
                    },
                )
                .then(
                    other = if (state == BarState.Pressed) {
                        Modifier.border(
                            width = 2.dp,
                            color = hueColors.solid,
                            shape = BarShape,
                        )
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (!compact) {
                Column(
                    modifier = Modifier
                        .align(alignment = Alignment.CenterStart)
                        .padding(horizontal = if (showGrips) 18.dp else 10.dp)
                        .pinToVisibleStart(visibleLeft = visibleLeft),
                ) {
                    BasicText(
                        text = displayTitle,
                        style = type.barTitle.copy(color = if (isUntitled) fg.copy(alpha = PlaceholderAlpha) else fg),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showRange) {
                        BasicText(
                            text = range,
                            style = type.time.copy(color = fg),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (showGrips) {
                Grip(
                    modifier = Modifier
                        .align(alignment = Alignment.CenterStart)
                        .padding(start = GripInset),
                    active = activeEdge == DragMode.ResizeStart,
                    resizing = state == BarState.Resizing,
                )
                Grip(
                    modifier = Modifier
                        .align(alignment = Alignment.CenterEnd)
                        .padding(end = GripInset),
                    active = activeEdge == DragMode.ResizeEnd,
                    resizing = state == BarState.Resizing,
                )
            }
        }
        if (compact) {
            Column(
                modifier = Modifier
                    .align(alignment = Alignment.CenterStart)
                    .offset(x = width + CompactLabelGap)
                    .wrapContentWidth(
                        align = Alignment.Start,
                        unbounded = true,
                    ),
            ) {
                BasicText(
                    text = displayTitle,
                    style = type.barTitle.copy(color = if (isUntitled) colors.ink3 else colors.ink),
                    maxLines = 1,
                    softWrap = false,
                )
                if (showRange) {
                    BasicText(
                        text = range,
                        style = type.time.copy(color = colors.ink3),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * While the bar's start is scrolled off, shifts the label to the visible edge and narrows it to
 * the visible part. Done in layout, so scrolling relayouts the label without recomposing the bar.
 */
private fun Modifier.pinToVisibleStart(visibleLeft: () -> Int): Modifier =
    layout { measurable, constraints ->
        val fullWidth = constraints.maxWidth
        val minVisibleWidth = minOf(fullWidth, MinVisibleLabelWidth.roundToPx())
        val shift = visibleLeft().coerceIn(0, fullWidth - minVisibleWidth)
        val placeable = measurable.measure(
            constraints = constraints.copy(
                minWidth = 0,
                maxWidth = fullWidth - shift,
            ),
        )
        layout(
            width = fullWidth,
            height = placeable.height,
        ) {
            placeable.place(
                x = shift,
                y = 0,
            )
        }
    }

@Composable
private fun Grip(
    modifier: Modifier,
    active: Boolean,
    resizing: Boolean,
) {
    val colors = SchedulerTheme.colors
    val alpha = when {
        active -> 1f
        resizing -> 0.55f
        else -> 0.7f
    }
    Box(
        modifier = modifier
            .width(width = 4.dp)
            .height(height = 18.dp)
            .alpha(alpha = alpha)
            .background(
                color = colors.onSolid,
                shape = RoundedCornerShape(size = 2.dp),
            ),
    )
}

/** Dashed outline left at the origin while a bar is lifted. */
@Composable
fun GhostBar(
    hue: TaskHue,
    modifier: Modifier,
) {
    val solid = SchedulerTheme.colors.hue(hue = hue).solid
    Box(
        modifier = modifier
            .fillMaxHeight()
            .alpha(alpha = 0.6f)
            .dashedBorder(
                color = solid,
                width = 1.5.dp,
                radius = 8.dp,
            ),
    )
}
