package com.deddyrumapea.scheduler.presentation.timeline

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.rules.TimeMath
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerUiState
import com.deddyrumapea.scheduler.presentation.scheduler.ScreenMode
import com.deddyrumapea.scheduler.presentation.scheduler.replacing
import com.deddyrumapea.scheduler.presentation.tasksheet.withDrawnDraft
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val NoRow = -1
private const val DrawingTaskId = "drawing"
private val NudgeStepWithoutSnap = 15.minutes

internal fun SchedulerUiState.withBarDragStarted(
    mode: DragMode,
    task: Task,
    downViewportX: Float,
): SchedulerUiState {
    if (!browseControlsEnabled) return this
    return copy(
        mode = ScreenMode.Dragging(
            session = newDragSession(
                mode = mode,
                task = task,
                downViewportX = downViewportX,
                row = NoRow,
            ),
            highlightedTaskId = task.id,
        ),
    )
}

internal fun SchedulerUiState.withDrawStarted(
    at: Instant,
    row: Int,
    downViewportX: Float,
): SchedulerUiState {
    if (!browseControlsEnabled) return this
    val step = config.snap ?: TimeMath.SnapOffCommitStep
    val anchor = TimeMath.snap(
        time = at,
        step = config.snap,
        calendarAlignedOrigin = range.start,
    ).coerceIn(
        range.start,
        range.end - step,
    )
    val oneStepTask = Task(
        id = DrawingTaskId,
        title = "",
        start = anchor,
        end = anchor + step,
        hue = TaskHue.Indigo,
    )
    return copy(
        mode = ScreenMode.Dragging(
            session = newDragSession(
                mode = DragMode.Draw,
                task = oneStepTask,
                downViewportX = downViewportX,
                row = row,
            ),
            highlightedTaskId = selectedId,
        ),
    )
}

internal fun SchedulerUiState.withFingerDraggedBy(
    dxPx: Float,
    pxPerMs: Double,
): SchedulerUiState = withSession { session ->
    session.movedTo(
        fingerDx = session.fingerDx + dxPx,
        autoScrollDx = session.autoScrollDx,
        pxPerMs = pxPerMs,
        step = config.snap,
        range = range,
    )
}

internal fun SchedulerUiState.withAutoScrolledBy(
    dxPx: Float,
    pxPerMs: Double,
): SchedulerUiState = withSession { session ->
    session.movedTo(
        fingerDx = session.fingerDx,
        autoScrollDx = session.autoScrollDx + dxPx,
        pxPerMs = pxPerMs,
        step = config.snap,
        range = range,
    )
}

internal fun SchedulerUiState.withDragEnded(newDraftId: String): DragEnd {
    val endingSession = session ?: return DragEnd(
        state = this,
        outcome = DragOutcome.None,
    )
    if (endingSession.mode == DragMode.Draw) {
        return DragEnd(
            state = withDrawnDraft(
                start = endingSession.preview.start,
                end = endingSession.preview.end,
                drawnRow = endingSession.drawRow,
                draftId = newDraftId,
            ),
            outcome = DragOutcome.Drawn,
        )
    }
    val changed = endingSession.preview != endingSession.original
    return DragEnd(
        state = copy(
            tasks = if (changed) tasks.replacing(task = endingSession.preview) else tasks,
            mode = ScreenMode.Selected(taskId = endingSession.original.id),
        ),
        outcome = if (changed) DragOutcome.Committed else DragOutcome.Unchanged,
    )
}

internal fun SchedulerUiState.withDragCancelled(): SchedulerUiState {
    val dragging = mode as? ScreenMode.Dragging ?: return this
    return copy(mode = dragging.highlightedTaskId?.let { ScreenMode.Selected(taskId = it) } ?: ScreenMode.Idle)
}

internal fun SchedulerUiState.withNudged(
    id: String,
    nudge: AccessibilityNudge,
): SchedulerUiState {
    val task = tasks.firstOrNull { it.id == id } ?: return this
    val step = config.snap ?: NudgeStepWithoutSnap
    val moved = when (nudge) {
        AccessibilityNudge.Earlier -> TimeMath.move(
            task = task,
            delta = -step,
            step = config.snap,
            range = range,
        )
        AccessibilityNudge.Later -> TimeMath.move(
            task = task,
            delta = step,
            step = config.snap,
            range = range,
        )
        AccessibilityNudge.Extend -> TimeMath.resizeEnd(
            task = task,
            delta = step,
            step = config.snap,
            range = range,
        ).task
        AccessibilityNudge.Shorten -> TimeMath.resizeEnd(
            task = task,
            delta = -step,
            step = config.snap,
            range = range,
        ).task
    }
    return copy(
        tasks = tasks.replacing(task = moved),
        mode = if (browseControlsEnabled) ScreenMode.Selected(taskId = id) else mode,
    )
}

private inline fun SchedulerUiState.withSession(block: SchedulerUiState.(DragSession) -> DragSession): SchedulerUiState {
    val dragging = mode as? ScreenMode.Dragging ?: return this
    return copy(mode = dragging.copy(session = block(dragging.session)))
}

private fun newDragSession(
    mode: DragMode,
    task: Task,
    downViewportX: Float,
    row: Int,
) = DragSession(
    mode = mode,
    original = task,
    downViewportX = downViewportX,
    drawRow = row,
    fingerDx = 0f,
    autoScrollDx = 0f,
    preview = task,
    isPinnedAtMinimumLength = false,
    snapStepsCrossed = 0,
)
