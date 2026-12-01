package com.deddyrumapea.scheduler.presentation.ui.timeline

import com.deddyrumapea.scheduler.presentation.ui.rememberLastNonNull
import com.deddyrumapea.scheduler.presentation.ui.rowHeight
import com.deddyrumapea.scheduler.presentation.ui.RangeLineMinRowHeight
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.state.DeletedTask
import com.deddyrumapea.scheduler.presentation.format.TimeFormat
import com.deddyrumapea.scheduler.domain.timeline.TimeMath
import com.deddyrumapea.scheduler.presentation.ui.theme.Elevation
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.ui.theme.elevation
import kotlinx.datetime.TimeZone
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val BarInset = 6.dp
private val GripTarget = 44.dp
private val EdgeZone = 48.dp
private val MaxAutoScrollSpeed = 900.dp // per second
private const val LongPressMillis = 300L
private val SnapSpring = spring<Float>(dampingRatio = 0.8f, stiffness = 600f)

/** What a person can do to tasks from the timeline. Grouped so the composables stay readable. */
class TaskActions(
    val onSelect: (String?) -> Unit,
    val onCommit: (Task) -> Unit,
    val onEdit: (String) -> Unit,
    val onDuplicate: (String) -> Unit,
    val onDelete: (String) -> Unit,
    val onCycleHue: (String) -> Unit,
    /** A bar drawn on empty grid: its snapped times and the row it was drawn in. */
    val onDrawn: (start: Instant, end: Instant, row: Int) -> Unit,
)

/**
 * The scheduler's timeline: a fixed axis header over a vertically scrolling stack of rows, both
 * driven by one horizontal offset in [state].
 *
 * Gestures, by layer:
 * - viewport: one finger pans with fling, two fingers pinch zoom around the focal point;
 * - empty grid: tap clears the selection, long press and drag draws a new task;
 * - bar: tap selects (and shows its toolbar), long press lifts it for a move;
 * - grips (selected bar only): drag resizes that edge.
 *
 * While the task sheet is open ([interactive] is false) the timeline still scrolls and zooms, but
 * bars and grid ignore touches, and [draft] is marked on the axis like a dragged bar.
 */
