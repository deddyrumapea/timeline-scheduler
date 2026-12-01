package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import com.deddyrumapea.scheduler.presentation.common.rememberUntilExitFinishes
import com.deddyrumapea.scheduler.presentation.tasksheet.PickerUi
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskEditor
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskSheet
import com.deddyrumapea.scheduler.presentation.tasksheet.TaskSheetActions
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@Composable
fun SlidingTaskSheet(
    editor: TaskEditor?,
    picker: PickerUi?,
    showsTimeWheel: Boolean,
    today: LocalDate,
    zone: TimeZone,
    actions: TaskSheetActions,
    onHeightIncludingKeyboardChanged: (Int) -> Unit,
    modifier: Modifier,
) {
    val lastEditor = rememberUntilExitFinishes(value = editor)
    AnimatedVisibility(
        visible = editor != null,
        enter = slideInVertically(animationSpec = tween(durationMillis = 280)) { it } +
            fadeIn(animationSpec = tween(durationMillis = 180)),
        exit = slideOutVertically(animationSpec = tween(durationMillis = 200)) { it } +
            fadeOut(animationSpec = tween(durationMillis = 200)),
        modifier = modifier,
    ) {
        lastEditor?.let { shownEditor ->
            TaskSheet(
                editor = shownEditor,
                picker = if (editor != null) picker else null,
                showsTimeWheel = showsTimeWheel,
                today = today,
                zone = zone,
                open = editor != null,
                actions = actions,
                modifier = Modifier.onSizeChanged { onHeightIncludingKeyboardChanged(it.height) },
            )
        }
    }
}
