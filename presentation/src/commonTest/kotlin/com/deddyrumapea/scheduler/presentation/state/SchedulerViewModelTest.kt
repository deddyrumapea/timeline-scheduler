package com.deddyrumapea.scheduler.presentation.state

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.repository.Schedule
import com.deddyrumapea.scheduler.domain.repository.ScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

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

    private val tasks = List(8) { i ->
        Task("t$i", "Task $i", now + (i * 30).minutes, now + (i * 30 + 60).minutes, TaskHue.entries[i % 5])
    }
    private lateinit var repository: FakeRepository

    // viewModelScope runs on Main. Unconfined runs the load at once, so each test starts loaded.
    @OptIn(ExperimentalCoroutinesApi::class)
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeRepository(Schedule(tasks, TimelineConfig()))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun vm() = SchedulerViewModel(repository, clock, TimeZone.UTC)

    @Test
    fun loadsTheSavedScheduleAndSavesCommittedChanges() {
        val vm = vm()
        assertTrue(vm.uiState.loaded)
        assertEquals(tasks, vm.uiState.tasks)
        vm.startCreate(now)
        vm.updateDraft { copy(title = "Draft only") }
        assertTrue(repository.saved.isEmpty(), "drafts are not saved")
        assertTrue(vm.submitEditor())
        assertEquals(vm.uiState.tasks, repository.saved.last().tasks)
    }

    @Test
    fun aFailedLoadStartsEmptyAndNeverSaves() {
        repository.schedule = null
        val vm = vm()
        assertTrue(vm.uiState.loaded)
        assertTrue(vm.uiState.tasks.isEmpty())
        vm.startCreate(now)
        vm.updateDraft { copy(title = "New") }
        vm.submitEditor()
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun cancellingACreateLeavesNothingBehind() {
        val vm = vm()
        val before = vm.uiState.tasks
        vm.startCreate(now)
        assertEquals(before.size + 1, vm.uiState.visibleTasks.size)
        vm.cancelEditor()
        assertEquals(before, vm.uiState.tasks)
        assertNull(vm.uiState.editor)
    }

    @Test
    fun addNeedsATitleAndInsertsBelowSelection() {
        val vm = vm()
        val selected = vm.uiState.tasks[2]
        vm.select(selected.id)
        vm.startCreate(now)
        assertFalse(vm.submitEditor())
        vm.updateDraft { copy(title = "  Retro notes ") }
        assertTrue(vm.submitEditor())
        val tasks = vm.uiState.tasks
        assertEquals("Retro notes", tasks[3].title)
        assertEquals(1.hours, tasks[3].duration)
        assertEquals(tasks[3].id, vm.uiState.selectedId)
    }

    @Test
    fun editPreviewsLiveAndCancelRestores() {
        val vm = vm()
        val task = vm.uiState.tasks[0]
        vm.startEdit(task.id)
        vm.updateDraft { copy(title = "Renamed") }
        assertEquals("Renamed", vm.uiState.visibleTasks[0].title)
        assertEquals(task.title, vm.uiState.tasks[0].title)
        vm.cancelEditor()
        assertEquals(task, vm.uiState.visibleTasks[0])
    }

    @Test
    fun deleteAndUndoPutTheTaskBackInPlace() {
        val vm = vm()
        val before = vm.uiState.tasks
        val deleted = vm.delete(before[4].id)!!
        assertEquals(before.size - 1, vm.uiState.tasks.size)
        vm.restore(deleted)
        assertEquals(before, vm.uiState.tasks)
    }

    @Test
    fun duplicateGoesInTheRowBelow() {
        val vm = vm()
        val original = vm.uiState.tasks[1]
        vm.duplicate(original.id)
        val copy = vm.uiState.tasks[2]
        assertEquals(original.title, copy.title)
        assertEquals(original.start, copy.start)
        assertEquals(copy.id, vm.uiState.selectedId)
    }

    @Test
    fun drawnBarInsertsBelowTheRowItWasDrawnIn() {
        val vm = vm()
        vm.startCreateDrawn(now, now + 2.hours, row = 0)
        assertEquals(1, vm.uiState.editor!!.index)
        vm.cancelEditor()
        vm.startCreateDrawn(now, now + 2.hours, row = 99)
        assertEquals(vm.uiState.tasks.size, vm.uiState.editor!!.index)
    }

    @Test
    fun selectionAndEditingAreOneMode() {
        val vm = vm()
        vm.select(tasks[2].id)
        assertEquals(TaskMode.Selected(tasks[2].id), vm.uiState.mode)
        vm.startEdit(tasks[5].id)
        assertEquals(tasks[5].id, vm.uiState.selectedId)
        vm.select(tasks[1].id)
        assertTrue(vm.uiState.mode is TaskMode.Editing, "tapping a bar can't change the selection under the sheet")
        vm.cancelEditor()
        assertEquals(TaskMode.Selected(tasks[5].id), vm.uiState.mode)
    }

    @Test
    fun undoWhileAddingKeepsTheDraftBetweenTheSameRows() {
        val vm = vm()
        vm.select(tasks[3].id)
        val deleted = vm.delete(tasks[1].id)!!
        vm.select(tasks[3].id)
        vm.startCreate(now)
        // The draft goes right below task 3, which is row 2 after the delete.
        assertEquals(3, vm.uiState.editor!!.index)
        vm.restore(deleted)
        assertTrue(vm.uiState.mode is TaskMode.Editing, "undo doesn't close the sheet")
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

    @Test
    fun aFailedLoadIsVisibleInTheState() {
        repository.schedule = null
        assertTrue(vm().uiState.storageUnavailable)
        repository.schedule = Schedule(tasks, TimelineConfig())
        assertFalse(vm().uiState.storageUnavailable)
    }
}
