package com.deddyrumapea.scheduler.presentation.ui.timeline

import androidx.compose.runtime.getValue
import com.deddyrumapea.scheduler.presentation.state.DragSession
import com.deddyrumapea.scheduler.presentation.state.DragMode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.presentation.format.TimeFormat
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerColors
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

val AxisHeight = 52.dp

private val PillHeight = 20.dp
private val PillTop = 27.dp
private val PillHorizontalPadding = 14.dp
private val PillEdgeMargin = 2.dp
private val MidTickHeight = 8.dp
private val MinorTickHeight = 4.dp

/**
 * The time axis. Drawn on a Canvas for the visible units only, reading [TimelineState.scrollX] in
 * the draw phase, so scrolling just redraws it.
 */
@Composable
fun TimeAxisHeader(
    state: TimelineState,
    now: () -> Instant,
    zone: TimeZone,
    drag: () -> DragSession?,
    nowSide: NowSide,
    onJumpToNow: () -> Unit,
    draft: () -> Task?,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val scale = state.scale
    // Formatting a label allocates; the set of labels per scale is small, so cache by unit index.
    val labels = remember(
        key1 = scale,
        key2 = zone,
    ) { HashMap<Long, String>() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height = AxisHeight),
    ) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .semantics { contentDescription = "Time axis, ${scale.label.lowercase()} scale" },
        ) {
            val unitPx = state.unitPx
            val scrollX = state.scrollX
            val unitDp = unitPx / density
            val lineWidth = 1.dp.toPx()
            val headerHeight = size.height

            drawRect(color = colors.surface)

            val session = drag()
            val markedSpan = when {
                session != null && (session.mode == DragMode.Move || session.mode == DragMode.Draw) -> session.preview
                session == null -> draft()
                else -> null
            }
            if (markedSpan != null) {
                val x1 = state.timeToX(time = markedSpan.start) - scrollX
                val x2 = state.timeToX(time = markedSpan.end) - scrollX
                drawRect(
                    color = colors.accentSoft,
                    topLeft = Offset(
                        x = x1,
                        y = 0f,
                    ),
                    size = Size(
                        width = x2 - x1,
                        height = headerHeight,
                    ),
                )
            }

            val labelStride = AxisMath.labelStride(unitWidthDp = unitDp)
            val minorTicks = AxisMath.minorSubdivisions(
                scale = scale,
                unitWidthDp = unitDp,
            )
            val visibleUnits = AxisMath.visibleUnits(
                scrollX = scrollX,
                viewportWidth = size.width,
                unitPx = unitPx,
                unitCount = state.unitCount,
            )
            for (unitIndex in visibleUnits) {
                val x = unitIndex * unitPx - scrollX
                drawRect(
                    color = colors.line,
                    topLeft = Offset(
                        x = x,
                        y = 0f,
                    ),
                    size = Size(
                        width = lineWidth,
                        height = headerHeight,
                    ),
                )
                for (tick in 1 until minorTicks) {
                    val isMidpoint = minorTicks % 2 == 0 && tick == minorTicks / 2
                    val tickHeight = if (isMidpoint) MidTickHeight.toPx() else MinorTickHeight.toPx()
                    drawRect(
                        color = colors.line,
                        topLeft = Offset(
                            x = x + tick * unitPx / minorTicks,
                            y = headerHeight - tickHeight,
                        ),
                        size = Size(
                            width = lineWidth,
                            height = tickHeight,
                        ),
                    )
                }
                if (unitIndex % labelStride == 0L) {
                    val label = labels.getOrPut(unitIndex) {
                        TimeFormat.axisLabel(
                            scale = scale,
                            time = state.range.start + scale.unit * unitIndex.toDouble(),
                            zone = zone,
                        )
                    }
                    // Labels near the right edge would otherwise wrap into the remaining width; let them clip.
                    drawText(
                        textMeasurer = measurer,
                        text = label,
                        topLeft = Offset(
                            x = x + 6.dp.toPx(),
                            y = 8.dp.toPx(),
                        ),
                        style = type.time.copy(color = colors.ink2),
                        overflow = TextOverflow.Visible,
                        softWrap = false,
                        maxLines = 1,
                    )
                }
            }
            drawRect(
                color = colors.line,
                topLeft = Offset(
                    x = 0f,
                    y = headerHeight - lineWidth,
                ),
                size = Size(
                    width = size.width,
                    height = lineWidth,
                ),
            )

            val edges = session?.preview ?: draft()
            if (edges != null) {
                val startKind = if (session?.mode == DragMode.ResizeEnd) PillKind.Anchored else PillKind.Active
                val endKind = if (session?.mode == DragMode.ResizeStart) PillKind.Anchored else PillKind.Active
                drawPill(
                    measurer = measurer,
                    centerX = state.timeToX(time = edges.start) - scrollX,
                    text = TimeFormat.pillLabel(
                        scale = scale,
                        time = edges.start,
                        zone = zone,
                    ),
                    style = type.timeStrong,
                    colors = colors,
                    kind = startKind,
                )
                drawPill(
                    measurer = measurer,
                    centerX = state.timeToX(time = edges.end) - scrollX,
                    text = TimeFormat.pillLabel(
                        scale = scale,
                        time = edges.end,
                        zone = zone,
                    ),
                    style = type.timeStrong,
                    colors = colors,
                    kind = endKind,
                )
            }
        }
        // The now pill is a composable, not drawn here: when docked it is a real button with a shadow.
        if (drag() == null && draft() == null) {
            NowPill(
                state = state,
                now = now,
                zone = zone,
                side = nowSide,
                onJumpToNow = onJumpToNow,
            )
        }
    }
}

private enum class PillKind { Active, Anchored }

/** A time pill centered on [centerX] in the lower tier of the header. */
private fun DrawScope.drawPill(
    measurer: TextMeasurer,
    centerX: Float,
    text: String,
    style: TextStyle,
    colors: SchedulerColors,
    kind: PillKind,
) {
    val (bg: Color, fg: Color) = when (kind) {
        PillKind.Active -> colors.accent to colors.onAccent
        PillKind.Anchored -> colors.sunken to colors.accentInk
    }
    val layout = measurer.measure(
        text = text,
        style = style.copy(color = fg),
    )
    val pillHeight = PillHeight.toPx()
    val pillWidth = layout.size.width + PillHorizontalPadding.toPx()
    val left = (centerX - pillWidth / 2f).coerceIn(PillEdgeMargin.toPx(), size.width - pillWidth - PillEdgeMargin.toPx())
    val top = PillTop.toPx()
    val radius = CornerRadius(x = pillHeight / 2f)
    drawRoundRect(
        color = bg,
        topLeft = Offset(
            x = left,
            y = top,
        ),
        size = Size(
            width = pillWidth,
            height = pillHeight,
        ),
        cornerRadius = radius,
    )
    if (kind == PillKind.Anchored) {
        val stroke = 1.dp.toPx()
        drawRoundRect(
            color = colors.accent,
            topLeft = Offset(
                x = left + stroke / 2,
                y = top + stroke / 2,
            ),
            size = Size(
                width = pillWidth - stroke,
                height = pillHeight - stroke,
            ),
            cornerRadius = radius,
            style = Stroke(width = stroke),
        )
    }
    drawText(
        textLayoutResult = layout,
        topLeft = Offset(
            x = left + (pillWidth - layout.size.width) / 2f,
            y = top + (pillHeight - layout.size.height) / 2f,
        ),
    )
}
