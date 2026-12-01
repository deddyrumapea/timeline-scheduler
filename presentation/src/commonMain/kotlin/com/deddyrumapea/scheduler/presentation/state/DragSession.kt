package com.deddyrumapea.scheduler.presentation.state

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimeRange
import com.deddyrumapea.scheduler.domain.timeline.TimeMath
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

enum class DragMode { Move, ResizeStart, ResizeEnd, Draw }

/**
 * One in-flight move, resize or draw, as an immutable value the view model replaces on every
 * pointer move. The finger delta and the auto-scroll delta are tracked apart: the finger delta
 * says where the pointer is in the viewport (for the edge zones), their sum says how far the bar
 * has travelled in content space.
 */
data class DragSession(
    val mode: DragMode,
    val original: Task,
    val downViewportX: Float,
    /** For [DragMode.Draw]: the row the finger is drawing in. */
    val row: Int = -1,
    val fingerDx: Float = 0f,
    val autoScrollDx: Float = 0f,
    /** Snapped result. This is what the bar, header pills and readout show. */
    val preview: Task = original,
    /** True while a resize is pinned at the minimum length, for the toast. */
    val hitMinimum: Boolean = false,
    /** Snap steps crossed so far. The UI ticks a haptic each time this goes up. */
    val snapTicks: Int = 0,
) {
    val pointerViewportX: Float get() = downViewportX + fingerDx
    val fingerMoved: Boolean get() = fingerDx != 0f

    /** The session after the pointer or the auto-scroller moved, with a fresh snapped preview. */
    fun movedTo(fingerDx: Float, autoScrollDx: Float, pxPerMs: Double, step: Duration?, range: TimeRange): DragSession {
        val delta: Duration = ((fingerDx + autoScrollDx) / pxPerMs).roundToLong().milliseconds
        var minimum = false
        val next = when (mode) {
            DragMode.Move -> TimeMath.move(original, delta, step, range)
            DragMode.ResizeStart -> TimeMath.resizeStart(original, delta, step, range).also { minimum = it.hitMinimum }.task
            DragMode.ResizeEnd -> TimeMath.resizeEnd(original, delta, step, range).also { minimum = it.hitMinimum }.task
            DragMode.Draw -> TimeMath.draw(original.start, delta, step, range).let { (s, e) -> original.copy(start = s, end = e) }
        }
        val stepped = step != null && (next.start != preview.start || next.end != preview.end)
        return copy(
            fingerDx = fingerDx,
            autoScrollDx = autoScrollDx,
            preview = next,
            hitMinimum = minimum,
            snapTicks = if (stepped) snapTicks + 1 else snapTicks,
        )
    }
}

/** What a drag ended in, so the UI can pick the right haptic. */
enum class DragOutcome { Committed, Unchanged, Drawn, None }
