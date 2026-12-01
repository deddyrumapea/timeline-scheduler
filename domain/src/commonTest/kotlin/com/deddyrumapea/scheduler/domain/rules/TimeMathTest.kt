package com.deddyrumapea.scheduler.domain.rules

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimeSpan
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

    private val origin = Instant.parse(input = "2026-11-16T00:00:00Z")
    private val range = TimeSpan(
        start = origin,
        end = origin + 35.days,
    )
    private val task = Task(
        id = "t",
        title = "API contract",
        start = at(
            hour = 9,
            minute = 15,
        ),
        end = at(
            hour = 11,
            minute = 45,
        ),
        hue = TaskHue.Teal,
    )

    private fun at(
        hour: Int,
        minute: Int,
    ) = origin + 11.days + hour.hours + minute.minutes

    private fun at(hour: Int) = at(
        hour = hour,
        minute = 0,
    )

    @Test
    fun snapRoundsToNearestStep() {
        assertEquals(
            expected = at(
                hour = 9,
                minute = 15,
            ),
            actual = TimeMath.snap(
                time = at(
                    hour = 9,
                    minute = 22,
                ),
                step = 15.minutes,
                calendarAlignedOrigin = origin,
            ),
        )
        assertEquals(
            expected = at(
                hour = 9,
                minute = 30,
            ),
            actual = TimeMath.snap(
                time = at(
                    hour = 9,
                    minute = 23,
                ),
                step = 15.minutes,
                calendarAlignedOrigin = origin,
            ),
        )
        assertEquals(
            expected = at(hour = 10),
            actual = TimeMath.snap(
                time = at(
                    hour = 9,
                    minute = 31,
                ),
                step = 1.hours,
                calendarAlignedOrigin = origin,
            ),
        )
    }

    @Test
    fun snapOffRoundsToMinute() {
        assertEquals(
            expected = at(
                hour = 9,
                minute = 22,
            ),
            actual = TimeMath.snap(
                time = at(
                    hour = 9,
                    minute = 22,
                ) + 20.seconds,
                step = null,
                calendarAlignedOrigin = origin,
            ),
        )
    }

    @Test
    fun moveKeepsDurationAndSnapsStart() {
        val moved = TimeMath.move(
            task = task,
            delta = (-1).hours - 13.minutes,
            step = 15.minutes,
            range = range,
        )
        assertEquals(
            expected = at(
                hour = 8,
                minute = 0,
            ),
            actual = moved.start,
        )
        assertEquals(
            expected = task.duration,
            actual = moved.duration,
        )
    }

    @Test
    fun moveStaysInsideRange() {
        val moved = TimeMath.move(
            task = task,
            delta = (-100).days,
            step = 15.minutes,
            range = range,
        )
        assertEquals(
            expected = range.start,
            actual = moved.start,
        )
        assertEquals(
            expected = task.duration,
            actual = moved.duration,
        )
    }

    @Test
    fun resizeEndGrowsAndSnaps() {
        val resized = TimeMath.resizeEnd(
            task = task,
            delta = 47.minutes,
            step = 15.minutes,
            range = range,
        )
        assertEquals(
            expected = at(
                hour = 12,
                minute = 30,
            ),
            actual = resized.task.end,
        )
        assertEquals(
            expected = task.start,
            actual = resized.task.start,
        )
        assertFalse(actual = resized.hitMinimum)
    }

    @Test
    fun resizeNeverShorterThanOneStep() {
        val endResized = TimeMath.resizeEnd(
            task = task,
            delta = (-5).hours,
            step = 15.minutes,
            range = range,
        )
        assertEquals(
            expected = 15.minutes,
            actual = endResized.task.duration,
        )
        assertTrue(actual = endResized.hitMinimum)

        val startResized = TimeMath.resizeStart(
            task = task,
            delta = 5.hours,
            step = 30.minutes,
            range = range,
        )
        assertEquals(
            expected = 30.minutes,
            actual = startResized.task.duration,
        )
        assertEquals(
            expected = task.end,
            actual = startResized.task.end,
        )
        assertTrue(actual = startResized.hitMinimum)
    }

    @Test
    fun drawExtendsEitherWayAndKeepsOneStep() {
        val anchor = at(hour = 11)
        assertEquals(
            expected = at(hour = 11) to at(
                hour = 12,
                minute = 30,
            ),
            actual = TimeMath.draw(
                snappedPressPoint = anchor,
                delta = 88.minutes,
                step = 15.minutes,
                range = range,
            ),
        )
        assertEquals(
            expected = at(hour = 10) to at(hour = 11),
            actual = TimeMath.draw(
                snappedPressPoint = anchor,
                delta = (-58).minutes,
                step = 15.minutes,
                range = range,
            ),
        )
        assertEquals(
            expected = at(hour = 11) to at(
                hour = 11,
                minute = 15,
            ),
            actual = TimeMath.draw(
                snappedPressPoint = anchor,
                delta = 2.minutes,
                step = 15.minutes,
                range = range,
            ),
        )
    }

    @Test
    fun configRules() {
        val config = TimelineConfig.Default
        val day = config.withTimeScale(scale = TimeScale.Day)
        assertEquals(
            expected = 96f,
            actual = day.unitWidthDp,
        )
        assertEquals(
            expected = 1.hours,
            actual = day.snap,
        )
        assertEquals(
            expected = 240f,
            actual = config.withUnitWidth(widthDp = 999f).unitWidthDp,
        )
        assertEquals(
            expected = 30.minutes,
            actual = config.nextSnap(),
        )
        assertEquals(
            expected = 5.minutes,
            actual = config.withSnap(step = null).nextSnap(),
        )
        assertEquals(
            expected = 200,
            actual = config.withUnitWidth(widthDp = 144f).zoomPercent,
        )
        assertEquals(
            expected = 80,
            actual = config.withUnitWidth(widthDp = 72f / 1.25f).zoomPercent,
        )
    }
}
