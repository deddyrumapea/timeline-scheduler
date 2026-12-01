package com.deddyrumapea.scheduler.presentation.ui.timeline

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.deddyrumapea.scheduler.presentation.state.Nudge
import com.deddyrumapea.scheduler.presentation.state.DragOutcome
import com.deddyrumapea.scheduler.presentation.state.DragSession
import com.deddyrumapea.scheduler.presentation.state.DragMode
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.deddyrumapea.scheduler.presentation.ui.theme.Elevation
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.ui.theme.elevation
import kotlinx.datetime.TimeZone
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.Instant

private val BarInset = 6.dp
private val BarGap = 1.dp
private val MinBarWidth = 3.dp
private val GripTarget = 44.dp
private val EdgeZone = 48.dp
private val MaxAutoScrollSpeedPerSecond = 900.dp
private val GridLineWidth = 1.dp
private val NowLineWidth = 2.dp
private val SnapGuideWidth = 2.dp
private val SnapGuideDash = 6.dp
private val SnapGuideGap = 4.dp
private val ReadoutBarGap = 16.dp
private val ReadoutEdgeMargin = 8.dp
private const val LongPressMillis = 300L
private const val RangeLineMaxFontScale = 1.3f
private const val OffScreenNowLineAlpha = 0.35f
private const val SnapGuideFadeInMillis = 90
private const val SnapGuideFadeOutMillis = 150
private const val NanosPerSecond = 1_000_000_000f
private const val MillisPerMinute = 60_000
private val SnapSpring = spring<Float>(
    dampingRatio = 0.8f,
    stiffness = 600f,
)

