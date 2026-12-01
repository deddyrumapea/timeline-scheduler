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

private val SheetShape = RoundedCornerShape(
    topStart = Radius.Xl,
    topEnd = Radius.Xl,
)
private val WheelRow = 44.dp
private const val WheelVisibleRows = 3
private val DismissDragDistance = 96.dp
private const val DismissFlingVelocity = 1500f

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

/**
 * The one sheet for creating and editing a task. It has no scrim: the timeline above stays
 * readable, and every change previews live on the draft bar.
 */
@Composable
fun TaskSheet(
    editor: TaskEditor,
    picker: PickerUi?,
    withWheel: Boolean,
    today: LocalDate,
    zone: TimeZone,
    open: Boolean,
    actions: TaskSheetActions,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val draft = editor.draft
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dragOffset = remember { Animatable(initialValue = 0f) }
    // A swipe-down leaves the offset where the finger let go while the sheet slides out. Reopening
    // before that exit finishes reuses this composable, so start each opening from rest.
    LaunchedEffect(key1 = open) {
        if (open) dragOffset.snapTo(targetValue = 0f)
    }
    val cancel by rememberUpdatedState(newValue = actions.onCancel)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .offset {
                IntOffset(
                    x = 0,
                    y = dragOffset.value.roundToInt(),
                )
            }
            .elevation(
                level = Elevation.Floating,
                shape = SheetShape,
            )
            .background(
                color = colors.surface,
                shape = SheetShape,
            )
            .semantics { paneTitle = if (editor.isNew) "New task" else "Edit task" }
            .navigationBarsPadding()
            .imePadding()
            .padding(
                start = 20.dp,
                end = 20.dp,
                bottom = 28.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
    ) {
        Column(
            modifier = Modifier.draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    scope.launch { dragOffset.snapTo(targetValue = (dragOffset.value + delta).coerceAtLeast(0f)) }
                },
                onDragStopped = { velocity ->
                    val draggedFarEnough = dragOffset.value > with(density) { DismissDragDistance.toPx() }
                    if (draggedFarEnough || velocity > DismissFlingVelocity) {
                        cancel()
                    } else {
                        dragOffset.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(),
                        )
                    }
                },
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = 8.dp,
                        bottom = 4.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(width = 36.dp)
                        .height(height = 4.dp)
                        .background(
                            color = colors.line,
                            shape = RoundedCornerShape(size = 2.dp),
                        ),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = if (editor.isNew) "New task" else "Edit task",
                    style = type.title.copy(color = colors.ink),
                    modifier = Modifier
                        .weight(weight = 1f)
                        .semantics { heading() },
                )
                if (editor.isNew) {
                    TextAction(
                        text = "Cancel",
                        onClick = actions.onCancel,
                        modifier = Modifier,
                        emphasis = false,
                    )
                } else {
                    DangerAction(
                        text = "Delete",
                        onClick = actions.onDelete,
                    )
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

        // The view model decides when the sheet goes compact (TitleInput); this only reports the
        // keyboard.
        val keyboardUp = WindowInsets.ime.getBottom(density = density) > 0
        val keyboard by rememberUpdatedState(newValue = actions.onKeyboard)
        LaunchedEffect(key1 = keyboardUp) { keyboard(keyboardUp) }
        val typing = editor.compact
        AnimatedVisibility(
            visible = typing,
            enter = fadeIn(),
            exit = ExitTransition.None,
        ) {
            CompactSummary(
                editor = editor,
                zone = zone,
                onClick = { focusManager.clearFocus() },
            )
        }

        // No exit animation: collapsing happens while the keyboard is rising, and a fading copy
        // of the full content would show below the compact sheet for a few frames.
        AnimatedVisibility(
            visible = !typing,
            enter = expandVertically() + fadeIn(),
            exit = ExitTransition.None,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(space = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                    ) {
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
                            modifier = Modifier.weight(weight = 1f),
                        )
                        BasicText(
                            text = TimeFormat.duration(d = draft.duration),
                            style = type.valueRegular.copy(
                                color = colors.ink3,
                                fontSize = 12.sp,
                            ),
                        )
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
                            modifier = Modifier.weight(weight = 1f),
                        )
                    }
                    AnimatedVisibility(
                        visible = picker != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        rememberLastNonNull(value = picker)?.let {
                            TimePicker(
                                picker = it,
                                draftId = draft.id,
                                today = today,
                                zone = zone,
                                actions = actions,
                            )
                        }
                    }
                }

                HuePicker(
                    selected = draft.hue,
                    onHue = actions.onHue,
                )

                Box(modifier = Modifier.alpha(alpha = if (editor.canSubmit) 1f else 0.4f)) {
                    PrimaryButton(
                        text = if (editor.isNew) "Add task" else "Save",
                        onClick = actions.onSubmit,
                        modifier = Modifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactSummary(editor: TaskEditor, zone: TimeZone, onClick: () -> Unit) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val draft = editor.draft
    val start = TimeFormat.clock(
        time = draft.start,
        reference = editor.original?.start ?: draft.start,
        zone = zone,
    )
    val end = TimeFormat.clock(
        time = draft.end,
        reference = draft.start,
        zone = zone,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height = 44.dp)
            .clip(shape = RoundedCornerShape(size = Radius.Md))
            .clickable(
                role = Role.Button,
                onClickLabel = "Change time and color",
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = "$start - $end",
            style = type.value.copy(color = colors.ink),
        )
        BasicText(
            text = "  ${TimeFormat.duration(d = draft.duration)}",
            style = type.valueRegular.copy(color = colors.ink3),
            modifier = Modifier.weight(weight = 1f),
        )
        Box(
            modifier = Modifier
                .size(size = 14.dp)
                .background(
                    color = colors.hue(hue = draft.hue).solid,
                    shape = CircleShape,
                ),
        )
        BasicText(
            text = "  Time and color",
            style = type.section.copy(color = colors.accentInk),
        )
    }
}

