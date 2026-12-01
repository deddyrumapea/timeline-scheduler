package com.deddyrumapea.scheduler.presentation.tasksheet

import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.scheduler.RevealRequest
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerUiState
import com.deddyrumapea.scheduler.presentation.scheduler.ScreenMode
import com.deddyrumapea.scheduler.presentation.testTasks
import com.deddyrumapea.scheduler.presentation.testUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class TaskEditorRulesTest {

    private val tasks = testTasks(count = 8)
    private val tenForty = Instant.parse(input = "2026-11-27T10:40:00Z")
    private val reveal = RevealRequest(
        taskId = "any",
        uniqueRequestNumber = 7L,
    )

    private fun stateIn(mode: ScreenMode): SchedulerUiState = testUiState(
        tasks = tasks,
        mode = mode,
        config = TimelineConfig.Default,
    )

    private fun creating(): SchedulerUiState = stateIn(mode = ScreenMode.Idle).withNewDraftAround(
        around = tenForty,
        draftId = "new",
    )

    private fun editing(index: Int): SchedulerUiState =
        stateIn(mode = ScreenMode.Idle).withEditorOpenedFor(taskId = tasks[index].id)

    @Test
    fun aNewDraftSnapsAroundTheTimeAndGoesBelowTheSelection() {
        val state = stateIn(mode = ScreenMode.Selected(taskId = tasks[2].id)).withNewDraftAround(
            around = tenForty,
            draftId = "new",
        )
        val editor = state.editor!!
        assertEquals(
            expected = Instant.parse(input = "2026-11-27T10:45:00Z"),
            actual = editor.draft.start,
        )
        assertEquals(
            expected = 1.hours,
            actual = editor.draft.duration,
        )
        assertEquals(
            expected = 3,
            actual = editor.draftRow,
        )
        assertEquals(
            expected = "new",
            actual = editor.draft.id,
        )
        assertTrue(editor.isNew)
        assertTrue(
            actual = editor.title.focused,
            message = "a new task opens with the title focused",
        )
        assertNotEquals(
            illegal = TaskHue.Slate,
            actual = editor.draft.hue,
            message = "a new task never gets the hue that reads as past",
        )
    }

    @Test
    fun withoutASelectionTheDraftGoesAtTheEnd() {
        assertEquals(
            expected = tasks.size,
            actual = creating().editor!!.draftRow,
        )
    }

    @Test
    fun aDraftIsAtLeastOneSnapStepLong() {
        val state = testUiState(
            tasks = tasks,
            mode = ScreenMode.Idle,
            config = TimelineConfig.Default.withSnap(step = 2.hours),
        ).withNewDraftAround(
            around = tenForty,
            draftId = "new",
        )
        assertEquals(
            expected = 2.hours,
            actual = state.editor!!.draft.duration,
        )
    }

    @Test
    fun noDraftOpensWhileTheSheetIsOpen() {
        val state = editing(index = 0)
        assertSame(
            expected = state,
            actual = state.withNewDraftAround(
                around = tenForty,
                draftId = "new",
            ),
        )
    }

    @Test
    fun aDrawnDraftGoesInTheRowBelowOrAtTheEnd() {
        val state = stateIn(mode = ScreenMode.Idle)
        assertEquals(
            expected = 3,
            actual = state.withDrawnDraft(
                start = tenForty,
                end = tenForty + 1.hours,
                drawnRow = 2,
                draftId = "new",
            ).editor!!.draftRow,
        )
        assertEquals(
            expected = tasks.size,
            actual = state.withDrawnDraft(
                start = tenForty,
                end = tenForty + 1.hours,
                drawnRow = 99,
                draftId = "new",
            ).editor!!.draftRow,
        )
    }

    @Test
    fun editingOpensTheTaskAsItsOwnDraftWithTheTitleUnfocused() {
        val editor = editing(index = 4).editor!!
        assertEquals(
            expected = tasks[4],
            actual = editor.draft,
        )
        assertEquals(
            expected = tasks[4],
            actual = editor.original,
        )
        assertEquals(
            expected = 4,
            actual = editor.draftRow,
        )
        assertFalse(editor.title.focused)
        val idle = stateIn(mode = ScreenMode.Idle)
        assertSame(
            expected = idle,
            actual = idle.withEditorOpenedFor(taskId = "missing"),
        )
    }

    @Test
    fun focusingTheTitleClosesThePicker() {
        val editor = editing(index = 0).editor!!
            .withPickerToggled(
                target = PickerTarget.Start,
                zone = TimeZone.UTC,
            )
            .withTitleFocus(focused = true)
        assertNull(editor.picker)
        assertTrue(editor.title.focused)
    }

    @Test
    fun theFirstUnfocusedReportKeepsANewSheetCompact() {
        val editor = creating().editor!!.withTitleFocus(focused = false)
        assertTrue(editor.isSheetCompact)
    }

    @Test
    fun aPickerOpensOnItsTargetsMonthAndASecondToggleClosesIt() {
        val editor = editing(index = 0).editor!!
        val opened = editor.withPickerToggled(
            target = PickerTarget.End,
            zone = TimeZone.UTC,
        )
        assertEquals(
            expected = PickerState(
                target = PickerTarget.End,
                calendarOpen = false,
                month = LocalDate(
                    year = 2026,
                    month = 11,
                    day = 1,
                ),
            ),
            actual = opened.picker,
        )
        assertNull(
            opened.withPickerToggled(
                target = PickerTarget.End,
                zone = TimeZone.UTC,
            ).picker,
        )
        assertEquals(
            expected = PickerTarget.Start,
            actual = opened.withPickerToggled(
                target = PickerTarget.Start,
                zone = TimeZone.UTC,
            ).picker?.target,
            message = "the other picker replaces the open one",
        )
    }

    @Test
    fun theCalendarTogglesAndGoesBackToThePickedMonth() {
        val editor = editing(index = 0).editor!!
        assertSame(
            expected = editor,
            actual = editor.withCalendarToggled(zone = TimeZone.UTC),
        )
        val opened = editor
            .withPickerToggled(
                target = PickerTarget.Start,
                zone = TimeZone.UTC,
            )
            .let { it.copy(picker = it.picker?.shiftedMonth(by = 2)) }
            .withCalendarToggled(zone = TimeZone.UTC)
        assertTrue(opened.picker!!.calendarOpen)
        assertEquals(
            expected = LocalDate(
                year = 2026,
                month = 11,
                day = 1,
            ),
            actual = opened.picker!!.month,
        )
        assertFalse(opened.withCalendarToggled(zone = TimeZone.UTC).picker!!.calendarOpen)
    }

    @Test
    fun monthPagingStopsAtTheAllowedRange() {
        var state = editing(index = 0).withEditor {
            withPickerToggled(
                target = PickerTarget.End,
                zone = TimeZone.UTC,
            )
        }
        repeat(12) { state = state.withMonthShown(by = 1) }
        val last = state.picker!!
        assertFalse(last.canShowNextMonth)
        assertEquals(
            expected = firstOfMonth(date = last.allowed.endInclusive),
            actual = last.month,
        )
        assertSame(
            expected = state,
            actual = state.withMonthShown(by = 1),
        )
    }

    @Test
    fun aPickedDayKeepsTheTimeOfDayAndGoesBackToTheWheel() {
        val state = editing(index = 0).withEditor {
            withPickerToggled(
                target = PickerTarget.End,
                zone = TimeZone.UTC,
            ).withCalendarToggled(zone = TimeZone.UTC)
        }
        val pickedDay = LocalDate(
            year = 2026,
            month = 12,
            day = 3,
        )
        val picked = state.withDatePicked(date = pickedDay)
        val end = picked.editor!!.draft.end.toLocalDateTime(timeZone = TimeZone.UTC)
        assertEquals(
            expected = pickedDay,
            actual = end.date,
        )
        assertEquals(
            expected = tasks[0].end.toLocalDateTime(timeZone = TimeZone.UTC).time,
            actual = end.time,
        )
        assertFalse(picked.picker!!.calendarOpen)
    }

    @Test
    fun aDayOutsideTheAllowedDatesIsIgnored() {
        val state = editing(index = 0).withEditor {
            withPickerToggled(
                target = PickerTarget.End,
                zone = TimeZone.UTC,
            )
        }
        val dayBeforeTheStart = LocalDate(
            year = 2026,
            month = 11,
            day = 26,
        )
        assertSame(
            expected = state,
            actual = state.withDatePicked(date = dayBeforeTheStart),
        )
    }

    @Test
    fun aPickedStartTimeMovesTheTaskAndKeepsItsLength() {
        val state = editing(index = 0).withEditor {
            withPickerToggled(
                target = PickerTarget.Start,
                zone = TimeZone.UTC,
            )
        }
        val draft = state.withTimePicked(time = tasks[0].start + 2.hours).editor!!.draft
        assertEquals(
            expected = tasks[0].start + 2.hours,
            actual = draft.start,
        )
        assertEquals(
            expected = tasks[0].duration,
            actual = draft.duration,
        )
        val withoutPicker = editing(index = 0)
        assertSame(
            expected = withoutPicker,
            actual = withoutPicker.withTimePicked(time = tasks[0].start + 2.hours),
        )
    }

    @Test
    fun submitNeedsATitleTrimsItInsertsTheDraftAndAsksToRevealIt() {
        val created = stateIn(mode = ScreenMode.Selected(taskId = tasks[2].id)).withNewDraftAround(
            around = tenForty,
            draftId = "new",
        )
        assertSame(
            expected = created,
            actual = created.withEditorSubmitted(reveal = reveal),
        )
        val submitted = created
            .withEditor { copy(draft = draft.copy(title = "  Retro notes ")) }
            .withEditorSubmitted(reveal = reveal)
        val added = submitted.tasks[3]
        assertEquals(
            expected = "Retro notes",
            actual = added.title,
        )
        assertEquals(
            expected = "new",
            actual = added.id,
        )
        assertEquals(
            expected = ScreenMode.Selected(taskId = "new"),
            actual = submitted.mode,
        )
        assertEquals(
            expected = reveal,
            actual = submitted.reveal,
        )
    }

    @Test
    fun submittingAnEditReplacesTheTaskInPlace() {
        val submitted = editing(index = 1)
            .withEditor { copy(draft = draft.copy(title = "Renamed")) }
            .withEditorSubmitted(reveal = reveal)
        assertEquals(
            expected = tasks.size,
            actual = submitted.tasks.size,
        )
        assertEquals(
            expected = "Renamed",
            actual = submitted.tasks[1].title,
        )
    }

    @Test
    fun cancellingDropsTheDraftAndReturnsToWhatWasOpen() {
        assertEquals(
            expected = ScreenMode.Idle,
            actual = creating().withEditorCancelled().mode,
        )
        val cancelledEdit = editing(index = 0)
            .withEditor { copy(draft = draft.copy(title = "Renamed")) }
            .withEditorCancelled()
        assertEquals(
            expected = ScreenMode.Selected(taskId = tasks[0].id),
            actual = cancelledEdit.mode,
        )
        assertEquals(
            expected = tasks,
            actual = cancelledEdit.tasksWithLiveDraft,
        )
    }
}
