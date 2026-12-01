package com.deddyrumapea.scheduler.presentation.scheduler

import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.tasksheet.withEditor
import com.deddyrumapea.scheduler.presentation.tasksheet.withEditorOpenedFor
import com.deddyrumapea.scheduler.presentation.tasksheet.withNewDraftAround
import com.deddyrumapea.scheduler.presentation.testTasks
import com.deddyrumapea.scheduler.presentation.testUiState
import com.deddyrumapea.scheduler.presentation.timeline.DragMode
import com.deddyrumapea.scheduler.presentation.timeline.withBarDragStarted
import com.deddyrumapea.scheduler.presentation.timeline.withDrawStarted
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone

class SchedulerUiStateTest {

    private val tasks = testTasks(count = 4)

    private fun stateIn(mode: ScreenMode): SchedulerUiState = testUiState(
        tasks = tasks,
        mode = mode,
        config = TimelineConfig.Default,
    )

    @Test
    fun theSelectionFollowsTheMode() {
        val idle = stateIn(mode = ScreenMode.Idle)
        assertNull(idle.selectedId)
        assertEquals(
            expected = tasks[1].id,
            actual = stateIn(mode = ScreenMode.Selected(taskId = tasks[1].id)).selectedId,
        )
        assertEquals(
            expected = tasks[2].id,
            actual = idle.withBarDragStarted(
                mode = DragMode.ResizeEnd,
                task = tasks[2],
                downViewportX = 0f,
            ).selectedId,
        )
        assertNull(
            idle.withDrawStarted(
                at = tasks[0].start,
                row = 0,
                downViewportX = 0f,
            ).selectedId,
        )
        assertEquals(
            expected = tasks[3].id,
            actual = idle.withEditorOpenedFor(taskId = tasks[3].id).selectedId,
        )
    }

    @Test
    fun browseControlsWorkOnlyWhileIdleOrSelected() {
        val idle = stateIn(mode = ScreenMode.Idle)
        assertTrue(idle.browseControlsEnabled)
        assertTrue(stateIn(mode = ScreenMode.Selected(taskId = tasks[0].id)).browseControlsEnabled)
        assertFalse(
            idle.withBarDragStarted(
                mode = DragMode.Move,
                task = tasks[0],
                downViewportX = 0f,
            ).browseControlsEnabled,
        )
        assertFalse(idle.withEditorOpenedFor(taskId = tasks[0].id).browseControlsEnabled)
    }

    @Test
    fun todayIsTheDateInTheScheduleZone() {
        val state = stateIn(mode = ScreenMode.Idle)
        assertEquals(
            expected = LocalDate(
                year = 2026,
                month = 11,
                day = 27,
            ),
            actual = state.today,
        )
        assertEquals(
            expected = LocalDate(
                year = 2026,
                month = 11,
                day = 28,
            ),
            actual = state.copy(timeZone = UtcOffset(hours = 14).asTimeZone()).today,
        )
    }

    @Test
    fun aNewDraftShowsInItsRowAndAnEditShowsInPlace() {
        val creating = stateIn(mode = ScreenMode.Selected(taskId = tasks[0].id)).withNewDraftAround(
            around = tasks[0].start,
            draftId = "new",
        )
        assertEquals(
            expected = listOf(tasks[0].id, "new", tasks[1].id, tasks[2].id, tasks[3].id),
            actual = creating.tasksWithLiveDraft.map { it.id },
        )
        assertEquals(
            expected = tasks,
            actual = creating.tasks,
        )
        val editing = stateIn(mode = ScreenMode.Idle)
            .withEditorOpenedFor(taskId = tasks[2].id)
            .withEditor { copy(draft = draft.copy(end = draft.end + 2.hours)) }
        assertEquals(
            expected = tasks.map { it.id },
            actual = editing.tasksWithLiveDraft.map { it.id },
        )
        assertEquals(
            expected = tasks[2].end + 2.hours,
            actual = editing.tasksWithLiveDraft[2].end,
        )
        assertEquals(
            expected = tasks,
            actual = stateIn(mode = ScreenMode.Idle).tasksWithLiveDraft,
        )
    }

    @Test
    fun insertingClampsTheRowAndReplacingAnUnknownTaskChangesNothing() {
        val extra = tasks[0].copy(id = "extra")
        assertEquals(
            expected = extra,
            actual = tasks.withInserted(
                index = 99,
                task = extra,
            ).last(),
        )
        assertEquals(
            expected = extra,
            actual = tasks.withInserted(
                index = -3,
                task = extra,
            ).first(),
        )
        assertEquals(
            expected = tasks,
            actual = tasks.replacing(task = extra),
        )
    }

    @Test
    fun onlyGridsFinerThanADayOfferATimeWheel() {
        assertTrue(stateIn(mode = ScreenMode.Idle).pickersOfferTimeWheel)
        assertTrue(
            stateIn(mode = ScreenMode.Idle)
                .copy(config = TimelineConfig.defaultFor(scale = TimeScale.Day))
                .pickersOfferTimeWheel,
        )
        assertFalse(
            stateIn(mode = ScreenMode.Idle)
                .copy(config = TimelineConfig.defaultFor(scale = TimeScale.Week))
                .pickersOfferTimeWheel,
        )
    }
}
