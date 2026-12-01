package com.deddyrumapea.scheduler.presentation.uitest

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.performClick
import com.deddyrumapea.scheduler.domain.model.TimeScale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class BrowsingUiTest {

    @Test
    fun tc01_launchShowsSampleTasksAxisAndNowPill() = runSchedulerUiTest {
        launch(dark = false)

        samples.all.forEach { assertBarShows(task = it) }
        test.onNode(matcher = hasContentDescription(value = "Time axis, hour scale")).assertIsDisplayed()
        nowPill().assertIsDisplayed()
        screenshot(fileName = "TC-01-launch")
    }

    @Test
    fun tc02_horizontalScrollMovesHeaderAndGridTogether() = runSchedulerUiTest {
        launch(dark = false)
        val barLeftBefore = boundsOf(node = bar(title = SampleTasks.TeamSync)).left
        val pillCenterBefore = boundsOf(node = nowPill()).center.x
        val headerBefore = headerImage()
        val viewportWidth = boundsOf(node = root()).width

        dragFrom(
            node = root(),
            from = Offset(
                x = viewportWidth * 0.7f,
                y = emptyGridRowY(),
            ),
            by = Offset(
                x = -viewportWidth * 0.2f,
                y = 0f,
            ),
        )

        val barShift = boundsOf(node = bar(title = SampleTasks.TeamSync)).left - barLeftBefore
        val pillShift = boundsOf(node = nowPill()).center.x - pillCenterBefore
        val headerAfter = headerImage()
        assertTrue(
            actual = barShift < -viewportWidth * 0.1f,
            message = "Bar shift $barShift",
        )
        assertTrue(
            actual = abs(barShift - pillShift) <= 2f,
            message = "Bar shift $barShift, pill shift $pillShift",
        )
        val differenceWhenAligned = fractionOfDifferingPixels(
            first = headerBefore,
            second = headerAfter,
            secondShiftedByPx = barShift.roundToInt(),
        )
        val differenceInPlace = fractionOfDifferingPixels(
            first = headerBefore,
            second = headerAfter,
            secondShiftedByPx = 0,
        )
        assertTrue(
            actual = differenceWhenAligned < 0.03f && differenceInPlace > differenceWhenAligned * 3,
            message = "Header differs by $differenceWhenAligned when shifted by the bar shift, $differenceInPlace in place",
        )
        screenshot(fileName = "TC-02-horizontal-scroll")
    }

    @Test
    fun tc03_timeScaleSwitchChangesAxisLabels() = runSchedulerUiTest {
        launch(dark = false)
        val hourHeader = headerImage()

        test.onNode(matcher = hasText(text = "Day") and isSelectable()).performClick()
        settle()
        test.onNode(matcher = hasContentDescription(value = "Time axis, day scale")).assertIsDisplayed()
        assertEquals(
            expected = TimeScale.Day,
            actual = state.config.timeScale,
        )
        nowPill().assertIsDisplayed()
        val dayHeader = headerImage()
        assertTrue(
            actual = fractionOfDifferingPixels(
                first = hourHeader,
                second = dayHeader,
                secondShiftedByPx = 0,
            ) > 0.02f,
        )

        test.onNode(matcher = hasText(text = "Week") and isSelectable()).performClick()
        settle()
        test.onNode(matcher = hasContentDescription(value = "Time axis, week scale")).assertIsDisplayed()
        assertEquals(
            expected = TimeScale.Week,
            actual = state.config.timeScale,
        )
        nowPill().assertIsDisplayed()
        assertTrue(
            actual = fractionOfDifferingPixels(
                first = dayHeader,
                second = headerImage(),
                secondShiftedByPx = 0,
            ) > 0.02f,
        )
        screenshot(fileName = "TC-03-time-scale-week")
    }

    @Test
    fun tc04_zoomPillChangesZoomAndResetReturnsTo100() = runSchedulerUiTest {
        launch(dark = false)
        val widthAt100 = boundsOf(node = bar(title = SampleTasks.TeamSync)).width
        test.onNode(matcher = hasText(text = "100%")).assertIsDisplayed()

        test.onNode(matcher = hasContentDescription(value = "Zoom in")).performClick()
        settle()
        test.onNode(matcher = hasText(text = "125%")).assertIsDisplayed()
        val widthAt125 = boundsOf(node = bar(title = SampleTasks.TeamSync)).width
        assertTrue(
            actual = abs(widthAt125 / widthAt100 - 1.25f) < 0.03f,
            message = "Width $widthAt100 -> $widthAt125",
        )
        screenshot(fileName = "TC-04-zoom-in")

        test.onNode(matcher = hasContentDescription(value = "Zoom out")).performClick()
        settle()
        test.onNode(matcher = hasContentDescription(value = "Zoom out")).performClick()
        settle()
        test.onNode(matcher = hasText(text = "80%")).assertIsDisplayed()
        val widthAt80 = boundsOf(node = bar(title = SampleTasks.TeamSync)).width
        assertTrue(
            actual = abs(widthAt80 / widthAt100 - 0.8f) < 0.03f,
            message = "Width $widthAt100 -> $widthAt80",
        )

        test.onNode(matcher = hasText(text = "80%")).performClick()
        settle()
        test.onNode(matcher = hasText(text = "100%")).assertIsDisplayed()
        assertEquals(
            expected = 72f,
            actual = state.config.unitWidthDp,
        )
        assertTrue(actual = abs(boundsOf(node = bar(title = SampleTasks.TeamSync)).width - widthAt100) <= 1f)
    }

    @Test
    fun tc05_snapChipCyclesSnapInterval() = runSchedulerUiTest {
        launch(dark = false)

        listOf(
            "15m",
            "30m",
            "1h",
            "Off",
            "5m",
            "15m",
        ).forEachIndexed { index, label ->
            test.onNode(matcher = hasContentDescription(value = "Snap $label")).assertIsDisplayed()
            if (index == 3) screenshot(fileName = "TC-05-snap-off")
            if (index < 5) {
                test.onNode(matcher = hasContentDescription(value = "Snap $label")).performClick()
                settle()
            }
        }
    }

    @Test
    fun tc06_settingsSheetChangesRowHeight() = runSchedulerUiTest {
        launch(dark = false)
        val density = test.density.density

        test.onNode(matcher = hasContentDescription(value = "Timeline settings")).performClick()
        waitUntilShown(matcher = hasText(text = "Row height"))
        settle()

        test.onNode(matcher = hasText(text = "Roomy")).performClick()
        settle()
        assertEquals(
            expected = 72f,
            actual = state.config.rowHeightDp,
        )
        val roomyBarHeight = boundsOf(node = bar(title = SampleTasks.TeamSync)).height
        assertTrue(
            actual = abs(roomyBarHeight - 60f * density) <= 1f,
            message = "Roomy bar height $roomyBarHeight",
        )

        test.onNode(matcher = hasText(text = "Compact")).performClick()
        settle()
        assertEquals(
            expected = 40f,
            actual = state.config.rowHeightDp,
        )
        val compactBarHeight = boundsOf(node = bar(title = SampleTasks.TeamSync)).height
        assertTrue(
            actual = abs(compactBarHeight - 28f * density) <= 1f,
            message = "Compact bar height $compactBarHeight",
        )

        test.onNode(matcher = hasText(text = "Done")).performClick()
        waitUntilGone(matcher = hasText(text = "Row height"))
        screenshot(fileName = "TC-06-row-height-compact")
    }

    @Test
    fun tc21_dockedNowPillJumpsBackToNow() = runSchedulerUiTest {
        launch(dark = false)
        val jumpToNow = hasContentDescription(
            value = "Jump to now",
            substring = true,
        )
        val viewportWidth = boundsOf(node = root()).width
        var swipes = 0
        while (!exists(matcher = jumpToNow) && swipes < MaxSwipesToLeaveNow) {
            dragFrom(
                node = root(),
                from = Offset(
                    x = viewportWidth * 0.85f,
                    y = emptyGridRowY(),
                ),
                by = Offset(
                    x = -viewportWidth * 0.7f,
                    y = 0f,
                ),
            )
            swipes++
        }
        waitUntilShown(matcher = jumpToNow)
        screenshot(fileName = "TC-21-now-pill-docked")

        test.onNode(matcher = jumpToNow).performClick()
        test.mainClock.advanceTimeBy(milliseconds = 3_000)
        settle()

        waitUntilGone(matcher = jumpToNow)
        val pillCenter = boundsOf(node = nowPill()).center.x
        assertTrue(
            actual = abs(pillCenter - viewportWidth * 0.4f) < viewportWidth * 0.03f,
            message = "Now pill at $pillCenter of $viewportWidth",
        )
        screenshot(fileName = "TC-21-jump-to-now")
    }

    @Test
    fun tc24_darkThemeRendersMainScreen() = runSchedulerUiTest {
        launch(dark = true)

        samples.all.forEach { assertBarShows(task = it) }
        nowPill().assertIsDisplayed()
        settle()
        val luminance = meanLuminance(image = headerImage())
        assertTrue(
            actual = luminance < 0.3f,
            message = "Mean header luminance $luminance",
        )
        screenshot(fileName = "TC-24-dark-theme")
    }

    private companion object {
        const val MaxSwipesToLeaveNow = 6
    }
}
