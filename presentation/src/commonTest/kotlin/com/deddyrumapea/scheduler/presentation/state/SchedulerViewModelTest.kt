package com.deddyrumapea.scheduler.presentation.state

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.repository.Schedule
import com.deddyrumapea.scheduler.domain.repository.ScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SchedulerViewModelTest {

    private val now = Instant.parse("2026-11-27T10:40:00Z")
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    /** In-memory repository. Records saves, and can fail to load. */
    private class FakeRepository(var schedule: Schedule?) : ScheduleRepository {
        val saved = mutableListOf<Schedule>()
        override suspend fun load(): Schedule = schedule ?: error("disk on fire")
        override suspend fun save(schedule: Schedule) {
            saved += schedule
        }
    }

    /** On the 15 minute grid, so the snapping rules leave untouched times alone. */
    private val gridStart = Instant.parse("2026-11-27T10:30:00Z")
    private val tasks = List(8) { i ->
        Task("t$i", "Task $i", gridStart + (i * 30).minutes, gridStart + (i * 30 + 60).minutes, TaskHue.entries[i % 5])
    }
    private lateinit var repository: FakeRepository
    private lateinit var dispatcher: TestDispatcher

    /** 72 px per hour, the default zoom at density 1. */
    private val pxPerMs = 72.0 / 3_600_000

    // viewModelScope runs on Main. Unconfined runs the load at once, so each test starts loaded.
    @BeforeTest
    fun setUp() {
        dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        repository = FakeRepository(Schedule(tasks, TimelineConfig()))
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun vm() = SchedulerViewModel(repository, clock, TimeZone.UTC)

    // Loading and saving

    @Test
    fun loadsTheSavedScheduleAndSavesCommittedChanges() {
        val vm = vm()
        assertTrue(vm.uiState.loaded)
        assertEquals(tasks, vm.uiState.tasks)
        vm.startCreate(now)
        vm.setTitle("Draft only")
        assertTrue(repository.saved.isEmpty(), "drafts are not saved")
        assertTrue(vm.submitEditor())
        assertEquals(vm.uiState.tasks, repository.saved.last().tasks)
    }

    @Test
    fun aFailedLoadStartsEmptyVisiblyAndNeverSaves() {
        repository.schedule = null
        val vm = vm()
        assertTrue(vm.uiState.loaded)
        assertTrue(vm.uiState.storageUnavailable)
        assertTrue(vm.uiState.tasks.isEmpty())
        vm.startCreate(now)
        vm.setTitle("New")
        vm.submitEditor()
        assertTrue(repository.saved.isEmpty())
    }

    // Create, edit, delete

    @Test
    fun cancellingACreateLeavesNothingBehind() {
        val vm = vm()
        vm.startCreate(now)
        assertEquals(tasks.size + 1, vm.uiState.visibleTasks.size)
        vm.cancelEditor()
        assertEquals(tasks, vm.uiState.tasks)
        assertEquals(ScreenMode.Idle, vm.uiState.mode)
    }

    @Test
    fun addNeedsATitleInsertsBelowSelectionAndAsksToRevealIt() {
        val vm = vm()
        vm.select(tasks[2].id)
        vm.startCreate(now)
        assertFalse(vm.submitEditor())
        vm.setTitle("  Retro notes ")
        assertTrue(vm.submitEditor())
        val added = vm.uiState.tasks[3]
        assertEquals("Retro notes", added.title)
        assertEquals(1.hours, added.duration)
        assertEquals(ScreenMode.Selected(added.id), vm.uiState.mode)
        val reveal = assertNotNull(vm.uiState.reveal)
        assertEquals(added.id, reveal.taskId)
        vm.onRevealHandled(reveal)
        assertNull(vm.uiState.reveal)
    }

    @Test
    fun editPreviewsLiveAndCancelRestores() {
        val vm = vm()
        vm.startEdit(tasks[0].id)
        vm.setTitle("Renamed")
        assertEquals("Renamed", vm.uiState.visibleTasks[0].title)
        assertEquals(tasks[0].title, vm.uiState.tasks[0].title)
        vm.cancelEditor()
        assertEquals(tasks[0], vm.uiState.visibleTasks[0])
        assertEquals(ScreenMode.Selected(tasks[0].id), vm.uiState.mode)
    }

    @Test
    fun undoPutsTheTaskBackInPlaceAndTheOfferExpires() {
        val vm = vm()
        assertTrue(vm.delete(tasks[4].id))
        assertEquals(tasks.size - 1, vm.uiState.tasks.size)
        assertEquals(tasks[4], vm.uiState.pendingUndo?.task)
        vm.undoDelete()
        assertEquals(tasks, vm.uiState.tasks)
        assertNull(vm.uiState.pendingUndo)

        vm.delete(tasks[1].id)
        dispatcher.scheduler.advanceTimeBy(UndoMillis + 1L)
        assertNull(vm.uiState.pendingUndo, "the offer is withdrawn after the countdown")
    }

    @Test
    fun duplicateGoesInTheRowBelow() {
        val vm = vm()
        vm.duplicate(tasks[1].id)
        val copy = vm.uiState.tasks[2]
        assertEquals(tasks[1].title, copy.title)
        assertEquals(tasks[1].start, copy.start)
        assertEquals(ScreenMode.Selected(copy.id), vm.uiState.mode)
    }

    @Test
    fun undoWhileAddingKeepsTheDraftBetweenTheSameRows() {
        val vm = vm()
        vm.delete(tasks[1].id)
        vm.select(tasks[3].id)
        vm.startCreate(now)
        vm.undoDelete()
        assertTrue(vm.uiState.mode is ScreenMode.Editing, "undo doesn't close the sheet")
        val rows = vm.uiState.visibleTasks.map { it.id }
        assertEquals(rows.indexOf(tasks[3].id) + 1, rows.indexOf(vm.uiState.editor!!.draft.id))
    }

    @Test
    fun deletingARowAboveTheDraftKeepsItsPlace() {
        val vm = vm()
        vm.select(tasks[4].id)
        vm.startCreate(now)
        vm.delete(tasks[0].id)
        val rows = vm.uiState.visibleTasks.map { it.id }
        assertEquals(rows.indexOf(tasks[4].id) + 1, rows.indexOf(vm.uiState.editor!!.draft.id))
    }

    // Dragging

    @Test
    fun aMoveSnapsTicksAndCommitsOnDrop() {
        val vm = vm()
        vm.startDrag(DragMode.Move, tasks[2], downViewportX = 100f)
        assertEquals(tasks[2].id, vm.uiState.selectedId, "lifting a bar selects it")
        vm.dragBy(72f, pxPerMs)
        val session = vm.uiState.session!!
        assertEquals(tasks[2].start + 1.hours, session.preview.start)
        assertTrue(session.snapTicks > 0)
        assertEquals(tasks[2], vm.uiState.tasks[2], "nothing is committed mid-drag")
        assertEquals(DragOutcome.Committed, vm.endDrag())
        assertEquals(tasks[2].start + 1.hours, vm.uiState.tasks[2].start)
        assertEquals(ScreenMode.Selected(tasks[2].id), vm.uiState.mode)
    }

    @Test
    fun aDropThatChangedNothingAndACancelCommitNothing() {
        val vm = vm()
        vm.startDrag(DragMode.ResizeEnd, tasks[1], 0f)
        assertEquals(DragOutcome.Unchanged, vm.endDrag())
        vm.startDrag(DragMode.Move, tasks[1], 0f)
        vm.dragBy(200f, pxPerMs)
        vm.stepBack()
        assertEquals(tasks, vm.uiState.tasks)
        assertEquals(ScreenMode.Selected(tasks[1].id), vm.uiState.mode)
        assertEquals(DragOutcome.None, vm.endDrag(), "lifting the finger after back does nothing")
    }

    @Test
    fun drawingOpensTheSheetBelowTheRowItWasDrawnIn() {
        val vm = vm()
        vm.startDraw(now, row = 0, downViewportX = 50f)
        vm.dragBy(144f, pxPerMs)
        assertEquals(DragOutcome.Drawn, vm.endDrag())
        val editor = vm.uiState.editor!!
        assertEquals(1, editor.index)
        assertEquals(2.hours, editor.draft.duration)
        vm.cancelEditor()
        vm.startDraw(now, row = 99, downViewportX = 50f)
        vm.cancelDrag()
        assertEquals(ScreenMode.Idle, vm.uiState.mode, "a cancelled draw leaves nothing selected")
    }

    @Test
    fun noDragOrSelectionChangeUnderTheSheet() {
        val vm = vm()
        vm.startEdit(tasks[5].id)
        vm.startDrag(DragMode.Move, tasks[1], 0f)
        vm.select(tasks[1].id)
        assertEquals(tasks[5].id, (vm.uiState.mode as ScreenMode.Editing).editor.draft.id)
    }

    @Test
    fun backStepsOutOneLayerAtATime() {
        val vm = vm()
        vm.startEdit(tasks[0].id)
        vm.stepBack()
        assertEquals(ScreenMode.Selected(tasks[0].id), vm.uiState.mode)
        vm.stepBack()
        assertEquals(ScreenMode.Idle, vm.uiState.mode)
    }

    @Test
    fun nudgeMovesByOneSnapStep() {
        val vm = vm()
        vm.nudge(tasks[0].id, Nudge.Later)
        assertEquals(tasks[0].start + 15.minutes, vm.uiState.tasks[0].start)
        vm.nudge(tasks[0].id, Nudge.Extend)
        assertEquals(tasks[0].duration + 15.minutes, vm.uiState.tasks[0].duration)
    }

    // The task sheet

    @Test
    fun theTitlePhaseDecidesWhenTheSheetIsCompact() {
        val vm = vm()
        vm.startCreate(now)
        assertTrue(vm.uiState.editor!!.compact, "a new task opens compact, before the keyboard arrives")
        vm.onTitleFocusChanged(false)
        assertTrue(vm.uiState.editor!!.compact, "the first-frame unfocused report is ignored")
        vm.onTitleFocusChanged(true)
        vm.onKeyboardChanged(true)
        assertTrue(vm.uiState.editor!!.compact)
        vm.onKeyboardChanged(false)
        assertFalse(vm.uiState.editor!!.compact, "the sheet expands once the keyboard has gone")
        vm.togglePicker(PickerTarget.Start)
        vm.onTitleFocusChanged(true)
        assertNull(vm.uiState.editor!!.picker, "focusing the title closes the picker")
    }

    @Test
    fun theStartPickerMovesTheTaskAndKeepsItsLength() {
        val vm = vm()
        vm.startEdit(tasks[0].id)
        vm.togglePicker(PickerTarget.Start)
        val picker = vm.uiState.picker!!
        assertTrue(picker.withWheel)
        assertEquals(96, picker.options.size, "every quarter hour of the day")
        vm.pickTime(tasks[0].start + 2.hours)
        val draft = vm.uiState.editor!!.draft
        assertEquals(tasks[0].start + 2.hours, draft.start)
        assertEquals(tasks[0].duration, draft.duration)
        vm.togglePicker(PickerTarget.Start)
        assertNull(vm.uiState.picker)
    }

    @Test
    fun theCalendarPicksADayAndPagesWithinTheRange() {
        val vm = vm()
        vm.startEdit(tasks[0].id)
        vm.togglePicker(PickerTarget.End)
        vm.toggleCalendar()
        assertTrue(vm.uiState.picker!!.calendarOpen)
        val endTime = tasks[0].end.toLocalDateTime(TimeZone.UTC).time
        vm.pickDate(LocalDate(2026, 12, 3))
        val picked = vm.uiState.editor!!.draft.end.toLocalDateTime(TimeZone.UTC)
        assertEquals(LocalDate(2026, 12, 3), picked.date)
        assertEquals(endTime, picked.time, "a new day keeps the time of day")
        assertFalse(vm.uiState.picker!!.calendarOpen, "with a wheel, a pick goes back to it")

        vm.toggleCalendar()
        repeat(12) { vm.showMonth(1) }
        val last = vm.uiState.picker!!
        assertFalse(last.canShowNextMonth)
        assertTrue(last.month <= LocalDate(last.allowed.endInclusive.year, last.allowed.endInclusive.month, 1))
    }

    @Test
    fun settingsOpenAndClose() {
        val vm = vm()
        vm.openSettings()
        assertTrue(vm.uiState.showSettings)
        vm.closeSettings()
        assertFalse(vm.uiState.showSettings)
    }
}
