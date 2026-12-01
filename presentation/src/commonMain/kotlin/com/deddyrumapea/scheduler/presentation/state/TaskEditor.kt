package com.deddyrumapea.scheduler.presentation.state

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.ScrollableTimeRange
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.domain.timeline.SheetTimes
import com.deddyrumapea.scheduler.domain.timeline.TimeMath
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

data class TaskEditor(
    val draft: Task,
    val original: Task?,
    val draftRow: Int,
    val picker: PickerState?,
    val title: TitleInput,
) {
    val isNew: Boolean get() = original == null
    val canSubmit: Boolean get() = draft.title.isNotBlank()

    val isSheetCompact: Boolean get() = title.keepsSheetCompact
}

enum class PickerTarget { Start, End }

data class PickerState(
    val target: PickerTarget,
    val calendarOpen: Boolean,
    val month: LocalDate,
)

data class TitleInput(
    val focused: Boolean,
    val keyboardUp: Boolean,
    val keyboardShownSinceFocus: Boolean,
    // The field reports "unfocused" on its first frame before focus lands, so the first unfocused report is ignored.
    val hasHadFocus: Boolean,
) {
    private val isAwaitingKeyboard: Boolean get() = focused && !keyboardShownSinceFocus

    val keepsSheetCompact: Boolean get() = keyboardUp || isAwaitingKeyboard

    fun focusChanged(now: Boolean): TitleInput = when {
        now -> copy(
            focused = true,
            hasHadFocus = true,
            keyboardShownSinceFocus = false,
        )
        hasHadFocus -> copy(focused = false)
        else -> this
    }

    fun keyboardChanged(up: Boolean): TitleInput = copy(
        keyboardUp = up,
        keyboardShownSinceFocus = keyboardShownSinceFocus || up,
    )
}

data class PickerUi(
    val target: PickerTarget,
    val showsTimeWheel: Boolean,
    val value: Instant,
    val date: LocalDate,
    val allowed: ClosedRange<LocalDate>,
    val calendarOpen: Boolean,
    val month: LocalDate,
    val canShowPreviousMonth: Boolean,
    val canShowNextMonth: Boolean,
    val validTimeOptions: List<Instant>,
)

internal fun firstOfMonth(date: LocalDate): LocalDate = LocalDate(
    year = date.year,
    month = date.month,
    day = 1,
)

internal fun TaskEditor.timeAt(target: PickerTarget): Instant =
    if (target == PickerTarget.End) draft.end else draft.start

internal fun TaskEditor.allowedDates(
    target: PickerTarget,
    range: ScrollableTimeRange,
    zone: TimeZone,
): ClosedRange<LocalDate> {
    val datesInRange = SheetTimes.calendarDaysTouched(
        range = range,
        zone = zone,
    )
    if (target != PickerTarget.End) return datesInRange
    val startDate = draft.start.toLocalDateTime(timeZone = zone).date
    return maxOf(
        datesInRange.start,
        startDate,
    )..datesInRange.endInclusive
}

internal fun TaskEditor.pickerUi(
    config: TimelineConfig,
    range: ScrollableTimeRange,
    zone: TimeZone,
): PickerUi? {
    val openPicker = picker ?: return null
    val value = timeAt(target = openPicker.target)
    val date = value.toLocalDateTime(timeZone = zone).date
    val allowed = allowedDates(
        target = openPicker.target,
        range = range,
        zone = zone,
    )
    val showsTimeWheel = SheetTimes.hasTimeWheel(step = config.snap)
    val length = draft.end - draft.start
    val minLength = TimeMath.minDuration(step = config.snap)
    val validTimesOnDate = if (!showsTimeWheel) {
        emptyList()
    } else {
        SheetTimes.wheelTimesOnDate(
            date = date,
            step = SheetTimes.wheelStep(step = config.snap),
            zone = zone,
        ).filter {
            if (openPicker.target == PickerTarget.End) it >= draft.start + minLength && it <= range.end
            else it >= range.start && it + length <= range.end
        }
    }
    return PickerUi(
        target = openPicker.target,
        showsTimeWheel = showsTimeWheel,
        value = value,
        date = date,
        allowed = allowed,
        calendarOpen = openPicker.calendarOpen || !showsTimeWheel,
        month = openPicker.month,
        canShowPreviousMonth = openPicker.month > firstOfMonth(date = allowed.start),
        canShowNextMonth = openPicker.month < firstOfMonth(date = allowed.endInclusive),
        validTimeOptions = validTimesOnDate,
    )
}

internal fun TaskEditor.withPicked(
    time: Instant,
    target: PickerTarget,
    config: TimelineConfig,
    range: ScrollableTimeRange,
): TaskEditor {
    val picked = if (target == PickerTarget.End) {
        draft.resizedToEndAt(
            newEnd = time,
            config = config,
            range = range,
        )
    } else {
        draft.movedKeepingLengthToStartAt(
            newStart = time,
            config = config,
            range = range,
        )
    }
    return copy(draft = picked)
}

private fun Task.resizedToEndAt(
    newEnd: Instant,
    config: TimelineConfig,
    range: ScrollableTimeRange,
): Task = copy(
    end = SheetTimes.resizedToEnd(
        start = start,
        newEnd = newEnd,
        step = config.snap,
        range = range,
    ),
)

private fun Task.movedKeepingLengthToStartAt(
    newStart: Instant,
    config: TimelineConfig,
    range: ScrollableTimeRange,
): Task = SheetTimes.movedToStart(
    start = start,
    end = end,
    newStart = newStart,
    step = config.snap,
    range = range,
).let { (movedStart, movedEnd) ->
    copy(
        start = movedStart,
        end = movedEnd,
    )
}

internal fun PickerState.shiftedMonth(by: Int): PickerState = copy(
    month = if (by > 0) {
        month.plus(period = DatePeriod(months = by))
    } else {
        month.minus(period = DatePeriod(months = -by))
    },
)
