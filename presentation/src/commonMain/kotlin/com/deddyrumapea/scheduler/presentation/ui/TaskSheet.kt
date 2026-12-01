package com.deddyrumapea.scheduler.presentation.ui

import androidx.compose.runtime.getValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.key
import androidx.compose.ui.draw.rotate
import com.deddyrumapea.scheduler.presentation.ui.components.Icons
import com.deddyrumapea.scheduler.presentation.ui.components.StrokeIcon
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.presentation.state.PickerTarget
import com.deddyrumapea.scheduler.presentation.state.PickerUi
import com.deddyrumapea.scheduler.presentation.state.TaskEditor
import com.deddyrumapea.scheduler.presentation.format.TimeFormat
import com.deddyrumapea.scheduler.presentation.ui.components.PrimaryButton
import com.deddyrumapea.scheduler.presentation.ui.components.TextAction
import com.deddyrumapea.scheduler.presentation.ui.theme.Elevation
import com.deddyrumapea.scheduler.presentation.ui.theme.Radius
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.ui.theme.elevation
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Instant

private val SheetShape = RoundedCornerShape(topStart = Radius.Xl, topEnd = Radius.Xl)
private val WheelRow = 44.dp

/**
 * The one sheet for creating and editing a task. It has no scrim: the timeline above stays
 * readable, and every change previews live on the draft bar. It rides above the keyboard, and
 * swiping the header down cancels.
 */
/** Everything the task sheet can ask for. The view model answers each one. */
class TaskSheetActions(
    val onTitle: (String) -> Unit,
    val onTitleFocus: (Boolean) -> Unit,
    val onKeyboard: (Boolean) -> Unit,
    val onTogglePicker: (PickerTarget) -> Unit,
    val onToggleCalendar: () -> Unit,
    val onShowMonth: (by: Int) -> Unit,
    val onPickDate: (LocalDate) -> Unit,
    val onPickTime: (Instant) -> Unit,
    val onHue: (TaskHue) -> Unit,
    val onSubmit: () -> Unit,
    val onCancel: () -> Unit,
    val onDelete: () -> Unit,
)

