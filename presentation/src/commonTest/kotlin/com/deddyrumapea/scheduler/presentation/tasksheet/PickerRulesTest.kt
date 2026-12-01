package com.deddyrumapea.scheduler.presentation.tasksheet

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.scheduler.SchedulerUiState
import com.deddyrumapea.scheduler.presentation.scheduler.ScreenMode
import com.deddyrumapea.scheduler.presentation.testTasks
import com.deddyrumapea.scheduler.presentation.testUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class PickerRulesTest {

    private val tasks = testTasks(count = 4)
    private val zone = TimeZone.UTC
    private val november27 = LocalDate(
        year = 2026,
        month = 11,
        day = 27,
    )
    private val firstRangeDay = LocalDate(
        year = 2026,
        month = 10,
        day = 26,
    )
    private val lastRangeDay = LocalDate(
        year = 2027,
        month = 2,
        day = 28,
    )

    private fun stateWith(config: TimelineConfig): SchedulerUiState = testUiState(
        tasks = tasks,
        mode = ScreenMode.Idle,
        config = config,
    )

    private fun SchedulerUiState.withPickerOpen(
        taskIndex: Int,
        target: PickerTarget,
    ): SchedulerUiState = withEditorOpenedFor(taskId = tasks[taskIndex].id).withEditor {
        withPickerToggled(
            target = target,
            zone = zone,
        )
    }

    private fun editorFor(
        draft: Task,
        target: PickerTarget,
    ) = TaskEditor(
        draft = draft,
        original = draft,
        draftRow = 0,
        picker = PickerState(
            target = target,
            calendarOpen = false,
            month = firstOfMonth(date = lastRangeDay),
        ),
        title = TitleInput(
            focused = false,
            keyboardUp = false,
            keyboardShownSinceFocus = false,
            hasHadFocus = false,
        ),
    )

    @Test
    fun theStartCanBeAnyDayInTheRangeButTheEndNotBeforeTheStartDay() {
        val state = stateWith(config = TimelineConfig.Default)
        val editor = state.withEditorOpenedFor(taskId = tasks[0].id).editor!!
        assertEquals(
            expected = firstRangeDay..lastRangeDay,
            actual = editor.allowedDates(
                target = PickerTarget.Start,
                range = state.range,
                zone = zone,
            ),
        )
        assertEquals(
            expected = november27..lastRangeDay,
            actual = editor.allowedDates(
                target = PickerTarget.End,
                range = state.range,
                zone = zone,
            ),
        )
    }

    @Test
    fun theEndWheelStartsOneSnapStepAfterTheStart() {
        val picker = stateWith(config = TimelineConfig.Default)
            .withPickerOpen(
                taskIndex = 0,
                target = PickerTarget.End,
            )
            .picker!!
        assertTrue(picker.showsTimeWheel)
        assertEquals(
            expected = november27,
            actual = picker.date,
        )
        assertEquals(
            expected = tasks[0].start + 15.minutes,
            actual = picker.validTimeOptions.first(),
        )
        assertEquals(
            expected = Instant.parse(input = "2026-11-27T23:45:00Z"),
            actual = picker.validTimeOptions.last(),
        )
    }

    @Test
    fun theStartWheelOffersOnlyStartsThatKeepTheWholeTaskInRange() {
        val state = stateWith(config = TimelineConfig.Default)
        val lastHourOfRange = Task(
            id = "late",
            title = "Late",
            start = state.range.end - 2.hours,
            end = state.range.end,
            hue = tasks[0].hue,
        )
        val picker = editorFor(
            draft = lastHourOfRange,
            target = PickerTarget.Start,
        ).pickerUi(
            config = state.config,
            range = state.range,
            zone = zone,
        )!!
        assertEquals(
            expected = lastRangeDay,
            actual = picker.date,
        )
        assertEquals(
            expected = state.range.end - 2.hours,
            actual = picker.validTimeOptions.last(),
        )
        assertEquals(
            expected = 22 * 4 + 1,
            actual = picker.validTimeOptions.size,
        )
        assertFalse(picker.canShowNextMonth)
        assertTrue(picker.canShowPreviousMonth)
    }

    @Test
    fun withSnapOffTheWheelStepsInFiveMinutes() {
        val picker = stateWith(config = TimelineConfig.Default.withSnap(step = null))
            .withPickerOpen(
                taskIndex = 0,
                target = PickerTarget.Start,
            )
            .picker!!
        val options = picker.validTimeOptions
        assertEquals(
            expected = 5.minutes,
            actual = options[1] - options[0],
        )
        assertEquals(
            expected = 288,
            actual = options.size,
        )
    }

    @Test
    fun onAWeekGridTheCalendarAloneIsTheChoice() {
        val state = stateWith(config = TimelineConfig.defaultFor(scale = TimeScale.Week)).withPickerOpen(
            taskIndex = 0,
            target = PickerTarget.Start,
        )
        val picker = state.picker!!
        assertFalse(picker.showsTimeWheel)
        assertTrue(picker.calendarOpen)
        assertTrue(picker.validTimeOptions.isEmpty())
        val december3 = LocalDate(
            year = 2026,
            month = 12,
            day = 3,
        )
        val picked = state.withDatePicked(date = december3)
        assertEquals(
            expected = Instant.parse(input = "2026-12-03T00:00:00Z"),
            actual = picked.editor!!.draft.start,
            message = "a whole day snap puts the start on midnight",
        )
        assertTrue(
            actual = picked.picker!!.calendarOpen,
            message = "without a wheel the calendar stays open",
        )
    }

    @Test
    fun aPickedEndBeforeTheStartKeepsOneSnapStep() {
        val state = stateWith(config = TimelineConfig.Default).withPickerOpen(
            taskIndex = 0,
            target = PickerTarget.End,
        )
        val draft = state.withTimePicked(time = tasks[0].start - 3.hours).editor!!.draft
        assertEquals(
            expected = tasks[0].start,
            actual = draft.start,
        )
        assertEquals(
            expected = 15.minutes,
            actual = draft.duration,
        )
    }

    @Test
    fun aPickedEndSnapsToTheGrid() {
        val state = stateWith(config = TimelineConfig.Default).withPickerOpen(
            taskIndex = 0,
            target = PickerTarget.End,
        )
        val draft = state.withTimePicked(time = tasks[0].end + 52.minutes).editor!!.draft
        assertEquals(
            expected = tasks[0].end + 45.minutes,
            actual = draft.end,
        )
    }

    @Test
    fun aPickedStartDayNearTheRangeEndKeepsTheTaskInside() {
        val state = stateWith(config = TimelineConfig.Default).withPickerOpen(
            taskIndex = 0,
            target = PickerTarget.Start,
        )
        val draft = state.withDatePicked(date = lastRangeDay).editor!!.draft
        assertEquals(
            expected = Instant.parse(input = "2027-02-28T10:30:00Z"),
            actual = draft.start,
        )
        val lateTask = state.withEditor {
            copy(
                draft = draft.copy(
                    start = draft.start + 13.hours,
                    end = draft.end + 13.hours,
                ),
            )
        }
        assertEquals(
            expected = state.range.end,
            actual = lateTask.withDatePicked(date = lastRangeDay).editor!!.draft.end,
        )
    }

    @Test
    fun monthsPageAcrossYears() {
        val december = PickerState(
            target = PickerTarget.Start,
            calendarOpen = true,
            month = LocalDate(
                year = 2026,
                month = 12,
                day = 1,
            ),
        )
        assertEquals(
            expected = LocalDate(
                year = 2027,
                month = 1,
                day = 1,
            ),
            actual = december.shiftedMonth(by = 1).month,
        )
        assertEquals(
            expected = LocalDate(
                year = 2026,
                month = 9,
                day = 1,
            ),
            actual = december.shiftedMonth(by = -3).month,
        )
        assertEquals(
            expected = december,
            actual = december.shiftedMonth(by = 0),
        )
    }

    @Test
    fun monthPagingStopsAtTheFirstAllowedMonth() {
        var state = stateWith(config = TimelineConfig.Default).withPickerOpen(
            taskIndex = 0,
            target = PickerTarget.Start,
        )
        repeat(12) { state = state.withMonthShown(by = -1) }
        val first = state.picker!!
        assertFalse(first.canShowPreviousMonth)
        assertEquals(
            expected = firstOfMonth(date = firstRangeDay),
            actual = first.month,
        )
    }

    @Test
    fun thereIsNoPickerWithoutAnOpenOne() {
        val state = stateWith(config = TimelineConfig.Default)
        assertNull(state.picker)
        assertNull(state.withEditorOpenedFor(taskId = tasks[0].id).picker)
        assertSame(
            expected = state,
            actual = state.withMonthShown(by = 1),
        )
        assertSame(
            expected = state,
            actual = state.withDatePicked(date = november27),
        )
    }

    @Test
    fun firstOfMonthKeepsYearAndMonth() {
        assertEquals(
            expected = LocalDate(
                year = 2027,
                month = 2,
                day = 1,
            ),
            actual = firstOfMonth(date = lastRangeDay),
        )
    }

    @Test
    fun pickingAnEndForTheLastDayOfTheRangeOnAWeekSnapStopsAtTheRangeEnd() {
        val lastDay = Task(
            id = "last",
            title = "Last day",
            start = Instant.parse(input = "2027-02-28T00:00:00Z"),
            end = Instant.parse(input = "2027-03-01T00:00:00Z"),
            hue = tasks[0].hue,
        )
        val state = testUiState(
            tasks = listOf(lastDay),
            mode = ScreenMode.Idle,
            config = TimelineConfig.defaultFor(scale = TimeScale.Week).withSnap(step = 7.days),
        )
            .withEditorOpenedFor(taskId = lastDay.id)
            .withEditor {
                withPickerToggled(
                    target = PickerTarget.End,
                    zone = zone,
                )
            }
        assertEquals(
            expected = state.range.end,
            actual = lastDay.end,
        )
        val picked = state.withDatePicked(date = lastRangeDay).editor!!.draft
        assertEquals(
            expected = lastDay.start,
            actual = picked.start,
        )
        assertEquals(
            expected = state.range.end,
            actual = picked.end,
        )
    }
}
