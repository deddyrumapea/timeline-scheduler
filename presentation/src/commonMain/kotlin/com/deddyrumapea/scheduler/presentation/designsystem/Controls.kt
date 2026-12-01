package com.deddyrumapea.scheduler.presentation.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.common.rememberUntilExitFinishes
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Elevation
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Radius
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation
import com.deddyrumapea.scheduler.presentation.scheduler.DeletedTask
import com.deddyrumapea.scheduler.presentation.scheduler.UndoWindowMillis
import com.deddyrumapea.scheduler.presentation.timeline.Timeline

private val SegmentSpring = spring<Dp>(
    dampingRatio = 0.8f,
    stiffness = 600f,
)
private val TouchTargetSize = 44.dp
private val SegmentGap = 2.dp
private val SliderTrackHeight = 4.dp
private val SliderThumbSize = 24.dp
private val UndoCountdownHeight = 2.dp

@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    BoxWithConstraints(
        modifier = modifier
            .height(height = TouchTargetSize)
            .background(
                color = colors.sunken,
                shape = RoundedCornerShape(size = Radius.Md),
            )
            .padding(all = 4.dp)
            .selectableGroup(),
    ) {
        val segmentWidth = (maxWidth - SegmentGap * (options.size - 1)) / options.size
        val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
        val thumbX by animateDpAsState(
            targetValue = (segmentWidth + SegmentGap) * selectedIndex,
            animationSpec = SegmentSpring,
        )
        Box(
            modifier = Modifier
                .offset(x = thumbX)
                .width(width = segmentWidth)
                .fillMaxHeight()
                .elevation(
                    level = Elevation.Low,
                    shape = RoundedCornerShape(size = Radius.Sm),
                )
                .background(
                    color = colors.surface,
                    shape = RoundedCornerShape(size = Radius.Sm),
                ),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(space = SegmentGap)) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .width(width = segmentWidth)
                        .fillMaxHeight()
                        .clip(shape = RoundedCornerShape(size = Radius.Sm))
                        .selectable(
                            selected = isSelected,
                            enabled = enabled,
                            role = Role.Tab,
                        ) { onSelect(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = label(option),
                        style = (if (isSelected) type.labelStrong else type.label)
                            .copy(color = if (isSelected) colors.ink else colors.ink2),
                    )
                }
            }
        }
    }
}

@Composable
fun IconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    Box(
        modifier = modifier
            .size(size = TouchTargetSize)
            .clip(shape = RoundedCornerShape(size = Radius.Md))
            .clickable(
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(
            icon = icon,
            tint = colors.ink2,
            size = 22.dp,
            modifier = Modifier,
        )
    }
}

@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    emphasis: Boolean,
) {
    val colors = SchedulerTheme.colors
    Box(
        modifier = modifier
            .height(height = TouchTargetSize)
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
            style = SchedulerTheme.type.labelStrong.copy(color = if (emphasis) colors.accentInk else colors.ink2),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SnapChip(
    label: String,
    onCycle: () -> Unit,
    onOpenSettings: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    Row(
        modifier = modifier
            .height(height = TouchTargetSize)
            .clip(shape = RoundedCornerShape(size = Radius.Md))
            .background(color = colors.surface)
            .border(
                width = 1.dp,
                color = colors.line,
                shape = RoundedCornerShape(size = Radius.Md),
            )
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = "Next snap step",
                onLongClickLabel = "Timeline settings",
                onLongClick = onOpenSettings,
                onClick = onCycle,
            )
            .semantics { contentDescription = "Snap $label" }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
    ) {
        StrokeIcon(
            icon = Icons.Magnet,
            tint = colors.ink,
            size = 18.dp,
            modifier = Modifier,
        )
        BasicText(
            text = label,
            style = SchedulerTheme.type.valueRegular.copy(color = colors.ink),
        )
    }
}

@Composable
fun RowScope.ChoiceChip(
    label: String,
    selected: Boolean,
    mono: Boolean,
    onClick: () -> Unit,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val shape = RoundedCornerShape(size = Radius.Md)
    Box(
        modifier = Modifier
            .weight(weight = 1f)
            .height(height = TouchTargetSize)
            .clip(shape = shape)
            .then(
                other = if (selected) {
                    Modifier.background(color = colors.accent)
                } else {
                    Modifier.border(
                        width = 1.dp,
                        color = colors.line,
                        shape = shape,
                    )
                },
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val baseStyle = if (mono) (if (selected) type.value else type.valueRegular) else type.section
        BasicText(
            text = label,
            style = baseStyle.copy(color = if (selected) colors.onAccent else colors.ink2),
        )
    }
}

@Composable
fun ZoomPill(
    percent: Int,
    onZoomOut: () -> Unit,
    onReset: () -> Unit,
    onZoomIn: () -> Unit,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    Row(
        modifier = modifier
            .height(height = 48.dp)
            .elevation(
                level = Elevation.Floating,
                shape = CircleShape,
            )
            .background(
                color = colors.surface,
                shape = CircleShape,
            )
            .border(
                width = 1.dp,
                color = colors.line,
                shape = CircleShape,
            )
            .padding(all = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIcon(
            icon = Icons.Minus,
            description = "Zoom out",
            onClick = onZoomOut,
        )
        Box(
            modifier = Modifier
                .widthIn(min = 52.dp)
                .height(height = TouchTargetSize)
                .clip(shape = CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Reset zoom",
                    onClick = onReset,
                ),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = "$percent%",
                style = SchedulerTheme.type.valueRegular.copy(
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                ),
            )
        }
        RoundIcon(
            icon = Icons.Plus,
            description = "Zoom in",
            onClick = onZoomIn,
        )
    }
}

@Composable
private fun RoundIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size = TouchTargetSize)
            .clip(shape = CircleShape)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(
            icon = icon,
            tint = SchedulerTheme.colors.ink2,
            size = 20.dp,
            modifier = Modifier,
        )
    }
}

