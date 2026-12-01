package com.deddyrumapea.scheduler.presentation.uitest

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.performClick
import com.deddyrumapea.scheduler.domain.model.TaskHue
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class TaskActionsUiTest {

    @Test
    fun tc16_deleteShowsUndoBarAndUndoRestoresRow() = runSchedulerUiTest {
        launch(dark = false)
        val original = task(title = SampleTasks.Standup)
        val rowBefore = state.tasks.indexOf(element = original)
        val topBefore = boundsOf(node = bar(title = SampleTasks.Standup)).top
        val undoMessage = hasText(text = "Deleted \"${SampleTasks.Standup}\"")
        select(title = SampleTasks.Standup)

        driveClockManually()
        test.onNode(matcher = hasContentDescription(value = "Delete")).performClick()
        advanceClockBy(milliseconds = 1_000)
        assertTrue(
            actual = exists(matcher = undoMessage),
            message = "Undo bar not shown",
        )
        assertTrue(
            actual = !exists(matcher = barWithTitle(title = SampleTasks.Standup)),
            message = "Deleted bar still shown",
        )
        assertTrue(actual = state.tasks.none { it.id == original.id })
        screenshot(fileName = "TC-16-undo-bar")

        test.onNode(matcher = hasText(text = "Undo")).performClick()
        driveClockAutomatically()
        settle()

        assertEquals(
            expected = rowBefore,
            actual = state.tasks.indexOf(element = original),
        )
        assertBarShows(task = original)
        val topAfter = boundsOf(node = bar(title = SampleTasks.Standup)).top
        assertTrue(
            actual = abs(topAfter - topBefore) <= 1f,
            message = "Bar top $topBefore -> $topAfter",
        )
        waitUntilGone(matcher = undoMessage)
        screenshot(fileName = "TC-16-undo-restored")
    }

    @Test
    fun tc17_undoOfferDisappearsAfterAboutFiveSeconds() = runSchedulerUiTest {
        launch(dark = false)
        val undoMessage = hasText(text = "Deleted \"${SampleTasks.Standup}\"")
        select(title = SampleTasks.Standup)

        driveClockManually()
        test.onNode(matcher = hasContentDescription(value = "Delete")).performClick()
        advanceClockBy(milliseconds = 500)
        assertTrue(
            actual = exists(matcher = undoMessage),
            message = "Undo bar not shown",
        )
        advanceClockBy(milliseconds = 3_500)
        assertTrue(
            actual = exists(matcher = undoMessage),
            message = "Undo offer gone before 5 seconds",
        )

        driveClockAutomatically()
        test.waitUntil(timeoutMillis = UndoGoneTimeoutMillis) { !exists(matcher = undoMessage) }
        assertNull(actual = state.undoableDeletion)
        screenshot(fileName = "TC-17-undo-expired")
    }

    @Test
    fun tc18_duplicateInsertsCopyBelowAndSelectsIt() = runSchedulerUiTest {
        launch(dark = false)
        val original = task(title = SampleTasks.DesignReview)
        val row = state.tasks.indexOf(element = original)
        val countBefore = state.tasks.size
        val topBefore = boundsOf(node = bar(title = SampleTasks.DesignReview)).top
        select(title = SampleTasks.DesignReview)

        test.onNode(matcher = hasContentDescription(value = "Duplicate")).performClick()
        settle()

        assertEquals(
            expected = countBefore + 1,
            actual = state.tasks.size,
        )
        val copy = state.tasks[row + 1]
        assertEquals(
            expected = original.copy(id = copy.id),
            actual = copy,
        )
        assertNotEquals(
            illegal = original.id,
            actual = copy.id,
        )
        assertEquals(
            expected = copy.id,
            actual = state.selectedId,
        )
        bars(title = SampleTasks.DesignReview).assertCountEquals(expectedSize = 2)
        val selectedTop = boundsOf(node = test.onNode(matcher = barWithTitle(title = SampleTasks.DesignReview) and isSelected())).top
        assertTrue(
            actual = abs(selectedTop - (topBefore + rowHeightPx)) <= 1f,
            message = "Copy top $selectedTop, original top $topBefore, row $rowHeightPx",
        )
        screenshot(fileName = "TC-18-duplicate")
    }

    @Test
    fun tc19_colorDotCyclesTaskColor() = runSchedulerUiTest {
        launch(dark = false)
        select(title = SampleTasks.TeamSync)

        test.onNode(matcher = hasContentDescription(value = "Color, rose")).performClick()
        settle()
        assertEquals(
            expected = TaskHue.Violet,
            actual = task(title = SampleTasks.TeamSync).hue,
        )
        test.onNode(matcher = hasContentDescription(value = "Color, violet")).assertIsDisplayed()

        test.onNode(matcher = hasContentDescription(value = "Color, violet")).performClick()
        settle()
        assertEquals(
            expected = TaskHue.Slate,
            actual = task(title = SampleTasks.TeamSync).hue,
        )
        test.onNode(matcher = hasContentDescription(value = "Color, slate")).assertIsDisplayed()

        test.onNode(matcher = hasContentDescription(value = "Color, slate")).performClick()
        settle()
        assertEquals(
            expected = TaskHue.Indigo,
            actual = task(title = SampleTasks.TeamSync).hue,
        )
        test.onNode(matcher = hasContentDescription(value = "Color, indigo")).assertIsDisplayed()
        screenshot(fileName = "TC-19-color-cycle")
    }

    private companion object {
        const val UndoGoneTimeoutMillis = 10_000L
    }
}
