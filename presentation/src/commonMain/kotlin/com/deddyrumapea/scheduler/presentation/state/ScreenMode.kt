package com.deddyrumapea.scheduler.presentation.state

sealed interface ScreenMode {
    data object Idle : ScreenMode
    data class Selected(val taskId: String) : ScreenMode

    data class Dragging(
        val session: DragSession,
        val highlightedTaskId: String?,
    ) : ScreenMode

    data class Editing(val editor: TaskEditor) : ScreenMode
}
