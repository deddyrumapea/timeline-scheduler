package com.deddyrumapea.scheduler.presentation.uitest

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performSemanticsAction
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalTestApi::class)
class EditingGesturesUiTest {

    @Test
    fun tc07_tappingABarSelectsItAndShowsToolbarAndGrips() = runSchedulerUiTest {
        launch(dark = false)

        select(title = SampleTasks.TeamSync)

        bar(title = SampleTasks.TeamSync).assertIsSelected()
        assertEquals(
            expected = task(title = SampleTasks.TeamSync).id,
            actual = state.selectedId,
        )
        test.onNode(matcher = hasContentDescription(value = "Task actions")).assertIsDisplayed()
        test.onNode(matcher = hasText(text = "Edit")).assertIsDisplayed()
        test.onNode(matcher = hasContentDescription(value = "Duplicate")).assertIsDisplayed()
        test.onNode(matcher = hasContentDescription(value = "Delete")).assertIsDisplayed()
        test.onNode(matcher = hasContentDescription(value = "Color, rose")).assertIsDisplayed()
        test.onNode(matcher = hasContentDescription(value = "Resize start")).assertExists()
        test.onNode(matcher = hasContentDescription(value = "Resize end")).assertExists()
        screenshot(fileName = "TC-07-selected-bar")
    }

    @Test
    fun tc08_longPressDragMovesBarSnappedKeepingLength() = runSchedulerUiTest {
        launch(dark = false)
        val original = task(title = SampleTasks.DesignReview)
        val node = bar(title = SampleTasks.DesignReview)

        longPressDrag(
            node = node,
            from = boundsOf(node = node).size.center,
            by = Offset(
                x = 62 * pxPerMinute,
                y = 0f,
            ),
            release = true,
        )

        val moved = task(title = SampleTasks.DesignReview)
        assertEquals(
            expected = samples.minutesFromHour(minutes = 30),
            actual = moved.start,
        )
        assertEquals(
            expected = original.duration,
            actual = moved.duration,
        )
        assertBarShows(task = moved)
        screenshot(fileName = "TC-08-move-bar")
    }

    @Test
    fun tc09_dragEndGripResizesSnappedWithMinimumLength() = runSchedulerUiTest {
        launch(dark = false)
        val original = task(title = SampleTasks.Standup)
        select(title = SampleTasks.Standup)

        drag(
            node = test.onNode(matcher = hasContentDescription(value = "Resize end")),
            by = Offset(
                x = 50 * pxPerMinute,
                y = 0f,
            ),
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
        assertBarShows(task = extended)

        drag(
            node = test.onNode(matcher = hasContentDescription(value = "Resize end")),
            by = Offset(
                x = -120 * pxPerMinute,
                y = 0f,
            ),
        )
        val shortest = task(title = SampleTasks.Standup)
        assertEquals(
            expected = original.start,
            actual = shortest.start,
        )
        assertEquals(
            expected = 15.minutes,
            actual = shortest.duration,
        )
        assertBarShows(task = shortest)
        screenshot(fileName = "TC-09-resize-end")
    }

    @Test
    fun tc10_dragStartGripResizesStart() = runSchedulerUiTest {
        launch(dark = false)
        val original = task(title = SampleTasks.Standup)
        select(title = SampleTasks.Standup)

        drag(
            node = test.onNode(matcher = hasContentDescription(value = "Resize start")),
            by = Offset(
                x = -50 * pxPerMinute,
                y = 0f,
            ),
        )

        val resized = task(title = SampleTasks.Standup)
        assertEquals(
            expected = samples.minutesFromHour(minutes = 15),
            actual = resized.start,
        )
        assertEquals(
            expected = original.end,
            actual = resized.end,
        )
        assertBarShows(task = resized)
        screenshot(fileName = "TC-10-resize-start")
    }

    @Test
    fun tc11_cancelDuringDragPutsBarBack() = runSchedulerUiTest {
        launch(dark = false)
        val original = task(title = SampleTasks.DesignReview)
        val leftBefore = boundsOf(node = bar(title = SampleTasks.DesignReview)).left
        val pressSystemBack = platformSystemBack?.let { systemBack -> { systemBack.press() } }
        val tapAppBarCancel = {
            test.onNode(matcher = hasText(text = "Cancel")).performSemanticsAction(key = SemanticsActions.OnClick)
        }
        val cancellers = listOfNotNull(
            pressSystemBack,
            tapAppBarCancel,
        )

        cancellers.forEach { cancel ->
            val node = bar(title = SampleTasks.DesignReview)
            longPressDrag(
                node = node,
                from = boundsOf(node = node).size.center,
                by = Offset(
                    x = 62 * pxPerMinute,
                    y = 0f,
                ),
                release = false,
            )
            val heldSession = assertNotNull(actual = state.session)
            assertEquals(
                expected = original.start + 1.hours,
                actual = heldSession.preview.start,
            )
            test.onNode(
                matcher = hasText(
                    text = "Moving task",
                    substring = true,
                    ignoreCase = true,
                ),
            ).assertExists()

            cancel()
            settle()
            assertNull(actual = state.session)
            liftHeldFinger(node = bar(title = SampleTasks.DesignReview))

            assertEquals(
                expected = original,
                actual = task(title = SampleTasks.DesignReview),
            )
            assertBarShows(task = original)
            val leftAfter = boundsOf(node = bar(title = SampleTasks.DesignReview)).left
            assertTrue(
                actual = abs(leftAfter - leftBefore) <= 1f,
                message = "Bar left $leftBefore -> $leftAfter",
            )
        }
        screenshot(fileName = "TC-11-cancel-drag")
    }

    @Test
    fun tc22_backStepsOutOneLayerAtATime() {
        val systemBack = platformSystemBack ?: return
        runSchedulerUiTest {
            launch(dark = false)
            val standup = task(title = SampleTasks.Standup)
            select(title = SampleTasks.Standup)
            test.onNode(matcher = hasText(text = "Edit")).performClick()
            waitUntilShown(matcher = hasText(text = "Edit task"))
            settle()

            systemBack.press()
            settle()
            waitUntilGone(matcher = hasText(text = "Edit task"))
            assertNull(actual = state.editor)
            assertEquals(
                expected = standup.id,
                actual = state.selectedId,
            )
            test.onNode(matcher = hasContentDescription(value = "Task actions")).assertIsDisplayed()

            systemBack.press()
            settle()
            assertNull(actual = state.selectedId)
            waitUntilGone(matcher = hasContentDescription(value = "Task actions"))
            screenshot(fileName = "TC-22-back-steps-out")
        }
    }

    @Test
    fun tc23_accessibilityActionsChangeTaskWithoutDragging() = runSchedulerUiTest {
        launch(dark = false)
        val original = task(title = SampleTasks.TeamSync)

        bar(title = SampleTasks.TeamSync).performCustomAccessibilityActionWithLabel(label = "Move later")
        settle()
        val moved = task(title = SampleTasks.TeamSync)
        assertEquals(
            expected = original.start + 15.minutes,
            actual = moved.start,
        )
        assertEquals(
            expected = original.end + 15.minutes,
            actual = moved.end,
        )
        assertBarShows(task = moved)

        bar(title = SampleTasks.TeamSync).performCustomAccessibilityActionWithLabel(label = "Extend")
        settle()
        val extended = task(title = SampleTasks.TeamSync)
        assertEquals(
            expected = moved.start,
            actual = extended.start,
        )
        assertEquals(
            expected = moved.end + 15.minutes,
            actual = extended.end,
        )
        assertBarShows(task = extended)
        screenshot(fileName = "TC-23-accessibility-actions")
    }
}
