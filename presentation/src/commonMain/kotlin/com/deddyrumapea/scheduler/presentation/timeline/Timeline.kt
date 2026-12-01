package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.common.RangeLineMinRowHeight
import com.deddyrumapea.scheduler.presentation.common.rowHeight
import com.deddyrumapea.scheduler.presentation.common.unitWidth
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.scheduler.DeletedTask
import kotlin.math.floor
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

private val GridLineWidth = 1.dp
private const val LongPressMillis = 300L
private const val RangeLineMaxFontScale = 1.3f
private const val NoHighlightedRow = -1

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
    val barsAndGridAcceptTouches = draft == null

    EdgeAutoScroll(
        state = state,
        isDragRunning = session != null,
        session = { currentSession },
        onAutoScrolled = { currentActions.onAutoScrolled(it) },
    )

    val nowSide = rememberNowSide(
        state = state,
        now = { currentNow },
    )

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
                        state.setGeometryAroundFocalX(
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

                val viewportChunkIndex = rememberViewportChunkIndex(state = state)
                val viewportWidth = state.viewportWidth
                val composedSpanStartX = (viewportChunkIndex - 1) * viewportWidth
                val composedSpanEndX = (viewportChunkIndex + 2) * viewportWidth
                val composedTasks = tasks.withIndex().filter { (_, task) ->
                    val isNearViewport = state.timeToContentX(time = task.end) >= composedSpanStartX &&
                        state.timeToContentX(time = task.start) <= composedSpanEndX
                    task.id == session?.original?.id || task.id == draft?.id || isNearViewport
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
                            .then(
                                other = if (barsAndGridAcceptTouches) {
                                    Modifier.onEmptyGridTap { select(null) }
                                } else {
                                    Modifier
                                },
                            )
                            .then(
                                other = if (barsAndGridAcceptTouches) {
                                    Modifier.longPressDragToDrawTask(
                                        onStart = { x, y ->
                                            val row = (y / with(density) { rowHeight.toPx() }).toInt().coerceAtLeast(0)
                                            haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.LongPress)
                                            currentActions.onStartDrawOnEmptyGrid(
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
                                val highlightRow = rowToTint(
                                    tasks = tasks,
                                    session = currentSession,
                                    draft = currentDraft,
                                    draftIsNew = draftIsNew,
                                )
                                if (highlightRow != NoHighlightedRow) {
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
                        composedTasks.forEach { (row, task) ->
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
                                    acceptsTouches = barsAndGridAcceptTouches,
                                    isDraft = draftIsNew && task.id == draft?.id,
                                    dimForDraft = draftIsNew && draft != null && task.id != draft.id,
                                    onHaptic = { haptics.performHapticFeedback(hapticFeedbackType = it) },
                                )
                            }
                        }
                        session?.takeIf { it.mode == DragMode.Draw }?.let {
                            TaskBeingDrawnPreview(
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
                                ShrinkingDeletedBar(
                                    deleted = it,
                                    state = state,
                                    rowHeight = rowHeight,
                                )
                            }
                        }
                        NowLine(state = state) { currentNow }
                        SnappedEdgeGuides(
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

@Composable
private fun rememberNowSide(
    state: TimelineState,
    now: () -> Instant,
): NowSide {
    val nowSide by remember(key1 = state) {
        derivedStateOf {
            val nowViewportX = state.timeToContentX(time = now()) - state.scrollX
            when {
                state.viewportWidth <= 0f -> NowSide.OnScreen
                nowViewportX < 0f -> NowSide.Behind
                nowViewportX > state.viewportWidth -> NowSide.Ahead
                else -> NowSide.OnScreen
            }
        }
    }
    return nowSide
}

@Composable
private fun rememberViewportChunkIndex(state: TimelineState): Int {
    val viewportChunkIndex by remember(key1 = state) {
        derivedStateOf {
            val viewportWidth = state.viewportWidth
            if (viewportWidth <= 0f) 0 else floor(state.scrollX / viewportWidth).toInt()
        }
    }
    return viewportChunkIndex
}

private fun Modifier.onEmptyGridTap(onTap: () -> Unit): Modifier =
    pointerInput(key1 = Unit) { detectTapGestures { onTap() } }

private fun rowToTint(
    tasks: List<Task>,
    session: DragSession?,
    draft: Task?,
    draftIsNew: Boolean,
): Int = when {
    session?.mode == DragMode.Move -> tasks.indexOfFirst { it.id == session.original.id }
    session?.mode == DragMode.Draw -> session.drawRow
    session == null && draftIsNew && draft != null -> tasks.indexOfFirst { it.id == draft.id }
    else -> NoHighlightedRow
}
