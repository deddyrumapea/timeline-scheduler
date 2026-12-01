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

/** Visual state of a bar, one per state card on the Task bar board. */
enum class BarState { Rest, Pressed, Selected, Moving, Resizing, Draft }

private val BarShape = RoundedCornerShape(8.dp)
private val CompactWidth = 64.dp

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
    modifier: Modifier = Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val hueColors = colors.hue(hue)
    val solid = state == BarState.Selected || state == BarState.Moving || state == BarState.Resizing
    val compact = width < CompactWidth
    val grips = (state == BarState.Selected || state == BarState.Resizing) && !compact

    val lift by animateFloatAsState(
        targetValue = when (state) {
            BarState.Moving -> 1.03f
            BarState.Pressed -> 0.98f
            else -> 1f
        },
        animationSpec = tween(if (state == BarState.Moving) 120 else 180),
    )
    val dimAlpha by animateFloatAsState(if (dimmed) 0.45f else 1f, tween(150))

    Box(modifier.alpha(dimAlpha)) {
        val bg = if (solid) hueColors.solid else hueColors.bg
        val fg = if (solid) colors.onSolid else hueColors.fg
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = lift
                    scaleY = lift
                    translationY = if (state == BarState.Moving) -4.dp.toPx() else 0f
                }
                .then(
                    when (state) {
                        BarState.Moving -> Modifier.elevation(Elevation.Drag, BarShape)
                        BarState.Selected, BarState.Resizing -> Modifier.elevation(Elevation.Floating, BarShape)
                        else -> Modifier
                    },
                )
                .background(bg, BarShape)
                .then(if (state == BarState.Draft) Modifier.dashedBorder(hueColors.solid, 1.5.dp, 8.dp) else Modifier)
                .then(if (state == BarState.Pressed) Modifier.border(2.dp, hueColors.solid, BarShape) else Modifier),
        ) {
            if (!compact) {
                val pad = if (grips) 18.dp else 10.dp
                Column(
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = pad)
                        // Clipped state: while the bar's start is scrolled off, the label shifts to the
                        // visible edge and narrows to the visible part. Done in layout, so scrolling
                        // relayouts this label without recomposing the bar.
                        .layout { measurable, constraints ->
                            val full = constraints.maxWidth
                            val keep = minOf(full, 48.dp.roundToPx())
                            val shift = visibleLeft().coerceIn(0, full - keep)
                            val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = full - shift))
                            layout(full, placeable.height) { placeable.place(shift, 0) }
                        },
                ) {
                    // A draft without a title yet shows a placeholder, softer than a real title.
                    BasicText(
                        title.ifBlank { "Untitled" },
                        style = type.barTitle.copy(color = if (title.isBlank()) fg.copy(alpha = 0.6f) else fg),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showRange) {
                        BasicText(range, style = type.time.copy(color = fg), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (grips) {
                Grip(Modifier.align(Alignment.CenterStart).padding(start = 6.dp), active = activeEdge == DragMode.ResizeStart, resizing = state == BarState.Resizing)
                Grip(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp), active = activeEdge == DragMode.ResizeEnd, resizing = state == BarState.Resizing)
            }
        }
        if (compact) {
            // Compact state: too narrow for text, so the label sits 8 dp after the bar in ink colors.
            Column(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = width + 8.dp)
                    .wrapContentWidth(Alignment.Start, unbounded = true),
            ) {
                BasicText(title.ifBlank { "Untitled" }, style = type.barTitle.copy(color = if (title.isBlank()) colors.ink3 else colors.ink), maxLines = 1, softWrap = false)
                if (showRange) BasicText(range, style = type.time.copy(color = colors.ink3), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun Grip(modifier: Modifier, active: Boolean, resizing: Boolean) {
    val colors = SchedulerTheme.colors
    val alpha = when {
        active -> 1f
        resizing -> 0.55f
        else -> 0.7f
    }
    Box(
        modifier
            .width(4.dp)
            .height(18.dp)
            .alpha(alpha)
            .background(colors.onSolid, RoundedCornerShape(2.dp)),
    )
}

/** Dashed outline left at the origin while a bar is lifted. */
@Composable
fun GhostBar(hue: TaskHue, modifier: Modifier = Modifier) {
    val solid = SchedulerTheme.colors.hue(hue).solid
    Box(modifier.fillMaxHeight().alpha(0.6f).dashedBorder(solid, 1.5.dp, 8.dp))
}
