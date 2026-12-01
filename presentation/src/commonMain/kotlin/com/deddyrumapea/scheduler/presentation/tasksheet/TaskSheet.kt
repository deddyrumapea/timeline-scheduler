package com.deddyrumapea.scheduler.presentation.tasksheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.common.rememberUntilExitFinishes
import com.deddyrumapea.scheduler.presentation.designsystem.PrimaryButton
import com.deddyrumapea.scheduler.presentation.designsystem.TextAction
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Elevation
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Radius
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@Composable
fun TaskSheet(
    editor: TaskEditor,
    picker: PickerUi?,
    showsTimeWheel: Boolean,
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
    StartEachOpeningFromRest(
        open = open,
        swipeDownOffset = dragOffset,
    )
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

        val isKeyboardVisible = WindowInsets.ime.getBottom(density = density) > 0
        val reportKeyboardVisibility by rememberUpdatedState(newValue = actions.onKeyboardVisibilityChange)
        LaunchedEffect(key1 = isKeyboardVisible) { reportKeyboardVisibility(isKeyboardVisible) }
        val typing = editor.isSheetCompact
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

        AnimatedVisibility(
            visible = !typing,
            enter = expandVertically() + fadeIn(),
            exit = CollapseInstantlyWhileKeyboardRises,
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
                            withTime = showsTimeWheel,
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
                            withTime = showsTimeWheel,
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
                        rememberUntilExitFinishes(value = picker)?.let {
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
                        enabled = editor.canSubmit,
                        onClick = actions.onSubmit,
                        modifier = Modifier,
                    )
                }
            }
        }
    }
}

private val SheetShape = RoundedCornerShape(
    topStart = Radius.Xl,
    topEnd = Radius.Xl,
)
private val DismissDragDistance = 96.dp
private const val DismissFlingVelocity = 1500f
private val CollapseInstantlyWhileKeyboardRises = ExitTransition.None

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

@Composable
private fun StartEachOpeningFromRest(
    open: Boolean,
    swipeDownOffset: Animatable<Float, AnimationVector1D>,
) {
    LaunchedEffect(key1 = open) {
        if (open) swipeDownOffset.snapTo(targetValue = 0f)
    }
}
