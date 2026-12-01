package com.deddyrumapea.scheduler.presentation.scheduler

import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.tasksheet.withEditorOpenedFor
import com.deddyrumapea.scheduler.presentation.testTasks
import com.deddyrumapea.scheduler.presentation.testUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class SelectionRulesTest {

    private val tasks = testTasks(count = 4)
    private val reveal = RevealRequest(
        taskId = "copy",
        uniqueRequestNumber = 1L,
    )

    private fun idle(): SchedulerUiState = testUiState(
        tasks = tasks,
        mode = ScreenMode.Idle,
        config = TimelineConfig.Default,
    )

    @Test
    fun selectingAndClearingWhileBrowsing() {
        val selected = idle().withSelected(id = tasks[1].id)
        assertEquals(
            expected = ScreenMode.Selected(taskId = tasks[1].id),
            actual = selected.mode,
        )
        assertEquals(
            expected = ScreenMode.Idle,
            actual = selected.withSelected(id = null).mode,
        )
    }

    @Test
    fun theSelectionDoesNotChangeUnderTheSheet() {
        val editing = idle().withEditorOpenedFor(taskId = tasks[2].id)
        assertSame(
            expected = editing,
            actual = editing.withSelected(id = tasks[1].id),
        )
    }

    @Test
    fun aDuplicateGoesInTheRowBelowSelectedAndRevealed() {
        val duplicated = idle().withDuplicated(
            id = tasks[1].id,
            duplicateId = "copy",
            reveal = reveal,
        )
        assertEquals(
            expected = tasks[1].copy(id = "copy"),
            actual = duplicated.tasks[2],
        )
        assertEquals(
            expected = ScreenMode.Selected(taskId = "copy"),
            actual = duplicated.mode,
        )
        assertEquals(
            expected = reveal,
            actual = duplicated.reveal,
        )
        val state = idle()
        assertSame(
            expected = state,
            actual = state.withDuplicated(
                id = "missing",
                duplicateId = "copy",
                reveal = reveal,
            ),
        )
    }

    @Test
    fun cyclingTheHueStepsToTheNextAndWrapsAround() {
        assertEquals(
            expected = TaskHue.entries[1],
            actual = idle().withHueCycled(id = tasks[0].id).tasks[0].hue,
        )
        val lastHue = idle().copy(tasks = listOf(tasks[0].copy(hue = TaskHue.entries.last())))
        assertEquals(
            expected = TaskHue.entries.first(),
            actual = lastHue.withHueCycled(id = tasks[0].id).tasks[0].hue,
        )
    }
}
