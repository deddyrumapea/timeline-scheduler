package com.deddyrumapea.scheduler.presentation.uitest

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalTestApi::class)
class TaskSheetUiTest {

    @Test
    fun tc12_newTaskAddIsDisabledUntilTitledThenInsertsAndSelects() = runSchedulerUiTest {
        launch(dark = false)
        val countBefore = state.tasks.size
        val addButton = hasText(text = "Add task")
        val title = "Write UI tests"

        test.onNode(matcher = hasContentDescription(value = "New task")).performClick()
        waitUntilShown(matcher = hasContentDescription(value = "Title"))
        expandTaskSheet()
        test.onNode(matcher = addButton).assertIsNotEnabled()
        test.onNode(matcher = addButton).performClick()
        settle()
        assertNotNull(actual = state.editor)
        assertEquals(
            expected = countBefore,
            actual = state.tasks.size,
        )

        test.onNode(matcher = hasContentDescription(value = "Title")).performTextInput(text = title)
        settle()
        expandTaskSheet()
        test.onNode(matcher = addButton).assertIsEnabled()
        test.onNode(matcher = addButton).performClick()
        waitUntilGone(matcher = addButton)
        settle()

        assertEquals(
            expected = countBefore + 1,
            actual = state.tasks.size,
        )
        val added = task(title = title)
        assertEquals(
            expected = added.id,
            actual = state.selectedId,
        )
        assertBarShows(task = added)
        bar(title = title).assertIsSelected()
        screenshot(fileName = "TC-12-new-task-added")
    }

    @Test
    fun tc13_drawOnEmptyGridOpensSheetWithThatSpan() = runSchedulerUiTest {
        launch(dark = false)
        val anchor = task(title = SampleTasks.Standup)
        val anchorBounds = boundsOf(node = bar(title = SampleTasks.Standup))

        longPressDrag(
            node = root(),
            from = Offset(
                x = anchorBounds.left + 2f,
                y = emptyGridRowY(),
            ),
            by = Offset(
                x = 60 * pxPerMinute,
                y = 0f,
            ),
            release = true,
        )
        waitUntilShown(matcher = hasContentDescription(value = "Title"))

        val editor = assertNotNull(actual = state.editor)
        assertTrue(actual = editor.isNew)
        assertEquals(
            expected = anchor.start,
            actual = editor.draft.start,
        )
        assertEquals(
            expected = anchor.start + 1.hours,
            actual = editor.draft.end,
        )
        expandTaskSheet()
        val startChipDescription = chipDescription(
            label = "Starts",
            robot = this,
            time = editor.draft.start,
        )
        test.onNode(matcher = hasContentDescription(value = startChipDescription)).assertExists()
        val endChipDescription = chipDescription(
            label = "Ends",
            robot = this,
            time = editor.draft.end,
        )
        test.onNode(matcher = hasContentDescription(value = endChipDescription)).assertExists()
        screenshot(fileName = "TC-13-draw-to-create")
    }

    @Test
    fun tc14_editRenamesAndMovesStartWithWheelKeepingLength() = runSchedulerUiTest {
        launch(dark = false)
        val original = task(title = SampleTasks.TeamSync)
        val newTitle = "Team sync moved"
        select(title = SampleTasks.TeamSync)
        test.onNode(matcher = hasText(text = "Edit")).performClick()
        waitUntilShown(matcher = hasText(text = "Edit task"))

        test.onNode(matcher = hasContentDescription(value = "Title")).performTextReplacement(text = newTitle)
        settle()
        expandTaskSheet()
        test.onNode(
            matcher = hasContentDescription(
                value = "Starts ",
                substring = true,
            ),
        ).performClick()
        waitUntilShown(matcher = hasScrollToIndexAction())
        settle()
        drag(
            node = test.onNode(matcher = hasScrollToIndexAction()),
            by = Offset(
                x = 0f,
                y = -4 * WheelRowDp * test.density.density,
            ),
        )

        val draft = assertNotNull(actual = state.editor).draft
        assertEquals(
            expected = original.start + 1.hours,
            actual = draft.start,
        )
        assertEquals(
            expected = original.duration,
            actual = draft.duration,
        )
        test.onNode(matcher = hasText(text = "Save")).performClick()
        waitUntilGone(matcher = hasText(text = "Edit task"))
        settle()

        val saved = task(title = newTitle)
        assertEquals(
            expected = original.id,
            actual = saved.id,
        )
        assertEquals(
            expected = original.start + 1.hours,
            actual = saved.start,
        )
        assertEquals(
            expected = original.duration,
            actual = saved.duration,
        )
        assertBarShows(task = saved)
        screenshot(fileName = "TC-14-edit-task")
    }

    @Test
    fun tc15_datePickerMovesDraftToPickedDayKeepingTime() = runSchedulerUiTest {
        launch(dark = false)
        val original = task(title = SampleTasks.TeamSync)
        select(title = SampleTasks.TeamSync)
        test.onNode(matcher = hasText(text = "Edit")).performClick()
        waitUntilShown(matcher = hasText(text = "Edit task"))
        settle()

        test.onNode(
            matcher = hasContentDescription(
                value = "Starts ",
                substring = true,
            ),
        ).performClick()
        waitUntilShown(
            matcher = hasText(
                text = "Change day",
                substring = true,
            ),
        )
        test.onNode(
            matcher = hasText(
                text = "Change day",
                substring = true,
            ),
        ).performClick()
        waitUntilShown(matcher = hasContentDescription(value = "Next month"))
        settle()
        test.onNode(matcher = hasContentDescription(value = "Next month")).performClick()
        settle()

        val today = state.today
        val nextMonth = LocalDate(
            year = today.year,
            month = today.month,
            day = 1,
        ).plus(period = DatePeriod(months = 1))
        val picked = LocalDate(
            year = nextMonth.year,
            month = nextMonth.month,
            day = PickedDayOfMonth,
        )
        test.onNode(
            matcher = hasContentDescription(
                value = TimeFormat.relativeDate(
                    date = picked,
                    today = today,
                ),
            ) and hasClickAction(),
        ).performClick()
        settle()

        val draft = assertNotNull(actual = state.editor).draft
        val draftStart = draft.start.toLocalDateTime(timeZone = zone)
        assertEquals(
            expected = picked,
            actual = draftStart.date,
        )
        assertEquals(
            expected = original.start.toLocalDateTime(timeZone = zone).time,
            actual = draftStart.time,
        )
        assertEquals(
            expected = original.duration,
            actual = draft.duration,
        )
        screenshot(fileName = "TC-15-date-picker")

        test.onNode(matcher = hasText(text = "Save")).performClick()
        waitUntilGone(matcher = hasText(text = "Edit task"))
        settle()
        val saved = task(title = SampleTasks.TeamSync)
        assertEquals(
            expected = draft.start,
            actual = saved.start,
        )
        assertBarShows(task = saved)
    }

    private fun chipDescription(
        label: String,
        robot: SchedulerRobot,
        time: Instant,
    ): String {
        val local = time.toLocalDateTime(timeZone = robot.zone)
        val date = TimeFormat.relativeDate(
            date = local.date,
            today = robot.state.today,
        )
        return "$label $date ${TimeFormat.hhmm(t = local)}"
    }

    private companion object {
        const val WheelRowDp = 44f
        const val PickedDayOfMonth = 10
    }
}
