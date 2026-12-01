package com.deddyrumapea.scheduler.domain.timeline

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimeRange
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Pure rules that decide where a bar lands: snapping, moving, resizing and drawing. */
object TimeMath {

    /** With snapping off, commits still land on a whole minute. */
    val FreeStep: Duration = 1.minutes

    /**
     * Measured from [origin], a local Monday midnight, so steps of a day or a week line up with
     * calendar days and weeks.
     */
    fun snap(
        time: Instant,
        step: Duration?,
        origin: Instant,
    ): Instant {
        val stepMs = (step ?: FreeStep).inWholeMilliseconds.toDouble()
        val rawMs = (time - origin).inWholeMilliseconds.toDouble()
        val snappedMs = (rawMs / stepMs).roundToLong() * stepMs.toLong()
        return origin + snappedMs.milliseconds
    }

    fun minDuration(step: Duration?): Duration = step ?: FreeStep

    /** The length is locked and only the start snaps. */
    fun move(
        task: Task,
        delta: Duration,
        step: Duration?,
        range: TimeRange,
    ): Task {
        val length = task.duration
        val start = snap(
            time = task.start + delta,
            step = step,
            origin = range.start,
        ).coerceIn(range.start, range.end - length)
        return task.copy(
            start = start,
            end = start + length,
        )
    }

    data class ResizeResult(
        val task: Task,
        val hitMinimum: Boolean,
    )

    fun resizeEnd(
        task: Task,
        delta: Duration,
        step: Duration?,
        range: TimeRange,
    ): ResizeResult {
        val minEnd = task.start + minDuration(step = step)
        val snappedEnd = snap(
            time = task.end + delta,
            step = step,
            origin = range.start,
        )
        val end = maxOf(snappedEnd, minEnd).coerceAtMost(range.end)
        return ResizeResult(
            task = task.copy(end = end),
            hitMinimum = snappedEnd < minEnd,
        )
    }

    fun resizeStart(
        task: Task,
        delta: Duration,
        step: Duration?,
        range: TimeRange,
    ): ResizeResult {
        val maxStart = task.end - minDuration(step = step)
        val snappedStart = snap(
            time = task.start + delta,
            step = step,
            origin = range.start,
        )
        val start = minOf(snappedStart, maxStart).coerceAtLeast(range.start)
        return ResizeResult(
            task = task.copy(start = start),
            hitMinimum = snappedStart > maxStart,
        )
    }

    /**
     * [anchor] is where the long press landed, snapped. The far edge follows the finger in either
     * direction.
     */
    fun draw(
        anchor: Instant,
        delta: Duration,
        step: Duration?,
        range: TimeRange,
    ): Pair<Instant, Instant> {
        val farEdge = snap(
            time = anchor + delta,
            step = step,
            origin = range.start,
        ).coerceIn(range.start, range.end)
        val shortestEnd = anchor + minDuration(step = step)
        return if (farEdge >= anchor) {
            anchor to maxOf(farEdge, shortestEnd).coerceAtMost(range.end)
        } else {
            farEdge to anchor
        }
    }
}