@Composable
private fun HuePicker(selected: TaskHue, onHue: (TaskHue) -> Unit) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
        BasicText(
            text = "Color",
            style = type.section.copy(color = colors.ink2),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 0.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TaskHue.entries.forEach { hue ->
                val isSelected = hue == selected
                val solid = colors.hue(hue = hue).solid
                Box(
                    modifier = Modifier
                        .size(size = 44.dp)
                        .clip(shape = CircleShape)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                        ) { onHue(hue) }
                        .semantics { contentDescription = hue.name },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(size = 32.dp)
                            .then(
                                other = if (isSelected) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = solid,
                                        shape = CircleShape,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .padding(all = 4.dp)
                            .background(
                                color = solid,
                                shape = CircleShape,
                            ),
                    )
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
    LaunchedEffect(key1 = focusKey) {
        if (autoFocus) focus.requestFocus()
    }
    val focusChange by rememberUpdatedState(newValue = onFocusChange)
    LaunchedEffect(key1 = focused) { focusChange(focused) }
    Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
        BasicText(
            text = "Title",
            style = type.section.copy(color = colors.ink2),
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            interactionSource = interaction,
            textStyle = type.label.copy(
                color = colors.ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            ),
            cursorBrush = SolidColor(value = colors.accent),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester = focus)
                .semantics { contentDescription = "Title" },
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height = 52.dp)
                        .border(
                            width = if (focused) 2.dp else 1.dp,
                            color = if (focused) colors.accent else colors.line,
                            shape = RoundedCornerShape(size = Radius.Md),
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        BasicText(
                            text = "What are you working on?",
                            style = type.label.copy(
                                color = colors.ink3,
                                fontSize = 16.sp,
                            ),
                        )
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
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val shape = RoundedCornerShape(size = Radius.Md)
    val local = time.toLocalDateTime(timeZone = zone)
    val date = TimeFormat.relativeDate(
        date = local.date,
        today = today,
    )
    val value = if (withTime) TimeFormat.hhmm(t = local) else date
    Column(
        modifier = modifier
            .height(height = if (withTime) 72.dp else 56.dp)
            .clip(shape = shape)
            .border(
                width = if (open) 2.dp else 1.dp,
                color = if (open) colors.accent else colors.line,
                shape = shape,
            )
            .clickable(
                role = Role.Button,
                onClickLabel = "Change ${label.lowercase()}",
                onClick = onClick,
            )
            .semantics { contentDescription = if (withTime) "$label $date $value" else "$label $date" }
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(
            text = label.uppercase(),
            style = type.overline.copy(
                color = colors.ink3,
                fontSize = 11.sp,
            ),
        )
        BasicText(
            text = value,
            style = type.value.copy(
                color = colors.ink,
                fontSize = 16.sp,
            ),
            maxLines = 1,
        )
        if (withTime) {
            BasicText(
                text = date,
                style = type.caption.copy(
                    color = colors.ink2,
                    fontSize = 12.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TimePicker(
    picker: PickerUi,
    draftId: String,
    today: LocalDate,
    zone: TimeZone,
    actions: TaskSheetActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
        if (picker.withWheel) {
            DateToggle(
                text = TimeFormat.relativeDate(
                    date = picker.date,
                    today = today,
                ),
                open = picker.calendarOpen,
                onClick = actions.onToggleCalendar,
            )
        }
        AnimatedContent(
            targetState = picker.calendarOpen,
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 160)) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 120)) using
                    SizeTransform(clip = true)
            },
        ) { calendarOpen ->
            if (calendarOpen) {
                MonthCalendar(
                    month = picker.month,
                    selected = picker.date,
                    today = today,
                    allowed = picker.allowed,
                    canShowPrevious = picker.canShowPreviousMonth,
                    canShowNext = picker.canShowNextMonth,
                    onShowMonth = actions.onShowMonth,
                    onPick = actions.onPickDate,
                    modifier = Modifier,
                )
            } else {
                key(draftId, picker.target, picker.date) {
                    TimeWheel(
                        options = picker.options,
                        selected = picker.value,
                        label = { TimeFormat.hhmm(t = it.toLocalDateTime(timeZone = zone)) },
                        onSelect = actions.onPickTime,
                    )
                }
            }
        }
    }
}

