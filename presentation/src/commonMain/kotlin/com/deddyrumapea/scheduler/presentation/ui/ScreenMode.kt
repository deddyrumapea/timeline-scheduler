package com.deddyrumapea.scheduler.presentation.ui

import com.deddyrumapea.scheduler.presentation.state.TaskEditor
import com.deddyrumapea.scheduler.presentation.state.TaskMode
import com.deddyrumapea.scheduler.presentation.ui.timeline.DragSession

/**
 * The one answer to "what is the user doing right now", for the whole screen. It joins the view
 * model's committed [TaskMode] with the drag in flight, which only the UI holds. The app bar, the
 * toolbar, the floating buttons and system back all switch on this instead of re-deriving it.
 */
sealed interface ScreenMode {
    data object Idle : ScreenMode
    data class Selected(val taskId: String) : ScreenMode
    data class Dragging(val session: DragSession) : ScreenMode
    data class Editing(val editor: TaskEditor) : ScreenMode
}

/**
 * Editing wins over a drag: bars take no gestures while the sheet is open, and the screen cancels
 * any drag the moment editing starts, so this branch order never hides a live drag.
 */
fun screenMode(mode: TaskMode, session: DragSession?): ScreenMode = when {
    mode is TaskMode.Editing -> ScreenMode.Editing(mode.editor)
    session != null -> ScreenMode.Dragging(session)
    mode is TaskMode.Selected -> ScreenMode.Selected(mode.taskId)
    else -> ScreenMode.Idle
}
