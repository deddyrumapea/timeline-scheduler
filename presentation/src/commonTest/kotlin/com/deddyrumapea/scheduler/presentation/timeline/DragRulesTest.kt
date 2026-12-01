package com.deddyrumapea.scheduler.presentation.timeline

import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerUiState
import com.deddyrumapea.scheduler.presentation.scheduler.ScreenMode
import com.deddyrumapea.scheduler.presentation.tasksheet.withEditorOpenedFor
import com.deddyrumapea.scheduler.presentation.testTasks
import com.deddyrumapea.scheduler.presentation.testUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class DragRulesTest {

    private val tasks = testTasks(count = 4)
    private val pxPerMsAtDefaultZoom = 72.0 / 3_600_000

    private fun idle(): SchedulerUiState = testUiState(
        tasks = tasks,
        mode = ScreenMode.Idle,
        config = TimelineConfig.Default,
    )

    private fun movingTask(index: Int): SchedulerUiState = idle().withBarDragStarted(
        mode = DragMode.Move,
        task = tasks[index],
        downViewportX = 100f,
    )

    @Test
    fun liftingABarSelectsItAndPreviewsItUnmoved() {
        val state = movingTask(index = 2)
        val dragging = state.mode as ScreenMode.Dragging
        assertEquals(
            expected = tasks[2].id,
            actual = dragging.highlightedTaskId,
        )
        assertEquals(
            expected = tasks[2],
            actual = dragging.session.preview,
        )
        assertEquals(
            expected = 100f,
            actual = dragging.session.pointerViewportX,
        )
        assertFalse(dragging.session.fingerMoved)
    }

    @Test
    fun noDragOrDrawStartsUnderTheSheet() {
        val editing = idle().withEditorOpenedFor(taskId = tasks[0].id)
        assertSame(
            expected = editing,
            actual = editing.withBarDragStarted(
                mode = DragMode.Move,
                task = tasks[1],
                downViewportX = 0f,
            ),
        )
        assertSame(
            expected = editing,
            actual = editing.withDrawStarted(
                at = tasks[1].start,
                row = 1,
                downViewportX = 0f,
            ),
        )
    }

    @Test
    fun aDrawSeedsOneSnapStepAtTheSnappedPressPoint() {
        val selected = idle().copy(mode = ScreenMode.Selected(taskId = tasks[1].id))
        val state = selected.withDrawStarted(
            at = Instant.parse(input = "2026-11-27T10:40:00Z"),
            row = 2,
            downViewportX = 50f,
        )
        val dragging = state.mode as ScreenMode.Dragging
        val seeded = dragging.session.preview
        assertEquals(
            expected = Instant.parse(input = "2026-11-27T10:45:00Z"),
            actual = seeded.start,
        )
        assertEquals(
            expected = 15.minutes,
            actual = seeded.duration,
        )
        assertEquals(
            expected = DragMode.Draw,
            actual = dragging.session.mode,
        )
        assertEquals(
            expected = 2,
            actual = dragging.session.drawRow,
        )
        assertEquals(
            expected = tasks[1].id,
            actual = dragging.highlightedTaskId,
            message = "drawing keeps the selection highlighted",
        )
    }

    @Test
    fun aDrawAnchorStaysInsideTheRange() {
        val state = idle()
        val dragging = state.withDrawStarted(
            at = state.range.end + 3.hours,
            row = 0,
            downViewportX = 0f,
        ).mode as ScreenMode.Dragging
        assertEquals(
            expected = state.range.end,
            actual = dragging.session.preview.end,
        )
    }

    @Test
    fun fingerAndAutoScrollBothMoveThePreview() {
        val moved = movingTask(index = 1)
            .withFingerDraggedBy(
                dxPx = 36f,
                pxPerMs = pxPerMsAtDefaultZoom,
            )
            .withAutoScrolledBy(
                dxPx = 36f,
                pxPerMs = pxPerMsAtDefaultZoom,
            )
        val session = moved.session!!
        assertEquals(
            expected = tasks[1].start + 1.hours,
            actual = session.preview.start,
        )
        assertEquals(
            expected = 36f,
            actual = session.fingerDx,
        )
        assertEquals(
            expected = 36f,
            actual = session.autoScrollDx,
        )
        assertEquals(
            expected = tasks,
            actual = moved.tasks,
            message = "nothing is committed mid-drag",
        )
    }

    @Test
    fun movesWithoutADragChangeNothing() {
        val state = idle()
        assertSame(
            expected = state,
            actual = state.withFingerDraggedBy(
                dxPx = 50f,
                pxPerMs = pxPerMsAtDefaultZoom,
            ),
        )
    }

    @Test
    fun aDropCommitsAChangedPreviewAndSelectsTheTask() {
        val end = movingTask(index = 2)
            .withFingerDraggedBy(
                dxPx = 72f,
                pxPerMs = pxPerMsAtDefaultZoom,
            )
            .withDragEnded(newDraftId = "unused")
        assertEquals(
            expected = DragOutcome.Committed,
            actual = end.outcome,
        )
        assertEquals(
            expected = tasks[2].start + 1.hours,
            actual = end.state.tasks[2].start,
        )
        assertEquals(
            expected = ScreenMode.Selected(taskId = tasks[2].id),
            actual = end.state.mode,
        )
    }

    @Test
    fun aDropThatChangedNothingIsUnchanged() {
        val end = movingTask(index = 2).withDragEnded(newDraftId = "unused")
        assertEquals(
            expected = DragOutcome.Unchanged,
            actual = end.outcome,
        )
        assertEquals(
            expected = tasks,
            actual = end.state.tasks,
        )
        assertEquals(
            expected = ScreenMode.Selected(taskId = tasks[2].id),
            actual = end.state.mode,
        )
    }

    @Test
    fun endingADrawOpensADraftBelowTheDrawnRow() {
        val end = idle()
            .withDrawStarted(
                at = tasks[0].start,
                row = 0,
                downViewportX = 50f,
            )
            .withFingerDraggedBy(
                dxPx = 144f,
                pxPerMs = pxPerMsAtDefaultZoom,
            )
            .withDragEnded(newDraftId = "new")
        assertEquals(
            expected = DragOutcome.Drawn,
            actual = end.outcome,
        )
        val editor = end.state.editor!!
        assertEquals(
            expected = "new",
            actual = editor.draft.id,
        )
        assertEquals(
            expected = 1,
            actual = editor.draftRow,
        )
        assertEquals(
            expected = 2.hours,
            actual = editor.draft.duration,
        )
        assertTrue(editor.isNew)
    }

    @Test
    fun endingADrawPastTheLastRowPutsTheDraftAtTheEnd() {
        val end = idle()
            .withDrawStarted(
                at = tasks[0].start,
                row = 99,
                downViewportX = 0f,
            )
            .withDragEnded(newDraftId = "new")
        assertEquals(
            expected = tasks.size,
            actual = end.state.editor!!.draftRow,
        )
    }

    @Test
    fun endingWithoutADragDoesNothing() {
        val state = idle()
        val end = state.withDragEnded(newDraftId = "unused")
        assertEquals(
            expected = DragOutcome.None,
            actual = end.outcome,
        )
        assertSame(
            expected = state,
            actual = end.state,
        )
    }

    @Test
    fun cancellingGoesBackToTheHighlightedTaskOrToIdle() {
        assertEquals(
            expected = ScreenMode.Selected(taskId = tasks[1].id),
            actual = movingTask(index = 1)
                .withFingerDraggedBy(
                    dxPx = 200f,
                    pxPerMs = pxPerMsAtDefaultZoom,
                )
                .withDragCancelled()
                .mode,
        )
        assertEquals(
            expected = ScreenMode.Idle,
            actual = idle()
                .withDrawStarted(
                    at = tasks[0].start,
                    row = 0,
                    downViewportX = 0f,
                )
                .withDragCancelled()
                .mode,
            message = "a cancelled draw leaves nothing selected",
        )
    }

    @Test
    fun nudgesMoveAndResizeByOneSnapStep() {
        val state = idle()
        fun nudged(nudge: AccessibilityNudge) = state.withNudged(
            id = tasks[0].id,
            nudge = nudge,
        ).tasks[0]
        assertEquals(
            expected = tasks[0].start - 15.minutes,
            actual = nudged(nudge = AccessibilityNudge.Earlier).start,
        )
        assertEquals(
            expected = tasks[0].start + 15.minutes,
            actual = nudged(nudge = AccessibilityNudge.Later).start,
        )
        assertEquals(
            expected = tasks[0].duration + 15.minutes,
            actual = nudged(nudge = AccessibilityNudge.Extend).duration,
        )
        assertEquals(
            expected = tasks[0].duration - 15.minutes,
            actual = nudged(nudge = AccessibilityNudge.Shorten).duration,
        )
        assertEquals(
            expected = ScreenMode.Selected(taskId = tasks[0].id),
            actual = state.withNudged(
                id = tasks[0].id,
                nudge = AccessibilityNudge.Later,
            ).mode,
        )
    }

    @Test
    fun withSnapOffANudgeStillMovesAQuarterHour() {
        val state = testUiState(
            tasks = tasks,
            mode = ScreenMode.Idle,
            config = TimelineConfig.Default.withSnap(step = null),
        )
        assertEquals(
            expected = tasks[0].start + 15.minutes,
            actual = state.withNudged(
                id = tasks[0].id,
                nudge = AccessibilityNudge.Later,
            ).tasks[0].start,
        )
    }

    @Test
    fun aNudgeUnderTheSheetKeepsTheSheetOpen() {
        val editing = idle().withEditorOpenedFor(taskId = tasks[2].id)
        val nudged = editing.withNudged(
            id = tasks[0].id,
            nudge = AccessibilityNudge.Later,
        )
        assertEquals(
            expected = editing.mode,
            actual = nudged.mode,
        )
        assertSame(
            expected = editing,
            actual = editing.withNudged(
                id = "missing",
                nudge = AccessibilityNudge.Later,
            ),
        )
    }

    @Test
    fun withSnapOffADrawSeedsOneMinuteOnAWholeMinute() {
        val state = testUiState(
            tasks = tasks,
            mode = ScreenMode.Idle,
            config = TimelineConfig.Default.withSnap(step = null),
        )
        val seeded = state.withDrawStarted(
            at = Instant.parse(input = "2026-11-27T10:40:20Z"),
            row = 0,
            downViewportX = 0f,
        ).session!!.preview
        assertEquals(
            expected = Instant.parse(input = "2026-11-27T10:40:00Z"),
            actual = seeded.start,
        )
        assertEquals(
            expected = 1.minutes,
            actual = seeded.duration,
        )
    }

    @Test
    fun aResizeDropCommitsTheNewEdge() {
        val end = idle()
            .withBarDragStarted(
                mode = DragMode.ResizeStart,
                task = tasks[1],
                downViewportX = 0f,
            )
            .withFingerDraggedBy(
                dxPx = -36f,
                pxPerMs = pxPerMsAtDefaultZoom,
            )
            .withDragEnded(newDraftId = "unused")
        assertEquals(
            expected = DragOutcome.Committed,
            actual = end.outcome,
        )
        assertEquals(
            expected = tasks[1].start - 30.minutes,
            actual = end.state.tasks[1].start,
        )
        assertEquals(
            expected = tasks[1].end,
            actual = end.state.tasks[1].end,
        )
    }

    @Test
    fun nudgesStopAtTheMinimumLengthAndTheRangeEdges() {
        val oneStepAtRangeStart = tasks[0].copy(
            start = idle().range.start,
            end = idle().range.start + 15.minutes,
        )
        val state = idle().copy(tasks = listOf(oneStepAtRangeStart))
        val shortened = state.withNudged(
            id = oneStepAtRangeStart.id,
            nudge = AccessibilityNudge.Shorten,
        ).tasks[0]
        assertEquals(
            expected = oneStepAtRangeStart,
            actual = shortened,
        )
        val earlier = state.withNudged(
            id = oneStepAtRangeStart.id,
            nudge = AccessibilityNudge.Earlier,
        ).tasks[0]
        assertEquals(
            expected = oneStepAtRangeStart,
            actual = earlier,
        )
        val atRangeEnd = tasks[0].copy(
            start = idle().range.end - 1.hours,
            end = idle().range.end,
        )
        val endState = idle().copy(tasks = listOf(atRangeEnd))
        assertEquals(
            expected = atRangeEnd,
            actual = endState.withNudged(
                id = atRangeEnd.id,
                nudge = AccessibilityNudge.Later,
            ).tasks[0],
        )
        assertEquals(
            expected = atRangeEnd,
            actual = endState.withNudged(
                id = atRangeEnd.id,
                nudge = AccessibilityNudge.Extend,
            ).tasks[0],
        )
    }
}
