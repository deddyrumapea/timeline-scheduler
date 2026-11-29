package com.deddyrumapea.scheduler.state

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class SchedulerViewModelTest {

    private val now = Instant.parse("2026-11-27T10:40:00Z")
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private fun vm() = SchedulerViewModel(clock, TimeZone.UTC)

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
}
