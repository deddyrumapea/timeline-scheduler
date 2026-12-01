package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.common.rowHeight
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal val BarInset = 6.dp
internal val BarGap = 1.dp
private val MinBarWidth = 3.dp
private val GripTarget = 44.dp
private const val MillisPerMinute = 60_000
private const val MaxGripOverlapOfBarWidth = 0.3f
private const val SelectedBarZIndex = 0.5f
private const val GhostBarZIndex = 1.5f
private const val LiftedBarZIndex = 2f
private const val GripZIndex = 3f
private val SnapSpring = spring<Float>(
    dampingRatio = 0.8f,
    stiffness = 600f,
)

@Composable
internal fun TimelineItem(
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
    acceptsTouches: Boolean,
    isDraft: Boolean,
    dimForDraft: Boolean,
    onHaptic: (HapticFeedbackType) -> Unit,
) {
    val density = LocalDensity.current
    val anyDrag = activeSession != null
    val session = activeSession?.takeIf { it.original.id == task.id }
    val dragging = session != null
    val target = session?.preview ?: task

    val tracksFingerDirectly = dragging && config.snap == null
    val edgeAnimationSpec = if (tracksFingerDirectly) SnapSpec() else SnapSpring
    val startMinutesFromRangeStart by animateFloatAsState(
        targetValue = minutesFromRangeStart(
            state = state,
            time = target.start,
        ),
        animationSpec = edgeAnimationSpec,
    )
    val endMinutesFromRangeStart by animateFloatAsState(
        targetValue = minutesFromRangeStart(
            state = state,
            time = target.end,
        ),
        animationSpec = edgeAnimationSpec,
    )

    val pxPerMin = (state.pxPerMs * MillisPerMinute).toFloat()
    val gap = with(density) { BarGap.toPx() }
    val leftX = startMinutesFromRangeStart * pxPerMin + gap
    val widthPx = (endMinutesFromRangeStart * pxPerMin - leftX - gap).coerceAtLeast(with(density) { MinBarWidth.toPx() })
    val drawnSpan = state.composedWindow.clip(
        leftPx = leftX,
        widthPx = widthPx,
    )
    val drawnWidth = with(density) { drawnSpan.widthPx.toDp() }
    val barHeight = config.rowHeight - BarInset * 2
    val springyRowTopPx by animateFloatAsState(
        targetValue = with(density) { (config.rowHeight * row).toPx() },
        animationSpec = SnapSpring,
    )
    val topPx = (springyRowTopPx + with(density) { BarInset.toPx() }).roundToInt()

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

    fun endDragAndConfirmIfCommitted() {
        if (currentActions.onEndDrag() == DragOutcome.Committed) onHaptic(HapticFeedbackType.Confirm)
    }

    fun nudgeAction(
        label: String,
        nudge: AccessibilityNudge,
    ) = CustomAccessibilityAction(label = label) {
        actions.onNudge(
            task.id,
            nudge,
        )
        true
    }

    if (session?.mode == DragMode.Move) {
        val ghostLeft = state.timeToContentX(time = session.original.start) + gap
        val ghostSpan = state.composedWindow.clip(
            leftPx = ghostLeft,
            widthPx = state.timeToContentX(time = session.original.end) - ghostLeft - gap,
        )
        val ghostWidth = with(density) { ghostSpan.widthPx.toDp() }
        LiftedBarOriginGhost(
            hue = task.hue,
            modifier = Modifier
                .zIndex(zIndex = GhostBarZIndex)
                .offset {
                    IntOffset(
                        x = (ghostSpan.leftPx - state.scrollX).roundToInt(),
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
        hue = if (isPast && !dragging && !isDraft && !(selected && !acceptsTouches)) TaskHue.Slate else task.hue,
        width = drawnWidth,
        state = barState,
        activeEdge = session?.mode,
        showRange = showRange,
        dimmed = (anyDrag && !dragging) || dimForDraft,
        barScrolledOffStartPx = { (state.scrollX - drawnSpan.leftPx).roundToInt() },
        modifier = Modifier
            .zIndex(zIndex = if (dragging) LiftedBarZIndex else if (selected) SelectedBarZIndex else 0f)
            .offset {
                IntOffset(
                    x = (drawnSpan.leftPx - state.scrollX).roundToInt(),
                    y = topPx,
                )
            }
            .wrapContentSize(
                align = Alignment.TopStart,
                unbounded = true,
            )
            .size(
                width = drawnWidth,
                height = barHeight,
            )
            .semantics {
                contentDescription = "${task.title}, $range"
                this.selected = selected
                onClick(label = "Select") { selectTask(task.id); true }
                customActions = listOf(
                    nudgeAction(
                        label = "Move earlier",
                        nudge = AccessibilityNudge.Earlier,
                    ),
                    nudgeAction(
                        label = "Move later",
                        nudge = AccessibilityNudge.Later,
                    ),
                    nudgeAction(
                        label = "Extend",
                        nudge = AccessibilityNudge.Extend,
                    ),
                    nudgeAction(
                        label = "Shorten",
                        nudge = AccessibilityNudge.Shorten,
                    ),
                    CustomAccessibilityAction(label = "Edit") { actions.onEdit(task.id); true },
                    CustomAccessibilityAction(label = "Duplicate") { actions.onDuplicate(task.id); true },
                    CustomAccessibilityAction(label = "Delete") { actions.onDelete(task.id); true },
                )
            }
            .then(
                other = if (!acceptsTouches) {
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
                                    val left = state.timeToContentX(time = currentTask.start) - state.scrollX
                                    currentActions.onStartBarDrag(
                                        DragMode.Move,
                                        currentTask,
                                        left + offset.x,
                                    )
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    currentActions.onDragBy(amount.x)
                                },
                                onDragEnd = { endDragAndConfirmIfCommitted() },
                                onDragCancel = { currentActions.onCancelDrag() },
                            )
                        }
                },
            ),
    )

    val showGrips = selected && acceptsTouches && (session == null || session.mode != DragMode.Move)
    if (showGrips) {
        val gripOverlapInsideBarPx = min(
            with(density) { (GripTarget / 2).toPx() },
            widthPx * MaxGripOverlapOfBarWidth,
        )
        val targetPx = with(density) { GripTarget.toPx() }
        listOf(
            DragMode.ResizeStart,
            DragMode.ResizeEnd,
        ).forEach { edge ->
            key(edge) {
                val edgeX = if (edge == DragMode.ResizeStart) leftX else leftX + widthPx
                val gripLeft = gripLeftStraddlingEdge(
                    edge = edge,
                    edgeX = edgeX,
                    targetPx = targetPx,
                    overlapInsideBarPx = gripOverlapInsideBarPx,
                )
                val edgeInGrip = edgeX - gripLeft
                val active = session?.mode == edge
                val colors = SchedulerTheme.colors
                Box(
                    modifier = Modifier
                        .zIndex(zIndex = GripZIndex)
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
                        .claimsTouchDown()
                        .pointerInput(
                            key1 = task.id,
                            key2 = edge,
                        ) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    onHaptic(HapticFeedbackType.GestureThresholdActivate)
                                    val liveEdgeX = state.timeToContentX(
                                        time = if (edge == DragMode.ResizeStart) currentTask.start else currentTask.end,
                                    )
                                    val gripViewportLeft = gripLeftStraddlingEdge(
                                        edge = edge,
                                        edgeX = liveEdgeX,
                                        targetPx = targetPx,
                                        overlapInsideBarPx = gripOverlapInsideBarPx,
                                    ) - state.scrollX
                                    currentActions.onStartBarDrag(
                                        edge,
                                        currentTask,
                                        gripViewportLeft + offset.x,
                                    )
                                },
                                onDragEnd = { endDragAndConfirmIfCommitted() },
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

    if (selected && acceptsTouches && !anyDrag) {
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

private fun gripLeftStraddlingEdge(
    edge: DragMode,
    edgeX: Float,
    targetPx: Float,
    overlapInsideBarPx: Float,
): Float = if (edge == DragMode.ResizeStart) edgeX - (targetPx - overlapInsideBarPx) else edgeX - overlapInsideBarPx

private fun minutesFromRangeStart(
    state: TimelineState,
    time: Instant,
): Float = ((time - state.range.start).inWholeMilliseconds / MillisPerMinute.toDouble()).toFloat()

private fun Modifier.claimsTouchDown(): Modifier = pointerInput(key1 = Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false).consume()
    }
}
