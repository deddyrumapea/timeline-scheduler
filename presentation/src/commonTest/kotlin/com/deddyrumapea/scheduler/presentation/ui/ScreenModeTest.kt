package com.deddyrumapea.scheduler.presentation.ui

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.presentation.state.TaskEditor
import com.deddyrumapea.scheduler.presentation.state.TaskMode
import com.deddyrumapea.scheduler.presentation.ui.timeline.DragMode
import com.deddyrumapea.scheduler.presentation.ui.timeline.DragSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class ScreenModeTest {
    private val t0 = Instant.parse("2026-12-01T09:00:00Z")
    private val task = Task("a", "Standup", t0, t0 + 1.hours, TaskHue.Amber)
    private val session = DragSession(DragMode.Move, task, downViewportX = 0f)
    private val editor = TaskEditor(task, task, 0)

    @Test
    fun aDragShowsOverIdleAndSelection() {
        assertEquals(ScreenMode.Dragging(session), screenMode(TaskMode.Idle, session))
        assertEquals(ScreenMode.Dragging(session), screenMode(TaskMode.Selected("a"), session))
    }

    @Test
    fun editingWinsOverAStrayDrag() {
        assertEquals(ScreenMode.Editing(editor), screenMode(TaskMode.Editing(editor), session))
    }

    @Test
    fun withoutADragTheTaskModeShowsThrough() {
        assertEquals(ScreenMode.Idle, screenMode(TaskMode.Idle, null))
        assertEquals(ScreenMode.Selected("a"), screenMode(TaskMode.Selected("a"), null))
        assertEquals(ScreenMode.Editing(editor), screenMode(TaskMode.Editing(editor), null))
    }
}
