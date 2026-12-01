package com.deddyrumapea.scheduler.domain.timeline

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.ScrollableTimeRange
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

object TimeMath {

    val SnapOffCommitStep: Duration = 1.minutes

    fun snap(
        time: Instant,
        step: Duration?,
        calendarAlignedOrigin: Instant,
    ): Instant {
        val stepMs = (step ?: SnapOffCommitStep).inWholeMilliseconds.toDouble()
        val rawMs = (time - calendarAlignedOrigin).inWholeMilliseconds.toDouble()
        val snappedMs = (rawMs / stepMs).roundToLong() * stepMs.toLong()
        return calendarAlignedOrigin + snappedMs.milliseconds
    }

    fun minDuration(step: Duration?): Duration = step ?: SnapOffCommitStep

    fun move(
        task: Task,
        delta: Duration,
        step: Duration?,
        range: ScrollableTimeRange,
    ): Task {
        val lockedLength = task.duration
        val snappedStart = snap(
            time = task.start + delta,
            step = step,
            calendarAlignedOrigin = range.start,
        ).coerceIn(range.start, range.end - lockedLength)
        return task.copy(
            start = snappedStart,
            end = snappedStart + lockedLength,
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
        range: ScrollableTimeRange,
    ): ResizeResult {
        val minEnd = task.start + minDuration(step = step)
        val snappedEnd = snap(
            time = task.end + delta,
            step = step,
            calendarAlignedOrigin = range.start,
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
        range: ScrollableTimeRange,
    ): ResizeResult {
        val maxStart = task.end - minDuration(step = step)
        val snappedStart = snap(
            time = task.start + delta,
            step = step,
            calendarAlignedOrigin = range.start,
        )
        val start = minOf(snappedStart, maxStart).coerceAtLeast(range.start)
        return ResizeResult(
            task = task.copy(start = start),
            hitMinimum = snappedStart > maxStart,
        )
    }

    fun draw(
        snappedPressPoint: Instant,
        delta: Duration,
        step: Duration?,
        range: ScrollableTimeRange,
    ): Pair<Instant, Instant> {
        val fingerEdge = snap(
            time = snappedPressPoint + delta,
            step = step,
            calendarAlignedOrigin = range.start,
        ).coerceIn(range.start, range.end)
        val shortestEnd = snappedPressPoint + minDuration(step = step)
        val isDrawingForward = fingerEdge >= snappedPressPoint
        return if (isDrawingForward) {
            snappedPressPoint to maxOf(fingerEdge, shortestEnd).coerceAtMost(range.end)
        } else {
            fingerEdge to snappedPressPoint
        }
    }
}
