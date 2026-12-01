package com.deddyrumapea.scheduler.presentation.timeline

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimeSpan
import com.deddyrumapea.scheduler.presentation.testTasks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class DragSessionTest {

    private val task = testTasks(count = 1).single()
    private val range = TimeSpan(
        start = Instant.parse(input = "2026-11-23T00:00:00Z"),
        end = Instant.parse(input = "2026-11-23T00:00:00Z") + 28.days,
    )
    private val pxPerHour = 72f
    private val pxPerMs = pxPerHour / 3_600_000.0
    private val quarterHour = 15.minutes

    private fun session(
        mode: DragMode,
        original: Task,
    ) = DragSession(
        mode = mode,
        original = original,
        downViewportX = 100f,
        drawRow = 0,
        fingerDx = 0f,
        autoScrollDx = 0f,
        preview = original,
        isPinnedAtMinimumLength = false,
        snapStepsCrossed = 0,
    )

    private fun DragSession.fingerAt(
        dx: Float,
        step: Duration?,
    ) = movedTo(
        fingerDx = dx,
        autoScrollDx = autoScrollDx,
        pxPerMs = pxPerMs,
        step = step,
        range = range,
    )

    @Test
    fun resizingTheEndSnapsItAndKeepsTheStart() {
        val resized = session(
            mode = DragMode.ResizeEnd,
            original = task,
        ).fingerAt(
            dx = 40f,
            step = quarterHour,
        )
        assertEquals(
            expected = task.start,
            actual = resized.preview.start,
        )
        assertEquals(
            expected = task.end + 30.minutes,
            actual = resized.preview.end,
        )
        assertFalse(resized.isPinnedAtMinimumLength)
    }

    @Test
    fun resizingTheEndPastTheStartPinsAtOneStepUntilTheFingerComesBack() {
        val pinned = session(
            mode = DragMode.ResizeEnd,
            original = task,
        ).fingerAt(
            dx = -3 * pxPerHour,
            step = quarterHour,
        )
        assertTrue(pinned.isPinnedAtMinimumLength)
        assertEquals(
            expected = quarterHour,
            actual = pinned.preview.duration,
        )
        val released = pinned.fingerAt(
            dx = 0f,
            step = quarterHour,
        )
        assertFalse(released.isPinnedAtMinimumLength)
        assertEquals(
            expected = task,
            actual = released.preview,
        )
    }

    @Test
    fun resizingTheStartPastTheEndPinsAtOneStep() {
        val pinned = session(
            mode = DragMode.ResizeStart,
            original = task,
        ).fingerAt(
            dx = 3 * pxPerHour,
            step = quarterHour,
        )
        assertTrue(pinned.isPinnedAtMinimumLength)
        assertEquals(
            expected = task.end - quarterHour,
            actual = pinned.preview.start,
        )
        assertEquals(
            expected = task.end,
            actual = pinned.preview.end,
        )
    }

    @Test
    fun aMoveNeverReportsTheMinimumLength() {
        val moved = session(
            mode = DragMode.Move,
            original = task,
        ).fingerAt(
            dx = -3 * pxPerHour,
            step = quarterHour,
        )
        assertFalse(moved.isPinnedAtMinimumLength)
        assertEquals(
            expected = task.start - 3.hours,
            actual = moved.preview.start,
        )
    }

    @Test
    fun aTickIsCountedOnlyWhenThePreviewLandsOnAnotherStep() {
        val start = session(
            mode = DragMode.Move,
            original = task,
        )
        val tiny = start.fingerAt(
            dx = 2f,
            step = quarterHour,
        )
        assertEquals(
            expected = 0,
            actual = tiny.snapStepsCrossed,
        )
        val oneStep = tiny.fingerAt(
            dx = 20f,
            step = quarterHour,
        )
        assertEquals(
            expected = 1,
            actual = oneStep.snapStepsCrossed,
        )
        val sameStep = oneStep.fingerAt(
            dx = 22f,
            step = quarterHour,
        )
        assertEquals(
            expected = 1,
            actual = sameStep.snapStepsCrossed,
        )
        val back = sameStep.fingerAt(
            dx = 0f,
            step = quarterHour,
        )
        assertEquals(
            expected = 2,
            actual = back.snapStepsCrossed,
        )
    }

    @Test
    fun withSnapOffNoTicksAreCountedButThePreviewStillMoves() {
        val moved = session(
            mode = DragMode.Move,
            original = task,
        ).fingerAt(
            dx = 30f,
            step = null,
        )
        assertEquals(
            expected = 0,
            actual = moved.snapStepsCrossed,
        )
        assertEquals(
            expected = task.start + 25.minutes,
            actual = moved.preview.start,
        )
    }

    @Test
    fun thePreviewFollowsFingerPlusAutoScrollButThePointerOnlyTheFinger() {
        val moved = session(
            mode = DragMode.Move,
            original = task,
        ).movedTo(
            fingerDx = -36f,
            autoScrollDx = 180f,
            pxPerMs = pxPerMs,
            step = quarterHour,
            range = range,
        )
        assertEquals(
            expected = task.start + 2.hours,
            actual = moved.preview.start,
        )
        assertEquals(
            expected = 64f,
            actual = moved.pointerViewportX,
        )
        assertTrue(moved.fingerMoved)
    }

    @Test
    fun drawingLeftOfThePressPointGrowsTheTaskBackwards() {
        val seed = task.copy(end = task.start + quarterHour)
        val drawn = session(
            mode = DragMode.Draw,
            original = seed,
        ).fingerAt(
            dx = -pxPerHour,
            step = quarterHour,
        )
        assertEquals(
            expected = task.start - 1.hours,
            actual = drawn.preview.start,
        )
        assertEquals(
            expected = task.start,
            actual = drawn.preview.end,
        )
        assertEquals(
            expected = seed.id,
            actual = drawn.preview.id,
        )
    }
}