/** What a person can do to tasks from the timeline. Grouped so the composables stay readable. */
class TaskActions(
    val onSelect: (String?) -> Unit,
    val onEdit: (String) -> Unit,
    val onDuplicate: (String) -> Unit,
    val onDelete: (String) -> Unit,
    val onCycleHue: (String) -> Unit,
    val onNudge: (String, Nudge) -> Unit,
    /** Long press on a bar or a grip. */
    val onStartDrag: (DragMode, Task, downViewportX: Float) -> Unit,
    /** Long press on empty grid: the time and row under the finger. */
    val onStartDraw: (at: Instant, row: Int, downViewportX: Float) -> Unit,
    val onDragBy: (dxPx: Float) -> Unit,
    val onAutoScrolled: (dxPx: Float) -> Unit,
    val onEndDrag: () -> DragOutcome,
    val onCancelDrag: () -> Unit,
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
    session: DragSession?,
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
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val currentSession by rememberUpdatedState(newValue = session)
    val currentNow by rememberUpdatedState(newValue = now)
    val select by rememberUpdatedState(newValue = actions.onSelect)
    val currentActions by rememberUpdatedState(newValue = actions)
    val currentDraft by rememberUpdatedState(newValue = draft)
    val interactive = draft == null

    EdgeAutoScroll(
        state = state,
        dragging = session != null,
        session = { currentSession },
        onAutoScrolled = { currentActions.onAutoScrolled(it) },
    )

    // Derived, so plain scrolling only recomposes when now crosses an edge.
    val nowSide by remember(key1 = state) {
        derivedStateOf {
            val nowX = state.timeToX(time = currentNow) - state.scrollX
            when {
                state.viewportWidth <= 0f -> NowSide.OnScreen
                nowX < 0f -> NowSide.Behind
                nowX > state.viewportWidth -> NowSide.Ahead
                else -> NowSide.OnScreen
            }
        }
    }

    val baseConfig = LocalViewConfiguration.current
    val viewConfig = remember(key1 = baseConfig) {
        object : ViewConfiguration by baseConfig {
            override val longPressTimeoutMillis: Long get() = LongPressMillis
        }
    }

    CompositionLocalProvider(value = LocalViewConfiguration provides viewConfig) {
        Column(modifier = modifier.background(color = colors.surface)) {
            TimeAxisHeader(
                state = state,
                now = { currentNow },
                zone = zone,
                drag = { currentSession },
                nowSide = nowSide,
                onJumpToNow = onJumpToNow,
                draft = { currentDraft },
                modifier = Modifier,
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(weight = 1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .onSizeChanged {
                        state.onViewportWidth(
                            width = it.width.toFloat(),
                            now = currentNow,
                        )
                        state.viewportHeight = it.height.toFloat()
                    }
                    .pinchToZoom(enabled = session == null) { zoom, focalX ->
                        state.setGeometry(
                            scale = state.scale,
                            unitWidth = state.unitWidth * zoom,
                            focalX = focalX,
                        )
                        onPinchZoom(state.unitWidth)
                    }
                    .scrollable(
                        state = state.scrollableState,
                        orientation = Orientation.Horizontal,
                        enabled = session == null,
                        reverseDirection = true,
                    ),
            ) {
                val rowHeight = config.rowHeight
                val contentHeight = max(
                    rowHeight * tasks.size + bottomPadding,
                    maxHeight,
                )
                val showRange = rowHeight >= TimelineConfig.RangeLineMinRowHeight &&
                    density.fontScale < RangeLineMaxFontScale

                // Only bars near the viewport are composed. The window moves in viewport-sized
                // chunks, so plain scrolling recomposes once per screen, not per frame.
                val chunk by remember(key1 = state) {
                    derivedStateOf {
                        val viewportWidth = state.viewportWidth
                        if (viewportWidth <= 0f) 0 else floor(state.scrollX / viewportWidth).toInt()
                    }
                }
                val viewportWidth = state.viewportWidth
                val composeWindowStart = (chunk - 1) * viewportWidth
                val composeWindowEnd = (chunk + 2) * viewportWidth
                val visible = tasks.withIndex().filter { (_, task) ->
                    task.id == session?.original?.id || task.id == draft?.id ||
                        (state.timeToX(time = task.end) >= composeWindowStart && state.timeToX(time = task.start) <= composeWindowEnd)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(
                            state = verticalScroll,
                            enabled = session == null,
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(height = contentHeight)
                            // Bars consume their own taps first, so only taps on empty grid land here.
                            .then(
                                other = if (interactive) {
                                    Modifier.pointerInput(key1 = Unit) { detectTapGestures { select(null) } }
                                } else {
                                    Modifier
                                },
                            )
                            .then(
                                other = if (interactive) {
                                    Modifier.drawToCreate(
                                        onStart = { x, y ->
                                            val row = (y / with(density) { rowHeight.toPx() }).toInt().coerceAtLeast(0)
                                            haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.LongPress)
                                            currentActions.onStartDraw(
                                                state.timeAtViewport(viewportX = x),
                                                row,
                                                x,
                                            )
                                        },
                                        onDrag = { dx -> currentActions.onDragBy(dx) },
                                        onEnd = { currentActions.onEndDrag() },
                                        onCancel = { currentActions.onCancelDrag() },
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .drawBehind {
                                val unitPx = state.unitPx
                                val scrollX = state.scrollX
                                val rowPx = rowHeight.toPx()
                                val lineWidth = GridLineWidth.toPx()
                                val highlightRow = highlightedRow(
                                    tasks = tasks,
                                    session = currentSession,
                                    draft = currentDraft,
                                    draftIsNew = draftIsNew,
                                )
                                if (highlightRow >= 0) {
                                    drawRect(
                                        color = colors.accentSoft.copy(alpha = 0.5f),
                                        topLeft = Offset(
                                            x = 0f,
                                            y = highlightRow * rowPx,
                                        ),
                                        size = Size(
                                            width = size.width,
                                            height = rowPx,
                                        ),
                                    )
                                }
                                val visibleUnits = AxisMath.visibleUnits(
                                    scrollX = scrollX,
                                    viewportWidth = size.width,
                                    unitPx = unitPx,
                                    unitCount = state.unitCount,
                                )
                                for (unit in visibleUnits) {
                                    drawRect(
                                        color = colors.lineSoft,
                                        topLeft = Offset(
                                            x = unit * unitPx - scrollX,
                                            y = 0f,
                                        ),
                                        size = Size(
                                            width = lineWidth,
                                            height = size.height,
                                        ),
                                    )
                                }
                                for (row in 1..tasks.size) {
                                    drawRect(
                                        color = colors.lineSoft,
                                        topLeft = Offset(
                                            x = 0f,
                                            y = row * rowPx - lineWidth,
                                        ),
                                        size = Size(
                                            width = size.width,
                                            height = lineWidth,
                                        ),
                                    )
                                }
                            },
                    ) {
                        visible.forEach { (row, task) ->
                            key(task.id) {
                                TimelineItem(
                                    task = task,
                                    row = row,
                                    state = state,
                                    activeSession = session,
                                    config = config,
                                    selected = task.id == selectedId,
                                    isPast = task.end <= now,
                                    showRange = showRange,
                                    zone = zone,
                                    actions = actions,
                                    interactive = interactive,
                                    isDraft = draftIsNew && task.id == draft?.id,
                                    dimForDraft = draftIsNew && draft != null && task.id != draft.id,
                                    onHaptic = { haptics.performHapticFeedback(hapticFeedbackType = it) },
                                )
                            }
                        }
                        session?.takeIf { it.mode == DragMode.Draw }?.let {
                            DrawPreview(
                                session = it,
                                state = state,
                                rowHeight = rowHeight,
                                zone = zone,
                            )
                        }
                        exiting?.let {
                            key(
                                it.task.id,
                                it.index,
                            ) {
                                ExitingBar(
                                    deleted = it,
                                    state = state,
                                    rowHeight = rowHeight,
                                )
                            }
                        }
                        NowLine(state = state) { currentNow }
                        SnapGuides(
                            state = state,
                            session = session,
                            liveSession = { currentSession },
                        ) { currentDraft?.takeIf { draftIsNew } }
                    }
                }
            }
        }
    }
}

/** The row to tint while a bar is lifted, a task is drawn, or a new draft is being edited; -1 for none. */
private fun highlightedRow(
    tasks: List<Task>,
    session: DragSession?,
    draft: Task?,
    draftIsNew: Boolean,
): Int = when {
    session?.mode == DragMode.Move -> tasks.indexOfFirst { it.id == session.original.id }
    session?.mode == DragMode.Draw -> session.row
    session == null && draftIsNew && draft != null -> tasks.indexOfFirst { it.id == draft.id }
    else -> -1
}

@Composable
private fun NowLine(
    state: TimelineState,
    now: () -> Instant,
) {
    val color = SchedulerTheme.colors.now
    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(zIndex = 1f)
            .drawBehind {
                val nowX = state.timeToX(time = now()) - state.scrollX
                val lineWidth = NowLineWidth.toPx()
                val lineSize = Size(
                    width = lineWidth,
                    height = size.height,
                )
                when {
                    nowX < 0f -> drawRect(
                        color = color.copy(alpha = OffScreenNowLineAlpha),
                        topLeft = Offset(
                            x = 0f,
                            y = 0f,
                        ),
                        size = lineSize,
                    )
                    nowX > size.width -> drawRect(
                        color = color.copy(alpha = OffScreenNowLineAlpha),
                        topLeft = Offset(
                            x = size.width - lineWidth,
                            y = 0f,
                        ),
                        size = lineSize,
                    )
                    else -> drawRect(
                        color = color,
                        topLeft = Offset(
                            x = nowX - lineWidth / 2,
                            y = 0f,
                        ),
                        size = lineSize,
                    )
                }
            },
    )
}

/** Dashed accent guides at the snapped edges while dragging. */
@Composable
private fun SnapGuides(
    state: TimelineState,
    session: DragSession?,
    liveSession: () -> DragSession?,
    draft: () -> Task?,
) {
    val accent = SchedulerTheme.colors.accent
    val lastSession = rememberLastNonNull(value = session)
    val active = session != null || draft() != null
    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = if (active) SnapGuideFadeInMillis else SnapGuideFadeOutMillis),
    )
    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(zIndex = 1.5f)
            .drawBehind {
                if (alpha == 0f) return@drawBehind
                val lineWidth = SnapGuideWidth.toPx()
                val dashEffect = PathEffect.dashPathEffect(
                    intervals = floatArrayOf(
                        SnapGuideDash.toPx(),
                        SnapGuideGap.toPx(),
                    ),
                )
                val currentDraft = draft()
                val edges = when {
                    liveSession() == null && currentDraft != null -> listOf(
                        currentDraft.start,
                        currentDraft.end,
                    )
                    lastSession == null -> emptyList()
                    lastSession.mode == DragMode.ResizeStart -> listOf(lastSession.preview.start)
                    lastSession.mode == DragMode.ResizeEnd -> listOf(lastSession.preview.end)
                    else -> listOf(
                        lastSession.preview.start,
                        lastSession.preview.end,
                    )
                }
                edges.forEach { edge ->
                    val edgeX = state.timeToX(time = edge) - state.scrollX
                    drawLine(
                        color = accent.copy(alpha = alpha),
                        start = Offset(
                            x = edgeX,
                            y = 0f,
                        ),
                        end = Offset(
                            x = edgeX,
                            y = size.height,
                        ),
                        strokeWidth = lineWidth,
                        pathEffect = dashEffect,
                    )
                }
            },
    )
}

