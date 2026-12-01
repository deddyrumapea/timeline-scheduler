package com.deddyrumapea.scheduler.domain.timeline

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimeRange
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TimeMathTest {

    private val origin = Instant.parse("2026-11-16T00:00:00Z")
    private val range = TimeRange(origin, origin + 35.days)
    private fun at(h: Int, m: Int = 0) = origin + 11.days + h.hours + m.minutes
    private val task = Task("t", "API contract", at(9, 15), at(11, 45), TaskHue.Teal)

    @Test
    fun snapRoundsToNearestStep() {
        assertEquals(at(9, 15), TimeMath.snap(at(9, 22), 15.minutes, origin))
        assertEquals(at(9, 30), TimeMath.snap(at(9, 23), 15.minutes, origin))
        assertEquals(at(10), TimeMath.snap(at(9, 31), 1.hours, origin))
    }

    @Test
    fun snapOffRoundsToMinute() {
        assertEquals(at(9, 22), TimeMath.snap(at(9, 22) + 20.seconds, null, origin))
    }

    @Test
    fun moveKeepsDurationAndSnapsStart() {
        val moved = TimeMath.move(task, (-1).hours - 13.minutes, 15.minutes, range)
        assertEquals(at(8, 0), moved.start)
        assertEquals(task.duration, moved.duration)
    }

    @Test
    fun moveStaysInsideRange() {
        val moved = TimeMath.move(task, (-100).days, 15.minutes, range)
        assertEquals(range.start, moved.start)
        assertEquals(task.duration, moved.duration)
    }

    @Test
    fun resizeEndGrowsAndSnaps() {
        val r = TimeMath.resizeEnd(task, 47.minutes, 15.minutes, range)
        assertEquals(at(12, 30), r.task.end)
        assertEquals(task.start, r.task.start)
        assertFalse(r.hitMinimum)
    }

    @Test
    fun resizeNeverShorterThanOneStep() {
        val end = TimeMath.resizeEnd(task, (-5).hours, 15.minutes, range)
        assertEquals(15.minutes, end.task.duration)
        assertTrue(end.hitMinimum)

        val start = TimeMath.resizeStart(task, 5.hours, 30.minutes, range)
        assertEquals(30.minutes, start.task.duration)
        assertEquals(task.end, start.task.end)
        assertTrue(start.hitMinimum)
    }

    @Test
    fun drawExtendsEitherWayAndKeepsOneStep() {
        val anchor = at(11)
        assertEquals(at(11) to at(12, 30), TimeMath.draw(anchor, 88.minutes, 15.minutes, range))
        assertEquals(at(10) to at(11), TimeMath.draw(anchor, (-58).minutes, 15.minutes, range))
        assertEquals(at(11) to at(11, 15), TimeMath.draw(anchor, 2.minutes, 15.minutes, range))
    }

    @Test
    fun configRules() {
        val config = TimelineConfig()
        val day = config.withTimeScale(TimeScale.Day)
        assertEquals(96f, day.unitWidthDp)
        assertEquals(1.hours, day.snap)
        assertEquals(240f, config.withUnitWidth(999f).unitWidthDp)
        assertEquals(30.minutes, config.nextSnap())
        assertEquals(5.minutes, config.withSnap(null).nextSnap())
        assertEquals(200, config.withUnitWidth(144f).zoomPercent)
    }
}