@Composable
fun TaskSheet(
    editor: TaskEditor,
    picker: PickerUi?,
    withWheel: Boolean,
    today: LocalDate,
    zone: TimeZone,
    open: Boolean,
    actions: TaskSheetActions,
    modifier: Modifier = Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val draft = editor.draft
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dragOffset = remember { Animatable(0f) }
    // A swipe-down leaves the offset where the finger let go while the sheet slides out. Reopening
    // before that exit finishes reuses this composable, so start each opening from rest.
    LaunchedEffect(open) { if (open) dragOffset.snapTo(0f) }
    val cancel by rememberUpdatedState(actions.onCancel)

    Column(
        modifier
            .fillMaxWidth()
            .offset { IntOffset(0, dragOffset.value.roundToInt()) }
            .elevation(Elevation.Floating, SheetShape)
            .background(colors.surface, SheetShape)
            .semantics { paneTitle = if (editor.isNew) "New task" else "Edit task" }
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Grabber and header: drag down to dismiss.
        Column(
            Modifier.draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta -> scope.launch { dragOffset.snapTo((dragOffset.value + delta).coerceAtLeast(0f)) } },
                onDragStopped = { velocity ->
                    if (dragOffset.value > with(density) { 96.dp.toPx() } || velocity > 1500f) cancel()
                    else dragOffset.animateTo(0f, spring())
                },
            ),
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(36.dp).height(4.dp).background(colors.line, RoundedCornerShape(2.dp)))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    if (editor.isNew) "New task" else "Edit task",
                    style = type.title.copy(color = colors.ink),
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                if (editor.isNew) {
                    TextAction("Cancel", actions.onCancel)
                } else {
                    DangerAction("Delete", actions.onDelete)
                }
            }
        }

        TitleField(
            value = draft.title,
            autoFocus = editor.isNew,
            focusKey = draft.id,
            onValueChange = actions.onTitle,
            onDone = actions.onSubmit,
            onFocusChange = actions.onTitleFocus,
        )

        // While typing, the sheet shrinks to the title and a one-line summary so the draft stays
        // visible above the keyboard. The view model decides when (TitleInput); this only reports
        // the keyboard.
        val keyboardUp = WindowInsets.ime.getBottom(density) > 0
        val keyboard by rememberUpdatedState(actions.onKeyboard)
        LaunchedEffect(keyboardUp) { keyboard(keyboardUp) }
        val typing = editor.compact
        AnimatedVisibility(visible = typing, enter = fadeIn(), exit = ExitTransition.None) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(Radius.Md))
                    .clickable(role = Role.Button, onClickLabel = "Change time and color") { focusManager.clearFocus() }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    "${TimeFormat.clock(draft.start, editor.original?.start ?: draft.start, zone)} - ${TimeFormat.clock(draft.end, draft.start, zone)}",
                    style = type.value.copy(color = colors.ink),
                )
                BasicText("  ${TimeFormat.duration(draft.duration)}", style = type.valueRegular.copy(color = colors.ink3), modifier = Modifier.weight(1f))
                Box(Modifier.size(14.dp).background(colors.hue(draft.hue).solid, CircleShape))
                BasicText("  Time and color", style = type.section.copy(color = colors.accentInk))
            }
        }

        // No exit animation: collapsing happens while the keyboard is rising, and a fading copy
        // of the full content would show below the compact sheet for a few frames.
        AnimatedVisibility(visible = !typing, enter = expandVertically() + fadeIn(), exit = ExitTransition.None) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeChip(
                    label = "Starts",
                    time = draft.start,
                    withTime = withWheel,
                    today = today,
                    zone = zone,
                    open = editor.picker?.target == PickerTarget.Start,
                    onClick = {
                        focusManager.clearFocus()
                        actions.onTogglePicker(PickerTarget.Start)
                    },
                    modifier = Modifier.weight(1f),
                )
                BasicText(TimeFormat.duration(draft.duration), style = type.valueRegular.copy(color = colors.ink3, fontSize = 12.sp))
                TimeChip(
                    label = "Ends",
                    time = draft.end,
                    withTime = withWheel,
                    today = today,
                    zone = zone,
                    open = editor.picker?.target == PickerTarget.End,
                    onClick = {
                        focusManager.clearFocus()
                        actions.onTogglePicker(PickerTarget.End)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            AnimatedVisibility(
                visible = picker != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                // Keep showing the last picker while the panel collapses.
                rememberLastNonNull(picker)?.let { TimePicker(it, draft.id, today, zone, actions) }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText("Color", style = type.section.copy(color = colors.ink2))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 0.dp).selectableGroup(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TaskHue.entries.forEach { hue ->
                    val selected = hue == draft.hue
                    val solid = colors.hue(hue).solid
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .selectable(selected, role = Role.RadioButton) { actions.onHue(hue) }
                            .semantics { contentDescription = hue.name },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(32.dp)
                                .then(if (selected) Modifier.border(2.dp, solid, CircleShape) else Modifier)
                                .padding(4.dp)
                                .background(solid, CircleShape),
                        )
                    }
                }
            }
        }

        Box(Modifier.alpha(if (editor.canSubmit) 1f else 0.4f)) {
            PrimaryButton(if (editor.isNew) "Add task" else "Save", onClick = actions.onSubmit)
        }
        }
        }
    }
}

