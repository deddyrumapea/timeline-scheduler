package com.deddyrumapea.scheduler.presentation.state

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimeRange
import com.deddyrumapea.scheduler.domain.timeline.TimeMath
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

enum class DragMode { Move, ResizeStart, ResizeEnd, Draw }

/**
 * One in-flight move, resize or draw, replaced on every pointer move. The finger delta and the
 * auto-scroll delta are tracked apart: the finger delta says where the pointer is in the viewport
 * (for the edge zones), their sum says how far the bar has travelled in content space.
 */
data class DragSession(
    val mode: DragMode,
    val original: Task,
    val downViewportX: Float,
    /** For [DragMode.Draw]: the row the finger is drawing in. */
    val row: Int,
    val fingerDx: Float,
    val autoScrollDx: Float,
    /** What the bar, header pills and readout show. */
    val preview: Task,
    /** For the minimum length toast. */
    val hitMinimum: Boolean,
    /** The UI ticks a haptic each time this goes up. */
    val snapTicks: Int,
) {
    val pointerViewportX: Float get() = downViewportX + fingerDx
    val fingerMoved: Boolean get() = fingerDx != 0f

    fun movedTo(
        fingerDx: Float,
        autoScrollDx: Float,
        pxPerMs: Double,
        step: Duration?,
        range: TimeRange,
    ): DragSession {
        val delta: Duration = ((fingerDx + autoScrollDx) / pxPerMs).roundToLong().milliseconds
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
                anchor = original.start,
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
            hitMinimum = pinnedAtMinimum,
            snapTicks = if (crossedSnapStep) snapTicks + 1 else snapTicks,
        )
    }
}

/** What a drag ended in, so the UI can pick the right haptic. */
enum class DragOutcome { Committed, Unchanged, Drawn, None }