@Composable
fun NewTaskButton(
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val shape = RoundedCornerShape(size = 18.dp)
    Box(
        modifier = modifier
            .size(size = 56.dp)
            .elevation(
                level = Elevation.Floating,
                shape = shape,
            )
            .clip(shape = shape)
            .background(color = colors.accent)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = "New task" },
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(
            icon = Icons.Add,
            tint = colors.onAccent,
            size = 24.dp,
            modifier = Modifier,
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height = 52.dp)
            .clip(shape = RoundedCornerShape(size = Radius.Lg))
            .background(color = colors.accent)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = SchedulerTheme.type.action.copy(color = colors.onAccent),
        )
    }
}

@Composable
fun Toast(
    text: String,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    Row(
        modifier = modifier
            .height(height = TouchTargetSize)
            .elevation(
                level = Elevation.Floating,
                shape = CircleShape,
            )
            .background(
                color = colors.surface,
                shape = CircleShape,
            )
            .border(
                width = 1.dp,
                color = colors.line,
                shape = CircleShape,
            )
            .padding(
                start = 14.dp,
                end = 18.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
    ) {
        StrokeIcon(
            icon = Icons.Magnet,
            tint = colors.accentInk,
            size = 18.dp,
            modifier = Modifier,
        )
        BasicText(
            text = text,
            style = SchedulerTheme.type.label.copy(color = colors.ink),
        )
    }
}

@Composable
fun ZoomSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    description: String,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val onChange by rememberUpdatedState(newValue = onValueChange)
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier = modifier
            .height(height = TouchTargetSize)
            .adjustableByScreenReadersAsSlider(
                description = description,
                value = value,
                range = range,
                onValueChange = onValueChange,
            )
            .pointerInput(key1 = range) {
                fun update(x: Float) {
                    val positionFraction = (x / size.width).coerceIn(0f, 1f)
                    onChange(range.start + positionFraction * (range.endInclusive - range.start))
                }
                detectTapGestures { update(x = it.x) }
            }
            .pointerInput(
                key1 = range,
                key2 = "drag",
            ) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val positionFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    onChange(range.start + positionFraction * (range.endInclusive - range.start))
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = SliderTrackHeight)
                .background(
                    color = colors.sunken,
                    shape = CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .width(width = maxWidth * fraction)
                .height(height = SliderTrackHeight)
                .background(
                    color = colors.accent,
                    shape = CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .offset(x = maxWidth * fraction - SliderThumbSize / 2)
                .size(size = SliderThumbSize)
                .elevation(
                    level = Elevation.Low,
                    shape = CircleShape,
                )
                .background(
                    color = colors.surface,
                    shape = CircleShape,
                )
                .border(
                    width = 2.dp,
                    color = colors.accent,
                    shape = CircleShape,
                ),
        )
    }
}

private fun Modifier.adjustableByScreenReadersAsSlider(
    description: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
): Modifier =
    semantics {
        contentDescription = description
        progressBarRangeInfo = ProgressBarRangeInfo(
            current = value,
            range = range,
        )
        setProgress { onValueChange(it.coerceIn(range)); true }
    }

@Composable
fun UndoBar(
    deleted: DeletedTask?,
    onUndo: () -> Unit,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val lastDeleted = rememberUntilExitFinishes(value = deleted)
    val countdownLineFraction = remember { Animatable(initialValue = 1f) }
    LaunchedEffect(key1 = deleted) {
        if (deleted == null) return@LaunchedEffect
        countdownLineFraction.snapTo(targetValue = 1f)
        countdownLineFraction.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = UndoWindowMillis,
                easing = LinearEasing,
            ),
        )
    }
    val shape = RoundedCornerShape(size = 14.dp)
    AnimatedVisibility(
        visible = deleted != null,
        enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
            slideInVertically(animationSpec = tween(durationMillis = 220)) { it / 2 },
        exit = fadeOut(animationSpec = tween(durationMillis = 150)),
        modifier = modifier,
    ) {
        val shownDeletion = lastDeleted ?: return@AnimatedVisibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = 52.dp)
                .elevation(
                    level = Elevation.Floating,
                    shape = shape,
                )
                .clip(shape = shape)
                .background(color = colors.ink)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 16.dp,
                        end = 6.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "Deleted \"${shownDeletion.task.title}\"",
                    style = type.label.copy(color = colors.surface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(weight = 1f),
                )
                Box(
                    modifier = Modifier
                        .height(height = TouchTargetSize)
                        .clip(shape = RoundedCornerShape(size = 10.dp))
                        .clickable(
                            role = Role.Button,
                            onClick = onUndo,
                        )
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "Undo",
                        style = type.labelStrong.copy(
                            color = colors.accentSoft,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
            CountdownLineInsetInsideBar(
                remainingFraction = countdownLineFraction.value,
                modifier = Modifier.align(alignment = Alignment.BottomStart),
            )
        }
    }
}

@Composable
private fun CountdownLineInsetInsideBar(
    remainingFraction: Float,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    Box(
        modifier = modifier
            .padding(
                start = 16.dp,
                end = 16.dp,
                bottom = 6.dp,
            )
            .fillMaxWidth()
            .height(height = UndoCountdownHeight)
            .background(
                color = colors.surface.copy(alpha = 0.16f),
                shape = CircleShape,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = remainingFraction)
                .height(height = UndoCountdownHeight)
                .background(
                    color = colors.surface.copy(alpha = 0.6f),
                    shape = CircleShape,
                ),
        )
    }
}