@Composable
private fun TitleField(
    value: String,
    autoFocus: Boolean,
    focusKey: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val focus = remember { FocusRequester() }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    LaunchedEffect(focusKey) { if (autoFocus) focus.requestFocus() }
    val focusChange by rememberUpdatedState(onFocusChange)
    LaunchedEffect(focused) { focusChange(focused) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText("Title", style = type.section.copy(color = colors.ink2))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            interactionSource = interaction,
            textStyle = type.label.copy(color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus)
                .semantics { contentDescription = "Title" },
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .border(if (focused) 2.dp else 1.dp, if (focused) colors.accent else colors.line, RoundedCornerShape(Radius.Md))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        BasicText("What are you working on?", style = type.label.copy(color = colors.ink3, fontSize = 16.sp))
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun TimeChip(
    label: String,
    time: Instant,
    withTime: Boolean,
    today: LocalDate,
    zone: TimeZone,
    open: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val shape = RoundedCornerShape(Radius.Md)
    val local = time.toLocalDateTime(zone)
    val date = TimeFormat.relativeDate(local.date, today)
    // With a time wheel the chip leads with the time and names the day below it. On a day or
    // week grid the date is the whole value.
    val value = if (withTime) TimeFormat.hhmm(local) else date
    Column(
        modifier
            .height(if (withTime) 72.dp else 56.dp)
            .clip(shape)
            .border(if (open) 2.dp else 1.dp, if (open) colors.accent else colors.line, shape)
            .clickable(role = Role.Button, onClickLabel = "Change ${label.lowercase()}", onClick = onClick)
            .semantics { contentDescription = if (withTime) "$label $date $value" else "$label $date" }
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(label.uppercase(), style = type.overline.copy(color = colors.ink3, fontSize = 11.sp))
        BasicText(value, style = type.value.copy(color = colors.ink, fontSize = 16.sp), maxLines = 1)
        if (withTime) BasicText(date, style = type.caption.copy(color = colors.ink2, fontSize = 12.sp), maxLines = 1)
    }
}

/**
 * The open Starts or Ends picker: a date row that flips to a month calendar, and a wheel with
 * every time of that day. On a day or week grid there is no wheel, so the calendar shows alone.
 * What it shows and what a pick does are decided by the view model.
 */
@Composable
private fun TimePicker(picker: PickerUi, draftId: String, today: LocalDate, zone: TimeZone, actions: TaskSheetActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (picker.withWheel) {
            DateToggle(TimeFormat.relativeDate(picker.date, today), open = picker.calendarOpen, onClick = actions.onToggleCalendar)
        }
        AnimatedContent(
            targetState = picker.calendarOpen,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) using SizeTransform(clip = true) },
        ) { calendar ->
            if (calendar) {
                MonthCalendar(
                    month = picker.month,
                    selected = picker.date,
                    today = today,
                    allowed = picker.allowed,
                    canShowPrevious = picker.canShowPreviousMonth,
                    canShowNext = picker.canShowNextMonth,
                    onShowMonth = actions.onShowMonth,
                    onPick = actions.onPickDate,
                )
            } else {
                key(draftId, picker.target, picker.date) {
                    TimeWheel(
                        options = picker.options,
                        selected = picker.value,
                        label = { TimeFormat.hhmm(it.toLocalDateTime(zone)) },
                        onSelect = actions.onPickTime,
                    )
                }
            }
        }
    }
}

/** The picker's date, as a row that opens and closes the calendar. */
@Composable
private fun DateToggle(text: String, open: Boolean, onClick: () -> Unit) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(200))
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(Radius.Md))
            .background(colors.sunken, RoundedCornerShape(Radius.Md))
            .clickable(role = Role.Button, onClickLabel = if (open) "Close calendar" else "Choose a day", onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(text, style = type.labelStrong.copy(color = colors.ink), modifier = Modifier.weight(1f))
        BasicText(if (open) "Done" else "Change day", style = type.section.copy(color = colors.accentInk))
        StrokeIcon(Icons.ChevronDown, colors.accentInk, size = 18.dp, modifier = Modifier.padding(start = 4.dp).rotate(turn))
    }
}

/**
 * A snapping wheel of times, three rows tall, the middle one selected. Each step that passes the
 * middle gives a light tick, like the timeline's snap steps, and updates the draft live.
 */
@Composable
private fun TimeWheel(options: List<Instant>, selected: Instant, label: (Instant) -> String, onSelect: (Instant) -> Unit) {
    if (options.isEmpty()) return
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val haptics = LocalHapticFeedback.current
    val select by rememberUpdatedState(onSelect)
    val initial = remember(options) { options.indices.minBy { abs((options[it] - selected).inWholeMinutes) } }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = initial)
    val fling = rememberSnapFlingBehavior(list)
    val rowPx = with(LocalDensity.current) { WheelRow.toPx() }
    val centered by remember(options) {
        derivedStateOf {
            val i = list.firstVisibleItemIndex + if (list.firstVisibleItemScrollOffset > rowPx / 2) 1 else 0
            i.coerceIn(0, options.lastIndex)
        }
    }
    LaunchedEffect(list, options) {
        snapshotFlow { centered }.distinctUntilChanged().drop(1).collect {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            select(options[it])
        }
    }
    Box(Modifier.fillMaxWidth().height(WheelRow * 3), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(WheelRow).background(colors.accentSoft, RoundedCornerShape(Radius.Md)))
        LazyColumn(
            state = list,
            flingBehavior = fling,
            contentPadding = PaddingValues(vertical = WheelRow),
            modifier = Modifier.fillMaxWidth().height(WheelRow * 3),
        ) {
            items(options.size) { i ->
                val isCentered = i == centered
                Box(Modifier.fillMaxWidth().height(WheelRow), contentAlignment = Alignment.Center) {
                    BasicText(
                        label(options[i]),
                        style = (if (isCentered) type.value else type.valueRegular)
                            .copy(color = if (isCentered) colors.accentInk else colors.ink3, fontSize = 16.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DangerAction(text: String, onClick: () -> Unit) {
    val colors = SchedulerTheme.colors
    Box(
        Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(Radius.Md))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = SchedulerTheme.type.labelStrong.copy(color = colors.danger))
    }
}
