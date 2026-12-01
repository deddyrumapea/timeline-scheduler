package com.deddyrumapea.scheduler.presentation.uitest

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class HeldGripUiTest {

    @Test
    fun tc26_aGripHeldBeforeDraggingResizesInsteadOfDrawingANewTask() = runSchedulerUiTest {
        launch(dark = false)
        val original = task(title = SampleTasks.Standup)
        select(title = SampleTasks.Standup)
        val endGrip = test.onNode(matcher = hasContentDescription(value = "Resize end"))

        longPressDrag(
            node = endGrip,
            from = boundsOf(node = endGrip).size.center,
            by = Offset(
                x = 50 * pxPerMinute,
                y = 0f,
            ),
            release = true,
        )

        assertNull(
            actual = state.editor,
            message = "Holding a grip must not start drawing a new task",
        )
        val extended = task(title = SampleTasks.Standup)
        assertEquals(
            expected = original.start,
            actual = extended.start,
        )
        assertEquals(
            expected = samples.minutesFromHour(minutes = 120),
            actual = extended.end,
        )
        screenshot(fileName = "TC-26-held-grip-resizes")
    }
}
