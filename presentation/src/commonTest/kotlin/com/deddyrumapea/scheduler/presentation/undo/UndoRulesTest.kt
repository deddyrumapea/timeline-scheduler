package com.deddyrumapea.scheduler.presentation.undo

import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerUiState
import com.deddyrumapea.scheduler.presentation.scheduler.ScreenMode
import com.deddyrumapea.scheduler.presentation.tasksheet.withEditorOpenedFor
import com.deddyrumapea.scheduler.presentation.tasksheet.withNewDraftAround
import com.deddyrumapea.scheduler.presentation.testTasks
import com.deddyrumapea.scheduler.presentation.testUiState
import com.deddyrumapea.scheduler.presentation.timeline.DragMode
import com.deddyrumapea.scheduler.presentation.timeline.withBarDragStarted
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class UndoRulesTest {

    private val tasks = testTasks(count = 8)

    private fun stateIn(mode: ScreenMode): SchedulerUiState = testUiState(
        tasks = tasks,
        mode = mode,
        config = TimelineConfig.Default,
    )

    private fun SchedulerUiState.deleting(index: Int): SchedulerUiState {
        val id = this@UndoRulesTest.tasks[index].id
        return withDeleted(deleted = tasks.deletionOf(id = id)!!)
    }

    private fun addingBelow(index: Int): SchedulerUiState =
        stateIn(mode = ScreenMode.Selected(taskId = tasks[index].id)).withNewDraftAround(
            around = tasks[index].start,
            draftId = "new",
        )

    private fun SchedulerUiState.draftRowAmongNeighbours(): Int =
        tasksWithLiveDraft.map { it.id }.indexOf(editor!!.draft.id)

    @Test
    fun aDeletionRemembersTheTaskAndItsRow() {
        assertEquals(
            expected = DeletedTask(
                task = tasks[4],
                index = 4,
            ),
            actual = tasks.deletionOf(id = tasks[4].id),
        )
        assertNull(tasks.deletionOf(id = "missing"))
    }

    @Test
    fun deletingRemovesTheTaskClearsTheSelectionAndOffersUndo() {
        val deleted = stateIn(mode = ScreenMode.Selected(taskId = tasks[4].id)).deleting(index = 4)
        assertEquals(
            expected = tasks - tasks[4],
            actual = deleted.tasks,
        )
        assertEquals(
            expected = ScreenMode.Idle,
            actual = deleted.mode,
        )
        assertEquals(
            expected = tasks[4],
            actual = deleted.undoableDeletion?.task,
        )
    }

    @Test
    fun deletingTheTaskOpenInTheSheetClosesIt() {
        val deleted = stateIn(mode = ScreenMode.Idle)
            .withEditorOpenedFor(taskId = tasks[2].id)
            .deleting(index = 2)
        assertEquals(
            expected = ScreenMode.Idle,
            actual = deleted.mode,
        )
    }

    @Test
    fun deletingAnotherTaskUnderAnEditKeepsTheSheetOpen() {
        val editing = stateIn(mode = ScreenMode.Idle).withEditorOpenedFor(taskId = tasks[5].id)
        val deleted = editing.deleting(index = 0)
        assertEquals(
            expected = editing.mode,
            actual = deleted.mode,
            message = "an edited task has no row of its own to shift",
        )
    }

    @Test
    fun deletingARowAboveTheDraftKeepsItBelowTheSameNeighbour() {
        val deleted = addingBelow(index = 4).deleting(index = 0)
        assertEquals(
            expected = 4,
            actual = deleted.editor!!.draftRow,
        )
        val rows = deleted.tasksWithLiveDraft.map { it.id }
        assertEquals(
            expected = rows.indexOf(tasks[4].id) + 1,
            actual = deleted.draftRowAmongNeighbours(),
        )
    }

    @Test
    fun deletingTheRowRightBelowTheDraftLeavesItsRowAlone() {
        val deleted = addingBelow(index = 4).deleting(index = 5)
        assertEquals(
            expected = 5,
            actual = deleted.editor!!.draftRow,
        )
    }

    @Test
    fun undoPutsTheTaskBackInPlaceAndSelectsIt() {
        val restored = stateIn(mode = ScreenMode.Idle).deleting(index = 4).withDeletionUndone()
        assertEquals(
            expected = tasks,
            actual = restored.tasks,
        )
        assertEquals(
            expected = ScreenMode.Selected(taskId = tasks[4].id),
            actual = restored.mode,
        )
        assertNull(restored.undoableDeletion)
    }

    @Test
    fun undoWhileAddingKeepsTheDraftBetweenTheSameRows() {
        val adding = stateIn(mode = ScreenMode.Idle)
            .deleting(index = 1)
            .let {
                it.copy(mode = ScreenMode.Selected(taskId = tasks[3].id)).withNewDraftAround(
                    around = tasks[3].start,
                    draftId = "new",
                )
            }
        val restored = adding.withDeletionUndone()
        val rows = restored.tasksWithLiveDraft.map { it.id }
        assertEquals(
            expected = rows.indexOf(tasks[3].id) + 1,
            actual = restored.draftRowAmongNeighbours(),
        )
        assertEquals(
            expected = "new",
            actual = restored.editor?.draft?.id,
            message = "undo doesn't close the sheet",
        )
    }

    @Test
    fun undoIntoTheDraftsOwnRowPushesTheDraftDown() {
        val adding = stateIn(mode = ScreenMode.Idle)
            .deleting(index = 3)
            .let {
                it.copy(mode = ScreenMode.Selected(taskId = tasks[2].id)).withNewDraftAround(
                    around = tasks[2].start,
                    draftId = "new",
                )
            }
        assertEquals(
            expected = 3,
            actual = adding.editor!!.draftRow,
        )
        assertEquals(
            expected = 4,
            actual = adding.withDeletionUndone().editor!!.draftRow,
        )
    }

    @Test
    fun undoDuringADragKeepsTheDrag() {
        val dragging = stateIn(mode = ScreenMode.Idle)
            .deleting(index = 0)
            .withBarDragStarted(
                mode = DragMode.Move,
                task = tasks[1],
                downViewportX = 0f,
            )
        val restored = dragging.withDeletionUndone()
        assertEquals(
            expected = dragging.mode,
            actual = restored.mode,
        )
        assertEquals(
            expected = tasks,
            actual = restored.tasks,
        )
    }

    @Test
    fun undoOfATaskAlreadyBackOnlyWithdrawsTheOffer() {
        val deleted = stateIn(mode = ScreenMode.Idle).deleting(index = 2)
        val taskIsBack = deleted.copy(tasks = tasks)
        val restored = taskIsBack.withDeletionUndone()
        assertEquals(
            expected = tasks,
            actual = restored.tasks,
        )
        assertNull(restored.undoableDeletion)
    }

    @Test
    fun undoPastTheEndOfAShorterListAppends() {
        val deleted = stateIn(mode = ScreenMode.Idle).deleting(index = 7)
        val shorter = deleted.copy(tasks = deleted.tasks.take(n = 3))
        assertEquals(
            expected = tasks[7],
            actual = shorter.withDeletionUndone().tasks.last(),
        )
    }

    @Test
    fun withNothingToUndoNothingChanges() {
        val state = stateIn(mode = ScreenMode.Idle)
        assertSame(
            expected = state,
            actual = state.withDeletionUndone(),
        )
    }

    @Test
    fun theOfferExpiresOnlyForTheDeletionItWasMadeFor() {
        val firstDeletion = stateIn(mode = ScreenMode.Idle).deleting(index = 1)
        val first = firstDeletion.undoableDeletion!!
        assertNull(firstDeletion.withUndoOfferExpired(deleted = first).undoableDeletion)
        val secondDeletion = firstDeletion.deleting(index = 3)
        assertEquals(
            expected = secondDeletion.undoableDeletion,
            actual = secondDeletion.withUndoOfferExpired(deleted = first).undoableDeletion,
            message = "a newer deletion keeps its own offer",
        )
    }
}
