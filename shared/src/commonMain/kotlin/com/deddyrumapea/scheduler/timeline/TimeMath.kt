package com.deddyrumapea.scheduler.timeline

import com.deddyrumapea.scheduler.model.Task
import com.deddyrumapea.scheduler.model.TimeRange
import com.deddyrumapea.scheduler.model.TimeScale
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Pure time and geometry rules of the timeline. No Compose in here, so every rule that decides
 * where a bar lands is unit tested on its own.
 */
object TimeMath {

    /** Step used when snapping is off: commits still land on a whole minute. */
    val FreeStep: Duration = 1.minutes

    /**
     * `snapped = round(raw / step) * step`, measured from [origin]. The origin is a local Monday
     * midnight, so steps of a day or a week line up with calendar days and weeks.
     */
    fun snap(time: Instant, step: Duration?, origin: Instant): Instant {
        val stepMs = (step ?: FreeStep).inWholeMilliseconds.toDouble()
        val rawMs = (time - origin).inWholeMilliseconds.toDouble()
        val snappedMs = (rawMs / stepMs).roundToLong() * stepMs.toLong()
        return origin + snappedMs.milliseconds
    }

    /** The shortest a task may become: one snap step, or a minute when snapping is off. */
    fun minDuration(step: Duration?): Duration = step ?: FreeStep

    /** Moves the whole bar. Duration is locked, only the start snaps. Stays inside [range]. */
    fun move(task: Task, delta: Duration, step: Duration?, range: TimeRange): Task {
        val length = task.duration
        val start = snap(task.start + delta, step, range.start)
            .coerceIn(range.start, range.end - length)
        return task.copy(start = start, end = start + length)
    }

    data class ResizeResult(val task: Task, val hitMinimum: Boolean)

    /** Drags the end edge. The start stays anchored; the bar never gets shorter than one step. */
    fun resizeEnd(task: Task, delta: Duration, step: Duration?, range: TimeRange): ResizeResult {
        val minEnd = task.start + minDuration(step)
        val raw = snap(task.end + delta, step, range.start)
        val end = maxOf(raw, minEnd).coerceAtMost(range.end)
        return ResizeResult(task.copy(end = end), hitMinimum = raw < minEnd)
    }

    /** Drags the start edge. The end stays anchored; the bar never gets shorter than one step. */
    fun resizeStart(task: Task, delta: Duration, step: Duration?, range: TimeRange): ResizeResult {
        val maxStart = task.end - minDuration(step)
        val raw = snap(task.start + delta, step, range.start)
        val start = minOf(raw, maxStart).coerceAtLeast(range.start)
        return ResizeResult(task.copy(start = start), hitMinimum = raw > maxStart)
    }

    /**
     * Drawing a new bar from [anchor] (where the long press landed, snapped). The far edge follows
     * the finger in snapped steps in either direction; the bar is always at least one step long.
     */
    fun draw(anchor: Instant, delta: Duration, step: Duration?, range: TimeRange): Pair<Instant, Instant> {
        val edge = snap(anchor + delta, step, range.start).coerceIn(range.start, range.end)
        val min = minDuration(step)
        return if (edge >= anchor) anchor to maxOf(edge, anchor + min).coerceAtMost(range.end)
        else edge to anchor
    }

    /** Header labels every unit, or every second unit once units get narrower than 48 dp. */
    fun labelStride(unitWidthDp: Float): Int = if (unitWidthDp < 48f) 2 else 1

    /**
     * Minor ticks per major unit. They thin out as the zoom shrinks so they never turn into a
     * solid smear: 15 min becomes 30 min, 6 h becomes 12 h, days in a week disappear.
     */
    fun minorSubdivisions(scale: TimeScale, unitWidthDp: Float): Int {
        if (unitWidthDp >= 48f) return scale.minorTicks
        return when (scale) {
            TimeScale.Hour, TimeScale.Day -> scale.minorTicks / 2
            TimeScale.Week -> 1
        }
    }

    /** Indices of the major units that intersect the visible window `[scrollX, scrollX + width]`. */
    fun visibleUnits(scrollX: Float, viewportWidth: Float, unitPx: Float, unitCount: Long): LongRange {
        if (unitPx <= 0f) return LongRange.EMPTY
        val first = (scrollX / unitPx).toLong().coerceAtLeast(0)
        val last = ((scrollX + viewportWidth) / unitPx).toLong().coerceAtMost(unitCount)
        return first..last
    }
}
