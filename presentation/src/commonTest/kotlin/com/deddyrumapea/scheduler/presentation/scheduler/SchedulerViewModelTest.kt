package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.repository.Schedule
import com.deddyrumapea.scheduler.domain.repository.ScheduleRepository
import com.deddyrumapea.scheduler.presentation.tasksheet.PickerTarget
import com.deddyrumapea.scheduler.presentation.tasksheet.firstOfMonth
import com.deddyrumapea.scheduler.presentation.timeline.AccessibilityNudge
import com.deddyrumapea.scheduler.presentation.timeline.DragMode
import com.deddyrumapea.scheduler.presentation.timeline.DragOutcome
import com.deddyrumapea.scheduler.presentation.undo.UndoWindowMillis
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class SchedulerViewModelTest {

    private val now = Instant.parse(input = "2026-11-27T10:40:00Z")
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private class RecordingRepository(var scheduleOrNullToFailLoad: Schedule?) : ScheduleRepository {
        val saved = mutableListOf<Schedule>()
        override suspend fun loadOrSeed(): Schedule = scheduleOrNullToFailLoad ?: error("disk on fire")
        override suspend fun save(schedule: Schedule) {
            saved += schedule
        }
    }

    private val quarterHourAlignedStart = Instant.parse(input = "2026-11-27T10:30:00Z")
    private val tasks = List(size = 8) { i ->
        Task(
            id = "t$i",
            title = "Task $i",
            start = quarterHourAlignedStart + (i * 30).minutes,
            end = quarterHourAlignedStart + (i * 30 + 60).minutes,
            hue = TaskHue.entries[i % 5],
        )
    }
    private lateinit var repository: RecordingRepository
    private lateinit var dispatcher: TestDispatcher

    private val defaultZoomPxPerMs = DefaultZoomPxPerHourAtDensityOne / MillisPerHour

    @BeforeTest
    fun setUp() {
        runViewModelScopeEagerlySoEachTestStartsLoaded()
        repository = RecordingRepository(
            scheduleOrNullToFailLoad = Schedule(
                tasks = tasks,
                config = TimelineConfig.Default,
            ),
        )
    }

    private fun runViewModelScopeEagerlySoEachTestStartsLoaded() {
        dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher = dispatcher)
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun vm() = SchedulerViewModel(
        repository = repository,
        clock = clock,
        timeZone = TimeZone.UTC,
    )

    @Test
    fun loadsTheSavedScheduleAndSavesCommittedChanges() {
        val vm = vm()
        assertTrue(vm.uiState.hasLoadedSchedule)
        assertEquals(
            expected = tasks,
            actual = vm.uiState.tasks,
        )
        vm.startCreate(around = now)
        vm.setTitle(title = "Draft only")
        assertTrue(
            actual = repository.saved.isEmpty(),
            message = "drafts are not saved",
        )
        assertTrue(vm.submitEditor())
        assertEquals(
            expected = vm.uiState.tasks,
            actual = repository.saved.last().tasks,
        )
    }

    @Test
    fun aFailedLoadStartsEmptyVisiblyAndNeverSaves() {
        repository.scheduleOrNullToFailLoad = null
        val vm = vm()
        assertTrue(vm.uiState.hasLoadedSchedule)
        assertTrue(vm.uiState.runsInMemoryOnly)
        assertTrue(vm.uiState.tasks.isEmpty())
        vm.startCreate(around = now)
        vm.setTitle(title = "New")
        vm.submitEditor()
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun cancellingACreateLeavesNothingBehind() {
        val vm = vm()
        vm.startCreate(around = now)
        assertEquals(
            expected = tasks.size + 1,
            actual = vm.uiState.tasksWithLiveDraft.size,
        )
        vm.cancelEditor()
        assertEquals(
            expected = tasks,
            actual = vm.uiState.tasks,
        )
        assertEquals(
            expected = ScreenMode.Idle,
            actual = vm.uiState.mode,
        )
    }

    @Test
    fun addNeedsATitleInsertsBelowSelectionAndAsksToRevealIt() {
        val vm = vm()
        vm.select(id = tasks[2].id)
        vm.startCreate(around = now)
        assertFalse(vm.submitEditor())
        vm.setTitle(title = "  Retro notes ")
        assertTrue(vm.submitEditor())
        val added = vm.uiState.tasks[3]
        assertEquals(
            expected = "Retro notes",
            actual = added.title,
        )
        assertEquals(
            expected = 1.hours,
            actual = added.duration,
        )
        assertEquals(
            expected = ScreenMode.Selected(taskId = added.id),
            actual = vm.uiState.mode,
        )
        val reveal = assertNotNull(vm.uiState.reveal)
        assertEquals(
            expected = added.id,
            actual = reveal.taskId,
        )
        vm.onRevealHandled(request = reveal)
        assertNull(vm.uiState.reveal)
    }

    @Test
    fun editPreviewsLiveAndCancelRestores() {
        val vm = vm()
        vm.startEdit(id = tasks[0].id)
        vm.setTitle(title = "Renamed")
        assertEquals(
            expected = "Renamed",
            actual = vm.uiState.tasksWithLiveDraft[0].title,
        )
        assertEquals(
            expected = tasks[0].title,
            actual = vm.uiState.tasks[0].title,
        )
        vm.cancelEditor()
        assertEquals(
            expected = tasks[0],
            actual = vm.uiState.tasksWithLiveDraft[0],
        )
        assertEquals(
            expected = ScreenMode.Selected(taskId = tasks[0].id),
            actual = vm.uiState.mode,
        )
    }

    @Test
    fun undoPutsTheTaskBackInPlaceAndTheOfferExpires() {
        val vm = vm()
        assertTrue(vm.delete(id = tasks[4].id))
        assertEquals(
            expected = tasks.size - 1,
            actual = vm.uiState.tasks.size,
        )
        assertEquals(
            expected = tasks[4],
            actual = vm.uiState.undoableDeletion?.task,
        )
        vm.undoDelete()
        assertEquals(
            expected = tasks,
            actual = vm.uiState.tasks,
        )
        assertNull(vm.uiState.undoableDeletion)

        vm.delete(id = tasks[1].id)
        dispatcher.scheduler.advanceTimeBy(delayTimeMillis = UndoWindowMillis + 1L)
        assertNull(
            actual = vm.uiState.undoableDeletion,
            message = "the offer is withdrawn after the countdown",
        )
    }

    @Test
    fun duplicateGoesInTheRowBelow() {
        val vm = vm()
        vm.duplicate(id = tasks[1].id)
        val duplicate = vm.uiState.tasks[2]
        assertEquals(
            expected = tasks[1].title,
            actual = duplicate.title,
        )
        assertEquals(
            expected = tasks[1].start,
            actual = duplicate.start,
        )
        assertEquals(
            expected = ScreenMode.Selected(taskId = duplicate.id),
            actual = vm.uiState.mode,
        )
    }

    @Test
    fun undoWhileAddingKeepsTheDraftBetweenTheSameRows() {
        val vm = vm()
        vm.delete(id = tasks[1].id)
        vm.select(id = tasks[3].id)
        vm.startCreate(around = now)
        vm.undoDelete()
        assertTrue(
            actual = vm.uiState.mode is ScreenMode.Editing,
            message = "undo doesn't close the sheet",
        )
        val rows = vm.uiState.tasksWithLiveDraft.map { it.id }
        assertEquals(
            expected = rows.indexOf(tasks[3].id) + 1,
            actual = rows.indexOf(vm.uiState.editor!!.draft.id),
        )
    }

    @Test
    fun deletingARowAboveTheDraftKeepsItsPlace() {
        val vm = vm()
        vm.select(id = tasks[4].id)
        vm.startCreate(around = now)
        vm.delete(id = tasks[0].id)
        val rows = vm.uiState.tasksWithLiveDraft.map { it.id }
        assertEquals(
            expected = rows.indexOf(tasks[4].id) + 1,
            actual = rows.indexOf(vm.uiState.editor!!.draft.id),
        )
    }

    @Test
    fun aMoveSnapsTicksAndCommitsOnDrop() {
        val vm = vm()
        vm.startDrag(
            mode = DragMode.Move,
            task = tasks[2],
            downViewportX = 100f,
        )
        assertEquals(
            expected = tasks[2].id,
            actual = vm.uiState.selectedId,
            message = "lifting a bar selects it",
        )
        vm.dragBy(
            dxPx = 72f,
            pxPerMs = defaultZoomPxPerMs,
        )
        val session = vm.uiState.session!!
        assertEquals(
            expected = tasks[2].start + 1.hours,
            actual = session.preview.start,
        )
        assertTrue(session.snapStepsCrossed > 0)
        assertEquals(
            expected = tasks[2],
            actual = vm.uiState.tasks[2],
            message = "nothing is committed mid-drag",
        )
        assertEquals(
            expected = DragOutcome.Committed,
            actual = vm.endDrag(),
        )
        assertEquals(
            expected = tasks[2].start + 1.hours,
            actual = vm.uiState.tasks[2].start,
        )
        assertEquals(
            expected = ScreenMode.Selected(taskId = tasks[2].id),
            actual = vm.uiState.mode,
        )
    }

    @Test
    fun aDropThatChangedNothingAndACancelCommitNothing() {
        val vm = vm()
        vm.startDrag(
            mode = DragMode.ResizeEnd,
            task = tasks[1],
            downViewportX = 0f,
        )
        assertEquals(
            expected = DragOutcome.Unchanged,
            actual = vm.endDrag(),
        )
        vm.startDrag(
            mode = DragMode.Move,
            task = tasks[1],
            downViewportX = 0f,
        )
        vm.dragBy(
            dxPx = 200f,
            pxPerMs = defaultZoomPxPerMs,
        )
        vm.stepBack()
        assertEquals(
            expected = tasks,
            actual = vm.uiState.tasks,
        )
        assertEquals(
            expected = ScreenMode.Selected(taskId = tasks[1].id),
            actual = vm.uiState.mode,
        )
        assertEquals(
            expected = DragOutcome.None,
            actual = vm.endDrag(),
            message = "lifting the finger after back does nothing",
        )
    }

    @Test
    fun drawingOpensTheSheetBelowTheRowItWasDrawnIn() {
        val vm = vm()
        vm.startDraw(
            at = now,
            row = 0,
            downViewportX = 50f,
        )
        vm.dragBy(
            dxPx = 144f,
            pxPerMs = defaultZoomPxPerMs,
        )
        assertEquals(
            expected = DragOutcome.Drawn,
            actual = vm.endDrag(),
        )
        val editor = vm.uiState.editor!!
        assertEquals(
            expected = 1,
            actual = editor.draftRow,
        )
        assertEquals(
            expected = 2.hours,
            actual = editor.draft.duration,
        )
        vm.cancelEditor()
        vm.startDraw(
            at = now,
            row = 99,
            downViewportX = 50f,
        )
        vm.cancelDrag()
        assertEquals(
            expected = ScreenMode.Idle,
            actual = vm.uiState.mode,
            message = "a cancelled draw leaves nothing selected",
        )
    }

    @Test
    fun noDragOrSelectionChangeUnderTheSheet() {
        val vm = vm()
        vm.startEdit(id = tasks[5].id)
        vm.startDrag(
            mode = DragMode.Move,
            task = tasks[1],
            downViewportX = 0f,
        )
        vm.select(id = tasks[1].id)
        assertEquals(
            expected = tasks[5].id,
            actual = (vm.uiState.mode as ScreenMode.Editing).editor.draft.id,
        )
    }

    @Test
    fun backStepsOutOneLayerAtATime() {
        val vm = vm()
        vm.startEdit(id = tasks[0].id)
        vm.stepBack()
        assertEquals(
            expected = ScreenMode.Selected(taskId = tasks[0].id),
            actual = vm.uiState.mode,
        )
        vm.stepBack()
        assertEquals(
            expected = ScreenMode.Idle,
            actual = vm.uiState.mode,
        )
    }

    @Test
    fun nudgeMovesByOneSnapStep() {
        val vm = vm()
        vm.nudge(
            id = tasks[0].id,
            nudge = AccessibilityNudge.Later,
        )
        assertEquals(
            expected = tasks[0].start + 15.minutes,
            actual = vm.uiState.tasks[0].start,
        )
        vm.nudge(
            id = tasks[0].id,
            nudge = AccessibilityNudge.Extend,
        )
        assertEquals(
            expected = tasks[0].duration + 15.minutes,
            actual = vm.uiState.tasks[0].duration,
        )
    }

    @Test
    fun theTitlePhaseDecidesWhenTheSheetIsCompact() {
        val vm = vm()
        vm.startCreate(around = now)
        assertTrue(
            actual = vm.uiState.editor!!.isSheetCompact,
            message = "a new task opens compact, before the keyboard arrives",
        )
        vm.onTitleFocusChanged(focused = false)
        assertTrue(
            actual = vm.uiState.editor!!.isSheetCompact,
            message = "the first-frame unfocused report is ignored",
        )
        vm.onTitleFocusChanged(focused = true)
        vm.onKeyboardChanged(up = true)
        assertTrue(vm.uiState.editor!!.isSheetCompact)
        vm.onKeyboardChanged(up = false)
        assertFalse(
            actual = vm.uiState.editor!!.isSheetCompact,
            message = "the sheet expands once the keyboard has gone",
        )
        vm.togglePicker(target = PickerTarget.Start)
        vm.onTitleFocusChanged(focused = true)
        assertNull(
            actual = vm.uiState.editor!!.picker,
            message = "focusing the title closes the picker",
        )
    }

    @Test
    fun theStartPickerMovesTheTaskAndKeepsItsLength() {
        val vm = vm()
        vm.startEdit(id = tasks[0].id)
        vm.togglePicker(target = PickerTarget.Start)
        val picker = vm.uiState.picker!!
        assertTrue(picker.showsTimeWheel)
        assertEquals(
            expected = 96,
            actual = picker.validTimeOptions.size,
            message = "every quarter hour of the day",
        )
        vm.pickTime(time = tasks[0].start + 2.hours)
        val draft = vm.uiState.editor!!.draft
        assertEquals(
            expected = tasks[0].start + 2.hours,
            actual = draft.start,
        )
        assertEquals(
            expected = tasks[0].duration,
            actual = draft.duration,
        )
        vm.togglePicker(target = PickerTarget.Start)
        assertNull(vm.uiState.picker)
    }

    @Test
    fun theCalendarPicksADayAndPagesWithinTheRange() {
        val vm = vm()
        vm.startEdit(id = tasks[0].id)
        vm.togglePicker(target = PickerTarget.End)
        vm.toggleCalendar()
        assertTrue(vm.uiState.picker!!.calendarOpen)
        val endTime = tasks[0].end.toLocalDateTime(timeZone = TimeZone.UTC).time
        val pickedDay = LocalDate(
            year = 2026,
            month = 12,
            day = 3,
        )
        vm.pickDate(date = pickedDay)
        val picked = vm.uiState.editor!!.draft.end.toLocalDateTime(timeZone = TimeZone.UTC)
        assertEquals(
            expected = pickedDay,
            actual = picked.date,
        )
        assertEquals(
            expected = endTime,
            actual = picked.time,
            message = "a new day keeps the time of day",
        )
        assertFalse(
            actual = vm.uiState.picker!!.calendarOpen,
            message = "with a wheel, a pick goes back to it",
        )

        vm.toggleCalendar()
        repeat(12) { vm.showMonth(by = 1) }
        val last = vm.uiState.picker!!
        assertFalse(last.canShowNextMonth)
        assertTrue(last.month <= firstOfMonth(date = last.allowed.endInclusive))
    }

    @Test
    fun settingsOpenAndClose() {
        val vm = vm()
        vm.openSettings()
        assertTrue(vm.uiState.showSettings)
        vm.closeSettings()
        assertFalse(vm.uiState.showSettings)
    }

    @Test
    fun configChangesAreClampedAndSaved() {
        val vm = vm()
        vm.setTimeScale(scale = TimeScale.Day)
        assertEquals(
            expected = TimelineConfig.defaultFor(scale = TimeScale.Day),
            actual = vm.uiState.config,
        )
        assertEquals(
            expected = vm.uiState.config,
            actual = repository.saved.last().config,
        )
        vm.setUnitWidth(width = 500.dp)
        vm.setRowHeight(height = 10.dp)
        assertEquals(
            expected = TimelineConfig.MaxUnitWidthDp,
            actual = repository.saved.last().config.unitWidthDp,
        )
        assertEquals(
            expected = TimelineConfig.RowHeightCompactDp,
            actual = repository.saved.last().config.rowHeightDp,
        )
        vm.cycleSnap()
        assertEquals(
            expected = 6.hours,
            actual = vm.uiState.config.snap,
        )
        vm.setSnap(step = null)
        assertNull(vm.uiState.config.snap)
        vm.resetConfig()
        assertEquals(
            expected = TimelineConfig.Default,
            actual = repository.saved.last().config,
        )
    }

    @Test
    fun browsingAloneSavesNothing() {
        val vm = vm()
        vm.select(id = tasks[1].id)
        vm.openSettings()
        vm.startDrag(
            mode = DragMode.Move,
            task = tasks[1],
            downViewportX = 0f,
        )
        vm.dragBy(
            dxPx = 72f,
            pxPerMs = defaultZoomPxPerMs,
        )
        vm.cancelDrag()
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun nothingChangesBeforeTheScheduleHasLoaded() {
        Dispatchers.setMain(dispatcher = StandardTestDispatcher())
        val vm = vm()
        assertFalse(vm.uiState.hasLoadedSchedule)
        vm.select(id = tasks[0].id)
        vm.startCreate(around = now)
        vm.setTimeScale(scale = TimeScale.Week)
        assertEquals(
            expected = ScreenMode.Idle,
            actual = vm.uiState.mode,
        )
        assertEquals(
            expected = TimelineConfig.Default,
            actual = vm.uiState.config,
        )
    }

    @Test
    fun aFailedSaveDoesNotStopLaterSaves() {
        var attempts = 0
        val saved = mutableListOf<Schedule>()
        val flakyRepository = object : ScheduleRepository {
            override suspend fun loadOrSeed(): Schedule = Schedule(
                tasks = tasks,
                config = TimelineConfig.Default,
            )

            override suspend fun save(schedule: Schedule) {
                attempts++
                if (attempts == 1) error("disk full")
                saved += schedule
            }
        }
        val vm = SchedulerViewModel(
            repository = flakyRepository,
            clock = clock,
            timeZone = TimeZone.UTC,
        )
        vm.cycleHue(id = tasks[0].id)
        vm.cycleHue(id = tasks[1].id)
        assertEquals(
            expected = 2,
            actual = attempts,
        )
        assertEquals(
            expected = vm.uiState.tasks,
            actual = saved.single().tasks,
        )
    }

    @Test
    fun aSecondDeletionRestartsTheUndoCountdown() {
        val vm = vm()
        vm.delete(id = tasks[1].id)
        dispatcher.scheduler.advanceTimeBy(delayTimeMillis = UndoWindowMillis - 1_000L)
        vm.delete(id = tasks[2].id)
        dispatcher.scheduler.advanceTimeBy(delayTimeMillis = UndoWindowMillis - 1_000L)
        assertEquals(
            expected = tasks[2],
            actual = vm.uiState.undoableDeletion?.task,
            message = "the first timer must not withdraw the second offer",
        )
        dispatcher.scheduler.advanceTimeBy(delayTimeMillis = 2_000L)
        assertNull(vm.uiState.undoableDeletion)
    }

    @Test
    fun deletingAnUnknownTaskOrUndoingNothingChangesNothing() {
        val vm = vm()
        assertFalse(vm.delete(id = "missing"))
        val before = vm.uiState
        vm.undoDelete()
        assertSame(
            expected = before,
            actual = vm.uiState,
        )
        vm.duplicate(id = "missing")
        assertSame(
            expected = before,
            actual = vm.uiState,
        )
    }

    @Test
    fun anOlderRevealDoesNotClearANewerOne() {
        val vm = vm()
        vm.duplicate(id = tasks[0].id)
        val first = assertNotNull(vm.uiState.reveal)
        vm.duplicate(id = tasks[1].id)
        val second = assertNotNull(vm.uiState.reveal)
        vm.onRevealHandled(request = first)
        assertEquals(
            expected = second,
            actual = vm.uiState.reveal,
        )
    }

    @Test
    fun theClockTicksOnEachMinuteBoundary() {
        var current = Instant.parse(input = "2026-11-27T10:40:30Z")
        val movingClock = object : Clock {
            override fun now(): Instant = current
        }
        val vm = SchedulerViewModel(
            repository = repository,
            clock = movingClock,
            timeZone = TimeZone.UTC,
        )
        current = Instant.parse(input = "2026-11-27T10:41:00Z")
        dispatcher.scheduler.advanceTimeBy(delayTimeMillis = 29_000L)
        assertEquals(
            expected = Instant.parse(input = "2026-11-27T10:40:30Z"),
            actual = vm.uiState.now,
        )
        dispatcher.scheduler.advanceTimeBy(delayTimeMillis = 1_001L)
        assertEquals(
            expected = current,
            actual = vm.uiState.now,
        )
    }

    private companion object {
        const val DefaultZoomPxPerHourAtDensityOne = 72.0
        const val MillisPerHour = 3_600_000
    }
}
