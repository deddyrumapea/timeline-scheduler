package com.deddyrumapea.scheduler.presentation.state

/**
 * What the user is doing right now. The app bar, the toolbar, the floating buttons, Cancel and
 * system back all switch on this. One value, so a selection, a drag and an open sheet can't
 * disagree.
 */
sealed interface ScreenMode {
    data object Idle : ScreenMode
    data class Selected(val taskId: String) : ScreenMode

    /** [selectedId] is what is highlighted during the drag and what a cancel returns to. */
    data class Dragging(
        val session: DragSession,
        val selectedId: String?,
    ) : ScreenMode

    data class Editing(val editor: TaskEditor) : ScreenMode
}
