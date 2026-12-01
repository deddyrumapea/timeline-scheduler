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
 * A task being created or edited in the sheet, with the sheet's own state. The [draft] is shown
 * live on the timeline. [original] is null for a new task. [index] is the row the draft occupies.
 */
data class TaskEditor(
    val draft: Task,
    val original: Task?,
    val index: Int,
    /** The open Starts or Ends picker, or null when both are closed. */
    val picker: PickerState? = null,
    val title: TitleInput = TitleInput(focused = original == null),
) {
    val isNew: Boolean get() = original == null
    val canSubmit: Boolean get() = draft.title.isNotBlank()

    /** While typing, the sheet shrinks to the title and a one-line summary. */
    val compact: Boolean get() = title.compact
}

enum class PickerTarget { Start, End }

/** An open picker: which edge it edits, whether the calendar is showing, and the month shown. */
data class PickerState(val target: PickerTarget, val calendarOpen: Boolean, val month: LocalDate)

/**
 * The title field's phase, from focus and keyboard reports. A new task opens focused, so the
 * sheet is compact from its first frame instead of flashing the full layout until the keyboard
 * arrives. Once the keyboard has been up and goes away, the sheet expands again.
 */
data class TitleInput(
    val focused: Boolean,
    val keyboardUp: Boolean = false,
    val keyboardSeen: Boolean = false,
    /** The field reports "unfocused" on its first frame, before focus lands. Ignore until real focus. */
    val hadFocus: Boolean = false,
) {
    val compact: Boolean get() = keyboardUp || (focused && !keyboardSeen)

    fun focusChanged(now: Boolean): TitleInput = when {
        now -> copy(focused = true, hadFocus = true, keyboardSeen = false)
        hadFocus -> copy(focused = false)
        else -> this
    }

    fun keyboardChanged(up: Boolean): TitleInput = copy(keyboardUp = up, keyboardSeen = keyboardSeen || up)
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

internal fun firstOfMonth(date: LocalDate): LocalDate = LocalDate(date.year, date.month, 1)

/** Dates the open picker accepts: inside the range, and for Ends not before the start's day. */
internal fun TaskEditor.allowedDates(target: PickerTarget, range: TimeRange, zone: TimeZone): ClosedRange<LocalDate> {
    val all = SheetTimes.dates(range, zone)
    return if (target == PickerTarget.End) maxOf(all.start, draft.start.toLocalDateTime(zone).date)..all.endInclusive else all
}

internal fun TaskEditor.pickerUi(config: TimelineConfig, range: TimeRange, zone: TimeZone): PickerUi? {
    val p = picker ?: return null
    val value = if (p.target == PickerTarget.End) draft.end else draft.start
    val date = value.toLocalDateTime(zone).date
    val allowed = allowedDates(p.target, range, zone)
    val withWheel = SheetTimes.hasTimeWheel(config.snap)
    val length = draft.end - draft.start
    val min = TimeMath.minDuration(config.snap)
    val options = if (!withWheel) emptyList() else SheetTimes.dayOptions(date, SheetTimes.wheelStep(config.snap), zone).filter {
        if (p.target == PickerTarget.End) it >= draft.start + min && it <= range.end
        else it >= range.start && it + length <= range.end
    }
    return PickerUi(
        target = p.target,
        withWheel = withWheel,
        value = value,
        date = date,
        allowed = allowed,
        calendarOpen = p.calendarOpen || !withWheel,
        month = p.month,
        canShowPreviousMonth = p.month > firstOfMonth(allowed.start),
        canShowNextMonth = p.month < firstOfMonth(allowed.endInclusive),
        options = options,
    )
}

/** Moving the start moves the task (its length kept); moving the end resizes it. Snapped, in range. */
internal fun TaskEditor.withPicked(time: Instant, target: PickerTarget, config: TimelineConfig, range: TimeRange): TaskEditor {
    val d = draft
    val next = if (target == PickerTarget.End) d.copy(end = SheetTimes.withEnd(d.start, time, config.snap, range))
    else SheetTimes.withStart(d.start, d.end, time, config.snap, range).let { (s, e) -> d.copy(start = s, end = e) }
    return copy(draft = next)
}

internal fun PickerState.shiftedMonth(by: Int): PickerState =
    copy(month = if (by > 0) month.plus(DatePeriod(months = by)) else month.minus(DatePeriod(months = -by)))
