package com.deddyrumapea.scheduler.presentation.state

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.ScrollableTimeRange
import com.deddyrumapea.scheduler.domain.timeline.TimeMath
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

enum class DragMode { Move, ResizeStart, ResizeEnd, Draw }

data class DragSession(
    val mode: DragMode,
    val original: Task,
    val downViewportX: Float,
    val drawRow: Int,
    val fingerDx: Float,
    val autoScrollDx: Float,
    val preview: Task,
    val isPinnedAtMinimumLength: Boolean,
    val snapStepsCrossed: Int,
) {
    val pointerViewportX: Float get() = downViewportX + fingerDx
    val fingerMoved: Boolean get() = fingerDx != 0f

    fun movedTo(
        fingerDx: Float,
        autoScrollDx: Float,
        pxPerMs: Double,
        step: Duration?,
        range: ScrollableTimeRange,
    ): DragSession {
        val contentSpaceDx = fingerDx + autoScrollDx
        val delta: Duration = (contentSpaceDx / pxPerMs).roundToLong().milliseconds
        var pinnedAtMinimum = false
        val snapped = when (mode) {
            DragMode.Move -> TimeMath.move(
                task = original,
                delta = delta,
                step = step,
                range = range,
            )
            DragMode.ResizeStart -> TimeMath.resizeStart(
                task = original,
                delta = delta,
                step = step,
                range = range,
            ).also { pinnedAtMinimum = it.hitMinimum }.task
            DragMode.ResizeEnd -> TimeMath.resizeEnd(
                task = original,
                delta = delta,
                step = step,
                range = range,
            ).also { pinnedAtMinimum = it.hitMinimum }.task
            DragMode.Draw -> TimeMath.draw(
                snappedPressPoint = original.start,
                delta = delta,
                step = step,
                range = range,
            ).let { (start, end) ->
                original.copy(
                    start = start,
                    end = end,
                )
            }
        }
        val crossedSnapStep = step != null && (snapped.start != preview.start || snapped.end != preview.end)
        return copy(
            fingerDx = fingerDx,
            autoScrollDx = autoScrollDx,
            preview = snapped,
            isPinnedAtMinimumLength = pinnedAtMinimum,
            snapStepsCrossed = if (crossedSnapStep) snapStepsCrossed + 1 else snapStepsCrossed,
        )
    }
}

enum class DragOutcome { Committed, Unchanged, Drawn, None }
