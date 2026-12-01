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

/**
 * The time axis. Drawn on a Canvas for the visible units only, reading [TimelineState.scrollX] in
 * the draw phase, so scrolling just redraws it. Labels sit on top, ticks and time pills below.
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
    modifier: Modifier = Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val scale = state.scale
    // Formatting a label allocates; the set of labels per scale is small, so cache by unit index.
    val labels = remember(scale, zone) { HashMap<Long, String>() }

    Box(modifier.fillMaxWidth().height(AxisHeight)) {
    Canvas(
        Modifier
            .matchParentSize()
            .semantics { contentDescription = "Time axis, ${scale.label.lowercase()} scale" },
    ) {
        val unitPx = state.unitPx
        val scrollX = state.scrollX
        val unitDp = unitPx / density
        val line = 1.dp.toPx()
        val h = size.height

        drawRect(colors.surface)

        val session = drag()
        // While moving, drawing or editing a draft, both edges are marked on the axis.
        val marked = when {
            session != null && (session.mode == DragMode.Move || session.mode == DragMode.Draw) -> session.preview
            session == null -> draft()
            else -> null
        }
        if (marked != null) {
            val x1 = state.timeToX(marked.start) - scrollX
            val x2 = state.timeToX(marked.end) - scrollX
            drawRect(colors.accentSoft, Offset(x1, 0f), Size(x2 - x1, h))
        }

        val stride = AxisMath.labelStride(unitDp)
        val subs = AxisMath.minorSubdivisions(scale, unitDp)
        for (k in AxisMath.visibleUnits(scrollX, size.width, unitPx, state.unitCount)) {
            val x = k * unitPx - scrollX
            drawRect(colors.line, Offset(x, 0f), Size(line, h))
            for (j in 1 until subs) {
                val tickH = if (subs % 2 == 0 && j == subs / 2) 8.dp.toPx() else 4.dp.toPx()
                drawRect(colors.line, Offset(x + j * unitPx / subs, h - tickH), Size(line, tickH))
            }
            if (k % stride == 0L) {
                val label = labels.getOrPut(k) {
                    TimeFormat.axisLabel(scale, state.range.start + scale.unit * k.toDouble(), zone)
                }
                // Labels near the right edge would otherwise wrap into the remaining width; let them clip.
                drawText(
                    measurer, label, Offset(x + 6.dp.toPx(), 8.dp.toPx()), type.time.copy(color = colors.ink2),
                    overflow = TextOverflow.Visible, softWrap = false, maxLines = 1,
                )
            }
        }
        drawRect(colors.line, Offset(0f, h - line), Size(size.width, line))

        val edges = session?.preview ?: draft()
        if (edges != null) {
            val p = edges
            val startKind = if (session?.mode == DragMode.ResizeEnd) PillKind.Anchored else PillKind.Active
            val endKind = if (session?.mode == DragMode.ResizeStart) PillKind.Anchored else PillKind.Active
            drawPill(measurer, state.timeToX(p.start) - scrollX, TimeFormat.pillLabel(scale, p.start, zone), type.timeStrong, colors, startKind)
            drawPill(measurer, state.timeToX(p.end) - scrollX, TimeFormat.pillLabel(scale, p.end, zone), type.timeStrong, colors, endKind)
        }
    }
    // The now pill is a composable, not drawn here: when docked it is a real button with a shadow.
    if (drag() == null && draft() == null) NowPill(state, now, zone, nowSide, onJumpToNow)
    }
}

private enum class PillKind { Active, Anchored }

/** A 20 dp time pill centered on [centerX] in the lower tier of the header. */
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
    val layout = measurer.measure(text, style.copy(color = fg))
    val pillH = 20.dp.toPx()
    val pillW = layout.size.width + 14.dp.toPx()
    val left = (centerX - pillW / 2f).coerceIn(2.dp.toPx(), size.width - pillW - 2.dp.toPx())
    val top = 27.dp.toPx()
    val radius = CornerRadius(pillH / 2f)
    drawRoundRect(bg, Offset(left, top), Size(pillW, pillH), radius)
    if (kind == PillKind.Anchored) {
        val stroke = 1.dp.toPx()
        drawRoundRect(
            colors.accent,
            Offset(left + stroke / 2, top + stroke / 2),
            Size(pillW - stroke, pillH - stroke),
            radius,
            style = Stroke(stroke),
        )
    }
    drawText(layout, topLeft = Offset(left + (pillW - layout.size.width) / 2f, top + (pillH - layout.size.height) / 2f))
}
