package com.deddyrumapea.scheduler.presentation.ui.timeline

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.timeline.TimeMath
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

enum class DragMode { Move, ResizeStart, ResizeEnd, Draw }

/**
 * One in-flight move or resize. The finger delta and the auto-scroll delta are tracked apart:
 * the finger delta tells us where the pointer is in the viewport (for the edge zones), the sum
 * tells us how far the bar has travelled in content space.
 */
@Stable
class DragSession(
    val mode: DragMode,
    val original: Task,
    private val downViewportX: Float,
    /** For [DragMode.Draw]: the row the finger is drawing in. */
    val row: Int = -1,
) {
    var fingerDx by mutableFloatStateOf(0f)
        internal set
    var autoScrollDx by mutableFloatStateOf(0f)
        internal set

    /** Snapped result. This is what the bar, header pills and readout show. */
    var preview by mutableStateOf(original)
        internal set

    /** True while a resize is pinned at the minimum length, for the toast. */
    var hitMinimum by mutableStateOf(false)
        internal set

    val pointerViewportX: Float get() = downViewportX + fingerDx
    val totalDx: Float get() = fingerDx + autoScrollDx
}

/**
 * Runs move and resize gestures. Knows nothing about pointers: the bar and grips feed it deltas,
 * the auto-scroller feeds it scroll distance, and it turns both into a snapped preview.
 */
@Stable
class DragController(
    private val timeline: TimelineState,
    private val snapStep: () -> Duration?,
    private val onSnapStep: () -> Unit,
) {
    var session by mutableStateOf<DragSession?>(null)
        private set

    fun isDragging(taskId: String) = session?.original?.id == taskId

    fun start(mode: DragMode, task: Task, downViewportX: Float, row: Int = -1) {
        session = DragSession(mode, task, downViewportX, row)
    }

    fun dragBy(dx: Float) {
        val s = session ?: return
        s.fingerDx += dx
        recompute(s)
    }

    fun autoScrolled(dx: Float) {
        val s = session ?: return
        s.autoScrollDx += dx
        recompute(s)
    }

    /** Ends the gesture and returns the task to commit, or null if nothing changed. */
    fun finish(): Task? {
        val s = end() ?: return null
        return s.preview.takeIf { it != s.original }
    }

    /** Ends the gesture and hands back the whole session (a draw always produces a result). */
    fun end(): DragSession? {
        val s = session
        session = null
        return s
    }

    /** Drops the preview. The bar springs back to where it was because its target is the stored task again. */
    fun cancel() {
        session = null
    }

    private fun recompute(s: DragSession) {
        val delta: Duration = (s.totalDx / timeline.pxPerMs).roundToLong().milliseconds
        val step = snapStep()
        val range = timeline.range
        val before = s.preview
        when (s.mode) {
            DragMode.Move -> {
                s.preview = TimeMath.move(s.original, delta, step, range)
                s.hitMinimum = false
            }
            DragMode.ResizeStart -> TimeMath.resizeStart(s.original, delta, step, range).let {
                s.preview = it.task
                s.hitMinimum = it.hitMinimum
            }
            DragMode.ResizeEnd -> TimeMath.resizeEnd(s.original, delta, step, range).let {
                s.preview = it.task
                s.hitMinimum = it.hitMinimum
            }
            DragMode.Draw -> {
                val (start, end) = TimeMath.draw(s.original.start, delta, step, range)
                s.preview = s.original.copy(start = start, end = end)
            }
        }
        if (step != null && (before.start != s.preview.start || before.end != s.preview.end)) onSnapStep()
    }
}