/**
 * While a drag is active, scrolls when the finger sits in the zone at either edge, faster the
 * deeper it is. Scrolled distance is fed back to the drag so the bar stays under the finger.
 */
@Composable
private fun EdgeAutoScroll(
    state: TimelineState,
    dragging: Boolean,
    session: () -> DragSession?,
    onAutoScrolled: (Float) -> Unit,
) {
    val density = LocalDensity.current
    // Keyed on whether a drag is running, not on the session value, which changes every move.
    LaunchedEffect(key1 = dragging) {
        if (!dragging) return@LaunchedEffect
        val zonePx = with(density) { EdgeZone.toPx() }
        val maxSpeedPx = with(density) { MaxAutoScrollSpeedPerSecond.toPx() }
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val liveSession = session()
                if (lastFrameNanos != 0L && liveSession != null && liveSession.fingerMoved) {
                    val elapsedSeconds = (frameNanos - lastFrameNanos) / NanosPerSecond
                    val pointerX = liveSession.pointerViewportX
                    val width = state.viewportWidth
                    val depth = when {
                        pointerX < zonePx -> -(zonePx - pointerX) / zonePx
                        pointerX > width - zonePx -> (pointerX - (width - zonePx)) / zonePx
                        else -> 0f
                    }.coerceIn(
                        -1f,
                        1f,
                    )
                    if (depth != 0f) {
                        val moved = state.scrollBy(delta = depth * maxSpeedPx * elapsedSeconds)
                        if (moved != 0f) onAutoScrolled(moved)
                    }
                }
                lastFrameNanos = frameNanos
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
    activeSession: DragSession?,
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
    val anyDrag = activeSession != null
    val session = activeSession?.takeIf { it.original.id == task.id }
    val dragging = session != null
    val target = session?.preview ?: task

    // Edges animate in minutes from the range start (small floats, no precision loss). The snap
    // spring makes the bar hop between grid steps; with snap off it tracks the finger directly.
    val spec = if (dragging && config.snap == null) SnapSpec() else SnapSpring
    val startMin by animateFloatAsState(
        targetValue = minutesFrom(
            state = state,
            time = target.start,
        ),
        animationSpec = spec,
    )
    val endMin by animateFloatAsState(
        targetValue = minutesFrom(
            state = state,
            time = target.end,
        ),
        animationSpec = spec,
    )

    val pxPerMin = (state.pxPerMs * MillisPerMinute).toFloat()
    val gap = with(density) { BarGap.toPx() }
    val leftX = startMin * pxPerMin + gap
    val widthPx = (endMin * pxPerMin - leftX - gap).coerceAtLeast(with(density) { MinBarWidth.toPx() })
    val width = with(density) { widthPx.toDp() }
    val barHeight = config.rowHeight - BarInset * 2
    // Rows spring into place, so deleting, undoing and inserting close and open gaps smoothly.
    val rowY by animateFloatAsState(
        targetValue = with(density) { (config.rowHeight * row).toPx() },
        animationSpec = SnapSpring,
    )
    val topPx = (rowY + with(density) { BarInset.toPx() }).roundToInt()

    var pressed by remember { mutableStateOf(value = false) }
    val barState = when {
        isDraft -> BarState.Draft
        session?.mode == DragMode.Move -> BarState.Moving
        session != null -> BarState.Resizing
        selected -> BarState.Selected
        pressed -> BarState.Pressed
        else -> BarState.Rest
    }

    val currentTask by rememberUpdatedState(newValue = task)
    val currentActions by rememberUpdatedState(newValue = actions)
    val selectTask by rememberUpdatedState(newValue = actions.onSelect)
    val range = TimeFormat.range(
        start = target.start,
        end = target.end,
        zone = zone,
    )

    // Confirm only a drop that changed something. A drag cancelled by back ends here too, and must
    // not feel like it landed.
    fun endDragWithHaptic() {
        if (currentActions.onEndDrag() == DragOutcome.Committed) onHaptic(HapticFeedbackType.Confirm)
    }

    fun nudgeAction(
        label: String,
        nudge: Nudge,
    ) = CustomAccessibilityAction(label = label) {
        actions.onNudge(
            task.id,
            nudge,
        )
        true
    }

    if (session?.mode == DragMode.Move) {
        val ghostLeft = state.timeToX(time = session.original.start) + gap
        val ghostWidth = with(density) { (state.timeToX(time = session.original.end) - ghostLeft - gap).toDp() }
        GhostBar(
            hue = task.hue,
            modifier = Modifier
                .zIndex(zIndex = 1.5f)
                .offset {
                    IntOffset(
                        x = (ghostLeft - state.scrollX).roundToInt(),
                        y = topPx,
                    )
                }
                .wrapContentSize(
                    align = Alignment.TopStart,
                    unbounded = true,
                )
                .size(
                    width = ghostWidth,
                    height = barHeight,
                ),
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
        dimmed = (anyDrag && !dragging) || dimForDraft,
        visibleLeft = { (state.scrollX - leftX).roundToInt() },
        modifier = Modifier
            .zIndex(zIndex = if (dragging) 2f else if (selected) 0.5f else 0f)
            .offset {
                IntOffset(
                    x = (leftX - state.scrollX).roundToInt(),
                    y = topPx,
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
            .semantics {
                contentDescription = "${task.title}, $range"
                this.selected = selected
                onClick(label = "Select") { selectTask(task.id); true }
                customActions = listOf(
                    nudgeAction(
                        label = "Move earlier",
                        nudge = Nudge.Earlier,
                    ),
                    nudgeAction(
                        label = "Move later",
                        nudge = Nudge.Later,
                    ),
                    nudgeAction(
                        label = "Extend",
                        nudge = Nudge.Extend,
                    ),
                    nudgeAction(
                        label = "Shorten",
                        nudge = Nudge.Shorten,
                    ),
                    CustomAccessibilityAction(label = "Edit") { actions.onEdit(task.id); true },
                    CustomAccessibilityAction(label = "Duplicate") { actions.onDuplicate(task.id); true },
                    CustomAccessibilityAction(label = "Delete") { actions.onDelete(task.id); true },
                )
            }
            .then(
                other = if (!interactive) {
                    Modifier
                } else {
                    Modifier
                        .pointerInput(key1 = task.id) {
                            detectTapGestures(
                                onPress = {
                                    pressed = true
                                    tryAwaitRelease()
                                    pressed = false
                                },
                                onTap = { selectTask(currentTask.id) },
                            )
                        }
                        .pointerInput(
                            key1 = task.id,
                            key2 = "move",
                        ) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { offset ->
                                    pressed = false
                                    onHaptic(HapticFeedbackType.LongPress)
                                    val left = state.timeToX(time = currentTask.start) - state.scrollX
                                    currentActions.onStartDrag(
                                        DragMode.Move,
                                        currentTask,
                                        left + offset.x,
                                    )
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    currentActions.onDragBy(amount.x)
                                },
                                onDragEnd = { endDragWithHaptic() },
                                onDragCancel = { currentActions.onCancelDrag() },
                            )
                        }
                },
            ),
    )

    val showGrips = selected && interactive && (session == null || session.mode != DragMode.Move)
    if (showGrips) {
        val insidePx = min(
            with(density) { (GripTarget / 2).toPx() },
            widthPx * 0.3f,
        )
        val targetPx = with(density) { GripTarget.toPx() }
        listOf(
            DragMode.ResizeStart,
            DragMode.ResizeEnd,
        ).forEach { edge ->
            key(edge) {
                val edgeX = if (edge == DragMode.ResizeStart) leftX else leftX + widthPx
                val gripLeft = gripLeft(
                    edge = edge,
                    edgeX = edgeX,
                    targetPx = targetPx,
                    insidePx = insidePx,
                )
                val edgeInGrip = edgeX - gripLeft
                val active = session?.mode == edge
                val colors = SchedulerTheme.colors
                Box(
                    modifier = Modifier
                        .zIndex(zIndex = 3f)
                        .offset {
                            IntOffset(
                                x = (gripLeft - state.scrollX).roundToInt(),
                                y = topPx,
                            )
                        }
                        .size(
                            width = GripTarget,
                            height = barHeight,
                        )
                        .semantics { contentDescription = if (edge == DragMode.ResizeStart) "Resize start" else "Resize end" }
                        .drawBehind {
                            if (active) {
                                val haloRadius = (GripTarget / 2).toPx()
                                val haloCenter = Offset(
                                    x = edgeInGrip,
                                    y = size.height / 2,
                                )
                                drawCircle(
                                    color = colors.accentSoft.copy(alpha = 0.55f),
                                    radius = haloRadius,
                                    center = haloCenter,
                                )
                                drawCircle(
                                    color = colors.accent.copy(alpha = 0.55f),
                                    radius = haloRadius,
                                    center = haloCenter,
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            }
                        }
                        .pointerInput(
                            key1 = task.id,
                            key2 = edge,
                        ) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    onHaptic(HapticFeedbackType.GestureThresholdActivate)
                                    val liveEdgeX = state.timeToX(
                                        time = if (edge == DragMode.ResizeStart) currentTask.start else currentTask.end,
                                    )
                                    val gripViewportLeft = gripLeft(
                                        edge = edge,
                                        edgeX = liveEdgeX,
                                        targetPx = targetPx,
                                        insidePx = insidePx,
                                    ) - state.scrollX
                                    currentActions.onStartDrag(
                                        edge,
                                        currentTask,
                                        gripViewportLeft + offset.x,
                                    )
                                },
                                onDragEnd = { endDragWithHaptic() },
                                onDragCancel = { currentActions.onCancelDrag() },
                                onHorizontalDrag = { change, dx ->
                                    change.consume()
                                    currentActions.onDragBy(dx)
                                },
                            )
                        },
                )
            }
        }
    }

    if (selected && interactive && !anyDrag) {
        SelectionToolbar(
            hue = task.hue,
            centerX = { leftX + widthPx / 2 - state.scrollX },
            viewportWidth = { state.viewportWidth },
            barTop = topPx,
            barHeightPx = with(density) { barHeight.roundToPx() },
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
            barHeightPx = with(density) { barHeight.roundToPx() },
        )
    }
}

