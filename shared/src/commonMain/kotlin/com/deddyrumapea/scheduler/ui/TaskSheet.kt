package com.deddyrumapea.scheduler.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import com.deddyrumapea.scheduler.model.TaskHue
import com.deddyrumapea.scheduler.model.TimeRange
import com.deddyrumapea.scheduler.model.TimelineConfig
import com.deddyrumapea.scheduler.state.TaskEditor
import com.deddyrumapea.scheduler.timeline.TimeFormat
import com.deddyrumapea.scheduler.timeline.TimeMath
import com.deddyrumapea.scheduler.ui.components.PrimaryButton
import com.deddyrumapea.scheduler.ui.components.TextAction
import com.deddyrumapea.scheduler.ui.theme.Elevation
import com.deddyrumapea.scheduler.ui.theme.Radius
import com.deddyrumapea.scheduler.ui.theme.SchedulerTheme
import com.deddyrumapea.scheduler.ui.theme.elevation
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private enum class Wheel { None, Start, End }

private val SheetShape = RoundedCornerShape(topStart = Radius.Xl, topEnd = Radius.Xl)
private val WheelRow = 44.dp
private const val WheelSpan = 48

/**
 * The one sheet for creating and editing a task. It has no scrim: the timeline above stays
 * readable, and every change previews live on the draft bar. It rides above the keyboard, and
 * swiping the header down cancels.
 */
@Composable
fun TaskSheet(
    editor: TaskEditor,
    config: TimelineConfig,
    range: TimeRange,
    zone: TimeZone,
    onTitle: (String) -> Unit,
    onTimes: (start: Instant, end: Instant) -> Unit,
    onHue: (TaskHue) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val draft = editor.draft
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var wheel by remember(draft.id) { mutableStateOf(Wheel.None) }
    // A new task's title is focused as the sheet opens, so treat it as focused from the first frame.
    var titleFocused by remember(draft.id) { mutableStateOf(editor.isNew) }
    var keyboardSeen by remember(draft.id) { mutableStateOf(false) }
    val dragOffset = remember { Animatable(0f) }
    val cancel by rememberUpdatedState(onCancel)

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
                    TextAction("Cancel", onCancel)
                } else {
                    DangerAction("Delete", onDelete)
                }
            }
        }

        TitleField(
            value = draft.title,
            autoFocus = editor.isNew,
            focusKey = draft.id,
            onValueChange = onTitle,
            onDone = { if (editor.canSubmit) onSubmit() },
            onFocusChange = { focused ->
                titleFocused = focused
                if (focused) {
                    wheel = Wheel.None
                    keyboardSeen = false
                }
            },
        )

        // While typing, the sheet shrinks to the title and a one-line time summary so the draft
        // stays visible above the keyboard. Typing starts with title focus, not when the keyboard
        // finally appears, so a new task opens compact instead of flashing the full sheet first.
        // Once the keyboard has been up and goes away (back, or tapping the summary) the sheet
        // expands again.
        val keyboardUp = WindowInsets.ime.getBottom(density) > 0
        LaunchedEffect(keyboardUp) { if (keyboardUp) keyboardSeen = true }
        val typing = keyboardUp || (titleFocused && !keyboardSeen)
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

        val step = config.snap ?: 5.minutes
        val min = TimeMath.minDuration(config.snap)
        // No exit animation: collapsing happens while the keyboard is rising, and a fading copy
        // of the full content would show below the compact sheet for a few frames.
        AnimatedVisibility(visible = !typing, enter = expandVertically() + fadeIn(), exit = ExitTransition.None) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeChip(
                    label = "Starts",
                    value = TimeFormat.clock(draft.start, editor.original?.start ?: draft.start, zone),
                    open = wheel == Wheel.Start,
                    onClick = {
                        focusManager.clearFocus()
                        wheel = if (wheel == Wheel.Start) Wheel.None else Wheel.Start
                    },
                    modifier = Modifier.weight(1f),
                )
                BasicText(TimeFormat.duration(draft.duration), style = type.valueRegular.copy(color = colors.ink3, fontSize = 12.sp))
                TimeChip(
                    label = "Ends",
                    value = TimeFormat.clock(draft.end, draft.start, zone),
                    open = wheel == Wheel.End,
                    onClick = {
                        focusManager.clearFocus()
                        wheel = if (wheel == Wheel.End) Wheel.None else Wheel.End
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            AnimatedVisibility(
                visible = wheel != Wheel.None,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                // Options are built once when the wheel opens, so they stay put while it scrolls.
                val openWheel = remember(wheel) { wheel }
                val options = remember(openWheel, draft.id) {
                    when (openWheel) {
                        Wheel.End -> (1..WheelSpan * 2).map { draft.start + min + step * (it - 1) }.filter { it <= range.end }
                        else -> (-WheelSpan..WheelSpan).map { TimeMath.snap(draft.start, config.snap, range.start) + step * it }
                            .filter { it >= range.start && it <= range.end - min }
                    }
                }
                val reference = remember(openWheel, draft.id) { draft.start }
                TimeWheel(
                    options = options,
                    selected = if (openWheel == Wheel.End) draft.end else draft.start,
                    label = { TimeFormat.clock(it, reference, zone) },
                    onSelect = { picked ->
                        if (openWheel == Wheel.End) onTimes(draft.start, maxOf(picked, draft.start + min))
                        else onTimes(picked, if (draft.end - picked < min) picked + min else draft.end)
                    },
                )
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
                            .selectable(selected, role = Role.RadioButton) { onHue(hue) }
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
            PrimaryButton(if (editor.isNew) "Add task" else "Save", onClick = { if (editor.canSubmit) onSubmit() })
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
    // The field is unfocused on its first frame, before the focus request lands. Reporting that
    // would briefly flip the sheet to its full layout, so only report a loss of real focus.
    var hadFocus by remember(focusKey) { mutableStateOf(false) }
    LaunchedEffect(focused) {
        if (focused) hadFocus = true
        if (focused || hadFocus) focusChange(focused)
    }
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
private fun TimeChip(label: String, value: String, open: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val shape = RoundedCornerShape(Radius.Md)
    Column(
        modifier
            .height(56.dp)
            .clip(shape)
            .border(if (open) 2.dp else 1.dp, if (open) colors.accent else colors.line, shape)
            .clickable(role = Role.Button, onClickLabel = "Change ${label.lowercase()} time", onClick = onClick)
            .semantics { contentDescription = "$label $value" }
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(label.uppercase(), style = type.overline.copy(color = colors.ink3, fontSize = 11.sp))
        BasicText(value, style = type.value.copy(color = colors.ink, fontSize = 16.sp))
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