@Composable
fun Timeline(
    state: TimelineState,
    drag: DragController,
    tasks: List<Task>,
    config: TimelineConfig,
    selectedId: String?,
    now: Instant,
    zone: TimeZone,
    verticalScroll: ScrollState,
    bottomPadding: Dp,
    actions: TaskActions,
    draft: Task?,
    draftIsNew: Boolean,
    exiting: DeletedTask?,
    onPinchZoom: (Dp) -> Unit,
    onJumpToNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SchedulerTheme.colors
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val session = drag.session
    val currentNow by rememberUpdatedState(now)
    val select by rememberUpdatedState(actions.onSelect)
    val drawn by rememberUpdatedState(actions.onDrawn)
    val currentDraft by rememberUpdatedState(draft)
    val interactive = draft == null

    EdgeAutoScroll(state, drag)

    // Which side now is on. Derived, so plain scrolling only recomposes when now crosses an edge.
    val nowSide by remember(state) {
        derivedStateOf {
            val x = state.timeToX(currentNow) - state.scrollX
            when {
                state.viewportWidth <= 0f -> NowSide.OnScreen
                x < 0f -> NowSide.Behind
                x > state.viewportWidth -> NowSide.Ahead
                else -> NowSide.OnScreen
            }
        }
    }

    val baseConfig = LocalViewConfiguration.current
    val viewConfig = remember(baseConfig) {
        object : ViewConfiguration by baseConfig {
            override val longPressTimeoutMillis: Long get() = LongPressMillis
        }
    }

    CompositionLocalProvider(LocalViewConfiguration provides viewConfig) {
        Column(modifier.background(colors.surface)) {
            TimeAxisHeader(state, { currentNow }, zone, { drag.session }, nowSide, onJumpToNow, { currentDraft })

            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .onSizeChanged {
                        state.onViewportWidth(it.width.toFloat(), currentNow)
                        state.viewportHeight = it.height.toFloat()
                    }
                    .pinchToZoom(enabled = session == null) { zoom, focalX ->
                        state.setGeometry(state.scale, state.unitWidth * zoom, focalX)
                        onPinchZoom(state.unitWidth)
                    }
                    .scrollable(
                        state = state.scrollableState,
                        orientation = Orientation.Horizontal,
                        enabled = session == null,
                        reverseDirection = true,
                    ),
            ) {
                val rowH = config.rowHeight
                val contentH = max(rowH * tasks.size + bottomPadding, maxHeight)
                val showRange = rowH >= TimelineConfig.RangeLineMinRowHeight && density.fontScale < 1.3f

                // Virtualization: only bars near the viewport are composed. The window moves in
                // viewport-sized chunks, so plain scrolling recomposes once per screen, not per frame.
                val chunk by remember(state) {
                    derivedStateOf {
                        val w = state.viewportWidth
                        if (w <= 0f) 0 else floor(state.scrollX / w).toInt()
                    }
                }
                val w = state.viewportWidth
                val lo = (chunk - 1) * w
                val hi = (chunk + 2) * w
                val visible = tasks.withIndex().filter { (_, t) ->
                    drag.isDragging(t.id) || t.id == draft?.id ||
                        (state.timeToX(t.end) >= lo && state.timeToX(t.start) <= hi)
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(verticalScroll, enabled = session == null),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(contentH)
                            // Tap on empty grid clears the selection. Bars consume their own taps first.
                            .then(if (interactive) Modifier.pointerInput(Unit) { detectTapGestures { select(null) } } else Modifier)
                            // Long press on empty grid, then drag, draws a new task in that row.
                            .then(
                                if (interactive) {
                                    Modifier.drawToCreate(
                                        onStart = { x, y ->
                                            val rowPx = with(density) { rowH.toPx() }
                                            val row = (y / rowPx).toInt().coerceAtLeast(0)
                                            val step = config.snap ?: TimeMath.FreeStep
                                            val anchor = TimeMath.snap(state.timeAtViewport(x), config.snap, state.range.start)
                                                .coerceIn(state.range.start, state.range.end - step)
                                            val seed = Task("drawing", "", anchor, anchor + step, TaskHue.Indigo)
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            drag.start(DragMode.Draw, seed, x, row)
                                        },
                                        onDrag = { dx -> drag.dragBy(dx) },
                                        onEnd = {
                                            drag.end()?.let { drawn(it.preview.start, it.preview.end, it.row) }
                                        },
                                        onCancel = { drag.cancel() },
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .drawBehind {
                                val unitPx = state.unitPx
                                val scrollX = state.scrollX
                                val rowPx = rowH.toPx()
                                val line = 1.dp.toPx()
                                val s = drag.session
                                val highlightRow = when {
                                    s?.mode == DragMode.Move -> tasks.indexOfFirst { it.id == s.original.id }
                                    s?.mode == DragMode.Draw -> s.row
                                    s == null && draftIsNew && currentDraft != null -> tasks.indexOfFirst { it.id == currentDraft?.id }
                                    else -> -1
                                }
                                if (highlightRow >= 0) {
                                    drawRect(colors.accentSoft.copy(alpha = 0.5f), Offset(0f, highlightRow * rowPx), Size(size.width, rowPx))
                                }
                                for (k in AxisMath.visibleUnits(scrollX, size.width, unitPx, state.unitCount)) {
                                    drawRect(colors.lineSoft, Offset(k * unitPx - scrollX, 0f), Size(line, size.height))
                                }
                                for (i in 1..tasks.size) {
                                    drawRect(colors.lineSoft, Offset(0f, i * rowPx - line), Size(size.width, line))
                                }
                            },
                    ) {
                        visible.forEach { (row, task) ->
                            key(task.id) {
                                TimelineItem(
                                    task = task,
                                    row = row,
                                    state = state,
                                    drag = drag,
                                    config = config,
                                    selected = task.id == selectedId,
                                    isPast = task.end <= now,
                                    showRange = showRange,
                                    zone = zone,
                                    actions = actions,
                                    interactive = interactive,
                                    isDraft = draftIsNew && task.id == draft?.id,
                                    dimForDraft = draftIsNew && draft != null && task.id != draft.id,
                                    onHaptic = { haptics.performHapticFeedback(it) },
                                )
                            }
                        }
                        drag.session?.takeIf { it.mode == DragMode.Draw }?.let { DrawPreview(it, state, rowH, zone) }
                        exiting?.let { key(it.task.id, it.index) { ExitingBar(it, state, rowH) } }
                        NowLine(state) { currentNow }
                        SnapGuides(state, drag) { currentDraft?.takeIf { draftIsNew } }
                    }
                }
            }
        }
    }
}

@Composable
private fun NowLine(state: TimelineState, now: () -> Instant) {
    val color = SchedulerTheme.colors.now
    Spacer(
        Modifier
            .fillMaxSize()
            .zIndex(1f)
            .drawBehind {
                val x = state.timeToX(now()) - state.scrollX
                val w = 2.dp.toPx()
                when {
                    // Edge hint: while now is off screen its line rests on that edge, faded.
                    x < 0f -> drawRect(color.copy(alpha = 0.35f), Offset(0f, 0f), Size(w, size.height))
                    x > size.width -> drawRect(color.copy(alpha = 0.35f), Offset(size.width - w, 0f), Size(w, size.height))
                    else -> drawRect(color, Offset(x - w / 2, 0f), Size(w, size.height))
                }
            },
    )
}

/** Dashed accent guides at the snapped edges while dragging. Fade in fast, out slower. */
@Composable
private fun SnapGuides(state: TimelineState, drag: DragController, draft: () -> Task?) {
    val accent = SchedulerTheme.colors.accent
    val session = drag.session
    val last = rememberLastNonNull(session)
    val active = session != null || draft() != null
    val alpha by animateFloatAsState(if (active) 1f else 0f, tween(if (active) 90 else 150))
    Spacer(
        Modifier
            .fillMaxSize()
            .zIndex(1.5f)
            .drawBehind {
                if (alpha == 0f) return@drawBehind
                val w = 2.dp.toPx()
                val effect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                val d = draft()
                val s = last
                val edges = when {
                    drag.session == null && d != null -> listOf(d.start, d.end)
                    s == null -> emptyList()
                    s.mode == DragMode.ResizeStart -> listOf(s.preview.start)
                    s.mode == DragMode.ResizeEnd -> listOf(s.preview.end)
                    else -> listOf(s.preview.start, s.preview.end)
                }
                edges.forEach { t ->
                    val x = state.timeToX(t) - state.scrollX
                    drawLine(accent.copy(alpha = alpha), Offset(x, 0f), Offset(x, size.height), w, pathEffect = effect)
                }
            },
    )
}

/**
 * While a drag is active, scrolls when the finger sits in the 48 dp zone at either edge. Speed
 * ramps with depth into the zone up to 900 dp/s. Scrolled distance is fed back to the drag so the
 * bar stays under the finger.
 */
@Composable
private fun EdgeAutoScroll(state: TimelineState, drag: DragController) {
    val density = LocalDensity.current
    val session = drag.session
    LaunchedEffect(session) {
        if (session == null) return@LaunchedEffect
        val zone = with(density) { EdgeZone.toPx() }
        val maxSpeed = with(density) { MaxAutoScrollSpeed.toPx() }
        var last = 0L
        while (true) {
            withFrameNanos { frame ->
                if (last != 0L && session.fingerDx != 0f) {
                    val dt = (frame - last) / 1_000_000_000f
                    val x = session.pointerViewportX
                    val width = state.viewportWidth
                    val depth = when {
                        x < zone -> -(zone - x) / zone
                        x > width - zone -> (x - (width - zone)) / zone
                        else -> 0f
                    }.coerceIn(-1f, 1f)
                    if (depth != 0f) {
                        val moved = state.scrollBy(depth * maxSpeed * dt)
                        if (moved != 0f) drag.autoScrolled(moved)
                    }
                }
                last = frame
            }
        }
    }
}

/**
 * One task: its bar, and while relevant its grips, origin ghost and drag readout. All of them are
 * siblings in the content box so `zIndex` can stack the lifted bar above the now line.
 */
@Composable
private fun TimelineItem(
    task: Task,
    row: Int,
    state: TimelineState,
    drag: DragController,
    config: TimelineConfig,
    selected: Boolean,
    isPast: Boolean,
    showRange: Boolean,
    zone: TimeZone,
    actions: TaskActions,
    interactive: Boolean,
    isDraft: Boolean,
    dimForDraft: Boolean,
    onHaptic: (HapticFeedbackType) -> Unit,
) {
    val density = LocalDensity.current
    val session = drag.session?.takeIf { it.original.id == task.id }
    val dragging = session != null
    val target = session?.preview ?: task

    // Edges animate in minutes from the range start (small floats, no precision loss). The snap
    // spring makes the bar hop between grid steps; with snap off it tracks the finger directly.
    val spec = if (dragging && config.snap == null) SnapSpec() else SnapSpring
    val startMin by animateFloatAsState(minutesFrom(state, target.start), spec)
    val endMin by animateFloatAsState(minutesFrom(state, target.end), spec)

    val pxPerMin = (state.pxPerMs * 60_000).toFloat()
    val gap = with(density) { 1.dp.toPx() }
    val leftX = startMin * pxPerMin + gap
    val widthPx = (endMin * pxPerMin - leftX - gap).coerceAtLeast(with(density) { 3.dp.toPx() })
    val width = with(density) { widthPx.toDp() }
    val barH = config.rowHeight - BarInset * 2
    // Rows spring into place, so deleting, undoing and inserting close and open gaps smoothly.
    val rowY by animateFloatAsState(with(density) { (config.rowHeight * row).toPx() }, SnapSpring)
    val topPx = (rowY + with(density) { BarInset.toPx() }).roundToInt()

    var pressed by remember { mutableStateOf(false) }
    val barState = when {
        isDraft -> BarState.Draft
        session?.mode == DragMode.Move -> BarState.Moving
        session != null -> BarState.Resizing
        selected -> BarState.Selected
        pressed -> BarState.Pressed
        else -> BarState.Rest
    }

    val currentTask by rememberUpdatedState(task)
    val commit by rememberUpdatedState(actions.onCommit)
    val selectTask by rememberUpdatedState(actions.onSelect)
    val range = TimeFormat.range(target.start, target.end, zone)
    val step = config.snap ?: 15.minutes

    // Ghost at the origin while moving.
    if (session?.mode == DragMode.Move) {
        val gx = state.timeToX(session.original.start) + gap
        val gw = with(density) { (state.timeToX(session.original.end) - gx - gap).toDp() }
        GhostBar(
            hue = task.hue,
            modifier = Modifier
                .zIndex(1.5f)
                .offset { IntOffset((gx - state.scrollX).roundToInt(), topPx) }
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .size(gw, barH),
        )
    }

    TaskBar(
        title = task.title,
        range = range,
        hue = if (isPast && !dragging && !isDraft && !(selected && !interactive)) TaskHue.Slate else task.hue,
        width = width,
        state = barState,
        activeEdge = session?.mode,
        showRange = showRange,
        dimmed = (drag.session != null && !dragging) || dimForDraft,
        visibleLeft = { (state.scrollX - leftX).roundToInt() },
        modifier = Modifier
            .zIndex(if (dragging) 2f else if (selected) 0.5f else 0f)
            .offset { IntOffset((leftX - state.scrollX).roundToInt(), topPx) }
            .wrapContentSize(Alignment.TopStart, unbounded = true)
            .size(width, barH)
            .semantics {
                contentDescription = "${task.title}, $range"
                this.selected = selected
                onClick(label = "Select") { selectTask(task.id); true }
                customActions = listOf(
                    CustomAccessibilityAction("Move earlier") { commit(TimeMath.move(task, -step, config.snap, state.range)); true },
                    CustomAccessibilityAction("Move later") { commit(TimeMath.move(task, step, config.snap, state.range)); true },
                    CustomAccessibilityAction("Extend") { commit(TimeMath.resizeEnd(task, step, config.snap, state.range).task); true },
                    CustomAccessibilityAction("Shorten") { commit(TimeMath.resizeEnd(task, -step, config.snap, state.range).task); true },
                    CustomAccessibilityAction("Edit") { actions.onEdit(task.id); true },
                    CustomAccessibilityAction("Duplicate") { actions.onDuplicate(task.id); true },
                    CustomAccessibilityAction("Delete") { actions.onDelete(task.id); true },
                )
            }
            // No bar gestures while the sheet is open; the timeline only scrolls then.
            .then(
                if (!interactive) {
                    Modifier
                } else {
                    Modifier
                        .pointerInput(task.id) {
                            detectTapGestures(
                                onPress = {
                                    pressed = true
                                    tryAwaitRelease()
                                    pressed = false
                                },
                                onTap = { selectTask(currentTask.id) },
                            )
                        }
                        .pointerInput(task.id, "move") {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { offset ->
                                    pressed = false
                                    onHaptic(HapticFeedbackType.LongPress)
                                    selectTask(currentTask.id)
                                    val left = state.timeToX(currentTask.start) - state.scrollX
                                    drag.start(DragMode.Move, currentTask, left + offset.x)
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    drag.dragBy(amount.x)
                                },
                                // Confirm only a drop that changed something. A drag cancelled by back
                                // ends here too, and must not feel like it landed.
                                onDragEnd = {
                                    drag.finish()?.let {
                                        commit(it)
                                        onHaptic(HapticFeedbackType.Confirm)
                                    }
                                },
                                onDragCancel = { drag.cancel() },
                            )
                        }
                },
            ),
    )

    val showGrips = selected && interactive && (session == null || session.mode != DragMode.Move)
    if (showGrips) {
        val inside = min(with(density) { (GripTarget / 2).toPx() }, widthPx * 0.3f)
        val targetPx = with(density) { GripTarget.toPx() }
        listOf(DragMode.ResizeStart, DragMode.ResizeEnd).forEach { edge ->
            key(edge) {
                val edgeX = if (edge == DragMode.ResizeStart) leftX else leftX + widthPx
                // The 44 dp target straddles the edge, reaching at least 12 dp outside the bar.
                val handleLeft = if (edge == DragMode.ResizeStart) edgeX - (targetPx - inside) else edgeX - inside
                val edgeInHandle = edgeX - handleLeft
                val active = session?.mode == edge
                val halo = SchedulerTheme.colors
                Box(
                    Modifier
                        .zIndex(3f)
                        .offset { IntOffset((handleLeft - state.scrollX).roundToInt(), topPx) }
                        .size(GripTarget, barH)
                        .semantics { contentDescription = if (edge == DragMode.ResizeStart) "Resize start" else "Resize end" }
                        .drawBehind {
                            if (active) {
                                val r = (GripTarget / 2).toPx()
                                val c = Offset(edgeInHandle, size.height / 2)
                                drawCircle(halo.accentSoft.copy(alpha = 0.55f), r, c)
                                drawCircle(halo.accent.copy(alpha = 0.55f), r, c, style = Stroke(2.dp.toPx()))
                            }
                        }
                        .pointerInput(task.id, edge) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    onHaptic(HapticFeedbackType.GestureThresholdActivate)
                                    val handleViewportLeft = (if (edge == DragMode.ResizeStart) state.timeToX(currentTask.start) - (targetPx - inside)
                                    else state.timeToX(currentTask.end) - inside) - state.scrollX
                                    drag.start(edge, currentTask, handleViewportLeft + offset.x)
                                },
                                // Confirm only a drop that changed something. A drag cancelled by back
                                // ends here too, and must not feel like it landed.
                                onDragEnd = {
                                    drag.finish()?.let {
                                        commit(it)
                                        onHaptic(HapticFeedbackType.Confirm)
                                    }
                                },
                                onDragCancel = { drag.cancel() },
                                onHorizontalDrag = { change, dx ->
                                    change.consume()
                                    drag.dragBy(dx)
                                },
                            )
                        },
                )
            }
        }
    }

    if (selected && interactive && drag.session == null) {
        SelectionToolbar(
            hue = task.hue,
            centerX = { leftX + widthPx / 2 - state.scrollX },
            viewportWidth = { state.viewportWidth },
            barTop = topPx,
            barHeightPx = with(density) { barH.roundToPx() },
            onEdit = { actions.onEdit(task.id) },
            onDuplicate = { actions.onDuplicate(task.id) },
            onDelete = { actions.onDelete(task.id) },
            onCycleHue = { actions.onCycleHue(task.id) },
        )
    }

    if (session != null) {
        DragReadout(
            session = session,
            centerX = { leftX + widthPx / 2 - state.scrollX },
            viewportWidth = { state.viewportWidth },
            barTop = topPx,
            barHeightPx = with(density) { barH.roundToPx() },
        )
    }
}

