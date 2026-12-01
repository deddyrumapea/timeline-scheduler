package com.deddyrumapea.scheduler.presentation.uitest

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.common.MaxUnitWidth
import com.deddyrumapea.scheduler.presentation.tasksheet.PickerTarget
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalTestApi::class)
class LongTaskUiTest {

    @Test
    fun tc25_aThreeWeekTaskAtMaximumHourZoomRendersWithoutCrashing() = runSchedulerUiTest {
        launch(dark = false)
        val threeWeeksLater = Clock.System.now().toLocalDateTime(timeZone = zone).date.plus(period = DatePeriod(days = 21))

        test.runOnUiThread {
            viewModel.startCreate(around = Clock.System.now())
            viewModel.setTitle(title = LongTaskTitle)
            viewModel.togglePicker(target = PickerTarget.End)
            viewModel.toggleCalendar()
            viewModel.pickDate(date = threeWeeksLater)
            viewModel.submitEditor()
            viewModel.setUnitWidth(width = TimelineConfig.MaxUnitWidth)
        }
        settle()

        val longTask = task(title = LongTaskTitle)
        val barWidthPx = longTask.duration.inWholeMinutes * pxPerMinute
        assertTrue(
            actual = barWidthPx > LayoutConstraintLimitPx,
            message = "The task must be wider than a layout constraint can hold, was $barWidthPx px",
        )
        bar(title = LongTaskTitle).assertIsDisplayed()
        screenshot(fileName = "TC-25-three-week-task-max-zoom")
    }
}

private const val LongTaskTitle = "Three week release"
private const val LayoutConstraintLimitPx = 262_143f
