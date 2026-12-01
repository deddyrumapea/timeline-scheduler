package com.deddyrumapea.scheduler.presentation.state

import com.deddyrumapea.scheduler.domain.model.Task
import com.deddyrumapea.scheduler.domain.model.TimeRange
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

/**
 * A task being created or edited in the sheet. The [draft] is shown live on the timeline, in
 * row [index].
 */
data class TaskEditor(
    val draft: Task,
    val original: Task?,
    val index: Int,
    /** Null when both the Starts and Ends pickers are closed. */
    val picker: PickerState?,
    val title: TitleInput,
) {
    val isNew: Boolean get() = original == null
    val canSubmit: Boolean get() = draft.title.isNotBlank()

    /** While typing, the sheet shrinks to the title and a one-line summary. */
    val compact: Boolean get() = title.compact
}

enum class PickerTarget { Start, End }

data class PickerState(
    val target: PickerTarget,
    val calendarOpen: Boolean,
    val month: LocalDate,
)

/**
 * The title field's phase, from focus and keyboard reports. A new task opens focused, so the
 * sheet is compact from its first frame instead of flashing the full layout until the keyboard
 * arrives. Once the keyboard has been up and goes away, the sheet expands again.
 */
data class TitleInput(
    val focused: Boolean,
    val keyboardUp: Boolean,
    val keyboardSeen: Boolean,
    /** The field reports "unfocused" on its first frame, before focus lands. Ignore until real focus. */
    val hadFocus: Boolean,
) {
    val compact: Boolean get() = keyboardUp || (focused && !keyboardSeen)

    fun focusChanged(now: Boolean): TitleInput = when {
        now -> copy(
            focused = true,
            hadFocus = true,
            keyboardSeen = false,
        )
        hadFocus -> copy(focused = false)
        else -> this
    }

    fun keyboardChanged(up: Boolean): TitleInput = copy(
        keyboardUp = up,
        keyboardSeen = keyboardSeen || up,
    )
}

/** Everything the open picker shows, worked out from the editor and the timeline. */
data class PickerUi(
    val target: PickerTarget,
    /** False on a day or week grid: then the calendar is the whole picker. */
    val withWheel: Boolean,
    val value: Instant,
    val date: LocalDate,
    val allowed: ClosedRange<LocalDate>,
    val calendarOpen: Boolean,
    val month: LocalDate,
    val canShowPreviousMonth: Boolean,
    val canShowNextMonth: Boolean,
    /** Every valid time on [date] at the snap step. */
    val options: List<Instant>,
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
    range: TimeRange,
    zone: TimeZone,
): ClosedRange<LocalDate> {
    val datesInRange = SheetTimes.dates(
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
    range: TimeRange,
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
    val withWheel = SheetTimes.hasTimeWheel(step = config.snap)
    val length = draft.end - draft.start
    val minLength = TimeMath.minDuration(step = config.snap)
    val options = if (!withWheel) {
        emptyList()
    } else {
        SheetTimes.dayOptions(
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
        withWheel = withWheel,
        value = value,
        date = date,
        allowed = allowed,
        calendarOpen = openPicker.calendarOpen || !withWheel,
        month = openPicker.month,
        canShowPreviousMonth = openPicker.month > firstOfMonth(date = allowed.start),
        canShowNextMonth = openPicker.month < firstOfMonth(date = allowed.endInclusive),
        options = options,
    )
}

/** Moving the start moves the task (its length kept); moving the end resizes it. Snapped, in range. */
internal fun TaskEditor.withPicked(
    time: Instant,
    target: PickerTarget,
    config: TimelineConfig,
    range: TimeRange,
): TaskEditor {
    val picked = if (target == PickerTarget.End) {
        draft.copy(
            end = SheetTimes.withEnd(
                start = draft.start,
                newEnd = time,
                step = config.snap,
                range = range,
            ),
        )
    } else {
        SheetTimes.withStart(
            start = draft.start,
            end = draft.end,
            newStart = time,
            step = config.snap,
            range = range,
        ).let { (start, end) ->
            draft.copy(
                start = start,
                end = end,
            )
        }
    }
    return copy(draft = picked)
}

internal fun PickerState.shiftedMonth(by: Int): PickerState = copy(
    month = if (by > 0) {
        month.plus(period = DatePeriod(months = by))
    } else {
        month.minus(period = DatePeriod(months = -by))
    },
)