private fun minutesFrom(state: TimelineState, t: Instant): Float =
    ((t - state.range.start).inWholeMilliseconds / 60_000.0).toFloat()

/**
 * The bubble 16 dp above the dragged bar, clear of the finger. Shows the new value first, then the
 * change: "-1h 15m | 2h 30m long" for a move, "3h 15m | 45m longer" for a resize.
 */
@Composable
private fun DragReadout(
    session: DragSession,
    centerX: () -> Float,
    viewportWidth: () -> Float,
    barTop: Int,
    barHeightPx: Int,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val p = session.preview
    val o = session.original
    val (primary, secondary) = when (session.mode) {
        DragMode.Move -> TimeFormat.signedDuration(p.start - o.start) to "${TimeFormat.duration(p.duration)} long"
        else -> {
            val change = p.duration - o.duration
            TimeFormat.duration(p.duration) to when {
                change.isPositive() -> "${TimeFormat.duration(change)} longer"
                change.isNegative() -> "${TimeFormat.duration(change)} shorter"
                else -> "No change"
            }
        }
    }
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .zIndex(4f)
            .layout { measurable, constraints ->
                val placeable = measurable.measure(Constraints())
                layout(constraints.minWidth, constraints.minHeight) {
                    val margin = 8.dp.roundToPx()
                    val x = (centerX() - placeable.width / 2f).roundToInt()
                        .coerceIn(margin, (viewportWidth() - placeable.width - margin).roundToInt().coerceAtLeast(margin))
                    val above = barTop - 16.dp.roundToPx() - placeable.height
                    val y = if (above >= 0) above else barTop + barHeightPx + 16.dp.roundToPx()
                    placeable.place(x, y)
                }
            }
            .elevation(Elevation.Floating, shape)
            .background(colors.ink, shape)
            .height(32.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(primary, style = type.value.copy(fontSize = 12.sp, color = colors.surface))
        Spacer(Modifier.padding(horizontal = 8.dp).width(1.dp).height(14.dp).background(colors.ink3))
        BasicText(secondary, style = type.caption.copy(color = colors.surface))
    }
}