/** The grip target straddles the bar edge, reaching at least 12 dp outside the bar. */
private fun gripLeft(
    edge: DragMode,
    edgeX: Float,
    targetPx: Float,
    insidePx: Float,
): Float = if (edge == DragMode.ResizeStart) edgeX - (targetPx - insidePx) else edgeX - insidePx

private fun minutesFrom(
    state: TimelineState,
    time: Instant,
): Float = ((time - state.range.start).inWholeMilliseconds / MillisPerMinute.toDouble()).toFloat()

/**
 * The bubble above the dragged bar, clear of the finger. Shows the new value first, then the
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
    val preview = session.preview
    val original = session.original
    val (primary, secondary) = when (session.mode) {
        DragMode.Move -> TimeFormat.signedDuration(d = preview.start - original.start) to
            "${TimeFormat.duration(d = preview.duration)} long"
        else -> {
            val change = preview.duration - original.duration
            TimeFormat.duration(d = preview.duration) to when {
                change.isPositive() -> "${TimeFormat.duration(d = change)} longer"
                change.isNegative() -> "${TimeFormat.duration(d = change)} shorter"
                else -> "No change"
            }
        }
    }
    val shape = RoundedCornerShape(size = 10.dp)
    Row(
        modifier = Modifier
            .zIndex(zIndex = 4f)
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints = Constraints())
                layout(
                    width = constraints.minWidth,
                    height = constraints.minHeight,
                ) {
                    val margin = ReadoutEdgeMargin.roundToPx()
                    val x = (centerX() - placeable.width / 2f).roundToInt()
                        .coerceIn(
                            margin,
                            (viewportWidth() - placeable.width - margin).roundToInt().coerceAtLeast(margin),
                        )
                    val above = barTop - ReadoutBarGap.roundToPx() - placeable.height
                    val y = if (above >= 0) above else barTop + barHeightPx + ReadoutBarGap.roundToPx()
                    placeable.place(
                        x = x,
                        y = y,
                    )
                }
            }
            .elevation(
                level = Elevation.Floating,
                shape = shape,
            )
            .background(
                color = colors.ink,
                shape = shape,
            )
            .height(height = 32.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = primary,
            style = type.value.copy(
                fontSize = 12.sp,
                color = colors.surface,
            ),
        )
        Spacer(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .width(width = 1.dp)
                .height(height = 14.dp)
                .background(color = colors.ink3),
        )
        BasicText(
            text = secondary,
            style = type.caption.copy(color = colors.surface),
        )
    }
}
