package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.designsystem.IconButton
import com.deddyrumapea.scheduler.presentation.designsystem.Icons
import com.deddyrumapea.scheduler.presentation.designsystem.TextAction
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskEditor
import com.deddyrumapea.scheduler.presentation.timeline.DragMode

@Composable
internal fun AppBar(
    overline: String,
    mode: ScreenMode,
    onSettings: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 20.dp,
                end = 12.dp,
                top = 24.dp,
                bottom = 12.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
    ) {
        Column(modifier = Modifier.weight(weight = 1f)) {
            val (eyebrow, eyebrowColor) = when (mode) {
                ScreenMode.Idle, is ScreenMode.Selected -> overline to colors.ink3
                is ScreenMode.Dragging -> when (mode.session.mode) {
                    DragMode.Move -> "Moving task"
                    DragMode.ResizeStart -> "Resizing start"
                    DragMode.ResizeEnd -> "Resizing end"
                    DragMode.Draw -> "New task"
                } to colors.accentInk
                is ScreenMode.Editing -> (if (mode.editor.isNew) "New task" else "Editing task") to colors.accentInk
            }
            val title = when (mode) {
                ScreenMode.Idle, is ScreenMode.Selected -> "Schedule"
                is ScreenMode.Dragging -> if (mode.session.mode == DragMode.Draw) "Untitled" else mode.session.original.title
                is ScreenMode.Editing -> mode.editor.draft.title.ifBlank { "Untitled" }
            }
            BasicText(
                text = eyebrow.uppercase(),
                style = type.overline.copy(color = eyebrowColor),
            )
            BasicText(
                text = title,
                style = type.display.copy(color = colors.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .semantics { heading() },
            )
        }
        when (mode) {
            ScreenMode.Idle, is ScreenMode.Selected -> IconButton(
                icon = Icons.Sliders,
                description = "Timeline settings",
                onClick = onSettings,
                modifier = Modifier,
            )
            is ScreenMode.Dragging -> TextAction(
                text = "Cancel",
                onClick = onCancel,
                modifier = Modifier,
                emphasis = false,
            )
            is ScreenMode.Editing -> if (isEditingExistingTask(editor = mode.editor)) {
                TextAction(
                    text = "Cancel",
                    onClick = onCancel,
                    modifier = Modifier,
                    emphasis = false,
                )
            }
        }
    }
}

private fun isEditingExistingTask(editor: TaskEditor): Boolean = !editor.isNew
