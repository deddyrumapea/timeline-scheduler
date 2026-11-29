package com.deddyrumapea.scheduler.timeline

import com.deddyrumapea.scheduler.model.Task
import com.deddyrumapea.scheduler.model.TaskHue
import com.deddyrumapea.scheduler.model.TimeRange
import com.deddyrumapea.scheduler.model.TimeScale
import com.deddyrumapea.scheduler.model.TimelineConfig
import androidx.compose.ui.unit.dp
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
    fun tickDensityStepsWithZoom() {
        assertEquals(1, TimeMath.labelStride(72f))
        assertEquals(2, TimeMath.labelStride(40f))
        assertEquals(4, TimeMath.minorSubdivisions(TimeScale.Hour, 72f))
        assertEquals(2, TimeMath.minorSubdivisions(TimeScale.Hour, 30f))
        assertEquals(1, TimeMath.minorSubdivisions(TimeScale.Week, 30f))
    }

    @Test
    fun visibleUnitsCoverViewport() {
        assertEquals(2L..7L, TimeMath.visibleUnits(scrollX = 150f, viewportWidth = 390f, unitPx = 72f, unitCount = 840))
        assertEquals(0L..1L, TimeMath.visibleUnits(scrollX = 0f, viewportWidth = 100f, unitPx = 72f, unitCount = 840))
    }

    @Test
    fun durationFormatting() {
        assertEquals("2h 30m", TimeFormat.duration(150.minutes))
        assertEquals("45m", TimeFormat.duration(45.minutes))
        assertEquals("1d 6h", TimeFormat.duration(30.hours))
        assertEquals("-1h 15m", TimeFormat.signedDuration((-75).minutes))
        assertEquals("+45m", TimeFormat.signedDuration(45.minutes))
        assertEquals("0m", TimeFormat.signedDuration(0.minutes))
    }

    @Test
    fun approxDurationForNowButton() {
        assertEquals("1 minute", TimeFormat.approxDuration(10.seconds))
        assertEquals("25 minutes", TimeFormat.approxDuration((-25).minutes))
        assertEquals("3 hours", TimeFormat.approxDuration(2.hours + 40.minutes))
        assertEquals("1 hour", TimeFormat.approxDuration(70.minutes))
        assertEquals("4 days", TimeFormat.approxDuration(4.days + 3.hours))
    }

    @Test
    fun clockLabelAddsDayOnlyWhenItDiffers() {
        val zone = kotlinx.datetime.TimeZone.UTC
        assertEquals("11:00", TimeFormat.clock(at(11), at(9), zone))
        assertEquals("Sat 01:00", TimeFormat.clock(at(25), at(9), zone))
    }

    @Test
    fun snapLabels() {
        assertEquals("15m", TimeFormat.snapChip(15.minutes))
        assertEquals("1w", TimeFormat.snapChip(7.days))
        assertEquals("Off", TimeFormat.snapChip(null))
        assertEquals("15 min", TimeFormat.snapLong(15.minutes))
        assertEquals("1 day", TimeFormat.snapLong(1.days))
    }

    @Test
    fun configRules() {
        val config = TimelineConfig()
        val day = config.withTimeScale(TimeScale.Day)
        assertEquals(96.dp, day.unitWidth)
        assertEquals(1.hours, day.snap)
        assertEquals(240.dp, config.withUnitWidth(999.dp).unitWidth)
        assertEquals(30.minutes, config.nextSnap())
        assertEquals(5.minutes, config.withSnap(null).nextSnap())
        assertEquals(200, config.withUnitWidth(144.dp).zoomPercent)
    }
}