@Composable
private fun DateToggle(text: String, open: Boolean, onClick: () -> Unit) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val chevronRotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height = 44.dp)
            .clip(shape = RoundedCornerShape(size = Radius.Md))
            .background(
                color = colors.sunken,
                shape = RoundedCornerShape(size = Radius.Md),
            )
            .clickable(
                role = Role.Button,
                onClickLabel = if (open) "Close calendar" else "Choose a day",
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = text,
            style = type.labelStrong.copy(color = colors.ink),
            modifier = Modifier.weight(weight = 1f),
        )
        BasicText(
            text = if (open) "Done" else "Change day",
            style = type.section.copy(color = colors.accentInk),
        )
        StrokeIcon(
            icon = Icons.ChevronDown,
            tint = colors.accentInk,
            size = 18.dp,
            modifier = Modifier
                .padding(start = 4.dp)
                .rotate(degrees = chevronRotation),
        )
    }
}

/** Each step that passes the middle row gives a light tick, like the timeline's snap steps. */
@Composable
private fun TimeWheel(
    options: List<Instant>,
    selected: Instant,
    label: (Instant) -> String,
    onSelect: (Instant) -> Unit,
) {
    if (options.isEmpty()) return
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val haptics = LocalHapticFeedback.current
    val select by rememberUpdatedState(newValue = onSelect)
    val closestToSelected = remember(key1 = options) {
        options.indices.minBy { abs((options[it] - selected).inWholeMinutes) }
    }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = closestToSelected)
    val fling = rememberSnapFlingBehavior(lazyListState = list)
    val rowPx = with(LocalDensity.current) { WheelRow.toPx() }
    val centered by remember(key1 = options) {
        derivedStateOf {
            val pastHalfRow = list.firstVisibleItemScrollOffset > rowPx / 2
            val index = list.firstVisibleItemIndex + if (pastHalfRow) 1 else 0
            index.coerceIn(0, options.lastIndex)
        }
    }
    LaunchedEffect(
        key1 = list,
        key2 = options,
    ) {
        snapshotFlow { centered }.distinctUntilChanged().drop(1).collect {
            haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.SegmentFrequentTick)
            select(options[it])
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height = WheelRow * WheelVisibleRows),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = WheelRow)
                .background(
                    color = colors.accentSoft,
                    shape = RoundedCornerShape(size = Radius.Md),
                ),
        )
        LazyColumn(
            state = list,
            flingBehavior = fling,
            contentPadding = PaddingValues(vertical = WheelRow),
            modifier = Modifier
                .fillMaxWidth()
                .height(height = WheelRow * WheelVisibleRows),
        ) {
            items(count = options.size) { index ->
                val isCentered = index == centered
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height = WheelRow),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = label(options[index]),
                        style = (if (isCentered) type.value else type.valueRegular).copy(
                            color = if (isCentered) colors.accentInk else colors.ink3,
                            fontSize = 16.sp,
                        ),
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
        modifier = Modifier
            .height(height = 44.dp)
            .clip(shape = RoundedCornerShape(size = Radius.Md))
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = SchedulerTheme.type.labelStrong.copy(color = colors.danger),
        )
    }
}
