package com.deddyrumapea.scheduler.presentation.ui.components

import com.deddyrumapea.scheduler.presentation.ui.rememberLastNonNull
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.deddyrumapea.scheduler.presentation.state.DeletedTask
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.ui.theme.Elevation
import com.deddyrumapea.scheduler.presentation.ui.theme.Radius
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.ui.theme.elevation

private val SegmentSpring = spring<Dp>(dampingRatio = 0.8f, stiffness = 600f)

/** Segmented control: a sunken track with a surface thumb that slides with the snap spring. */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    BoxWithConstraints(
        modifier
            .height(44.dp)
            .background(colors.sunken, RoundedCornerShape(Radius.Md))
            .padding(4.dp)
            .selectableGroup(),
    ) {
        val gap = 2.dp
        val segment = (maxWidth - gap * (options.size - 1)) / options.size
        val index = options.indexOf(selected).coerceAtLeast(0)
        val thumbX by animateDpAsState((segment + gap) * index, SegmentSpring)
        Box(
            Modifier
                .offset(x = thumbX)
                .width(segment)
                .fillMaxHeight()
                .elevation(Elevation.Low, RoundedCornerShape(Radius.Sm))
                .background(colors.surface, RoundedCornerShape(Radius.Sm)),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    Modifier
                        .width(segment)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(Radius.Sm))
                        .selectable(isSelected, enabled = enabled, role = Role.Tab) { onSelect(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        label(option),
                        style = (if (isSelected) type.labelStrong else type.label)
                            .copy(color = if (isSelected) colors.ink else colors.ink2),
                    )
                }
            }
        }
    }
}

/** 44 dp square icon button. */
@Composable
fun IconButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SchedulerTheme.colors
    Box(
        modifier
            .size(44.dp)
            .clip(RoundedCornerShape(Radius.Md))
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(icon, colors.ink2)
    }
}

/** 44 dp text button. */
@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, emphasis: Boolean = false) {
    val colors = SchedulerTheme.colors
    Box(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(Radius.Md))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = SchedulerTheme.type.labelStrong.copy(color = if (emphasis) colors.accentInk else colors.ink2))
    }
}

/** The toolbar snap chip: tap cycles the step, long press opens the full sheet. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SnapChip(label: String, onCycle: () -> Unit, onOpenSettings: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    val colors = SchedulerTheme.colors
    Row(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(Radius.Md))
            .background(colors.surface)
            .border(1.dp, colors.line, RoundedCornerShape(Radius.Md))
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StrokeIcon(Icons.Magnet, colors.ink, size = 18.dp)
        BasicText(label, style = SchedulerTheme.type.valueRegular.copy(color = colors.ink))
    }
}

/** A selectable chip in a row of chips (snap interval in the sheet). */
@Composable
fun RowScope.ChoiceChip(label: String, selected: Boolean, mono: Boolean, onClick: () -> Unit) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val shape = RoundedCornerShape(Radius.Md)
    Box(
        Modifier
            .weight(1f)
            .height(44.dp)
            .clip(shape)
            .then(if (selected) Modifier.background(colors.accent) else Modifier.border(1.dp, colors.line, shape))
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val base = if (mono) (if (selected) type.value else type.valueRegular) else type.section
        BasicText(label, style = base.copy(color = if (selected) colors.onAccent else colors.ink2))
    }
}

/** Floating zoom pill: minus, value (tap resets to 100%), plus. */
@Composable
fun ZoomPill(percent: Int, onZoomOut: () -> Unit, onReset: () -> Unit, onZoomIn: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SchedulerTheme.colors
    Row(
        modifier
            .height(48.dp)
            .elevation(Elevation.Floating, CircleShape)
            .background(colors.surface, CircleShape)
            .border(1.dp, colors.line, CircleShape)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIcon(Icons.Minus, "Zoom out", onZoomOut)
        Box(
            Modifier
                .widthIn(min = 52.dp)
                .height(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClickLabel = "Reset zoom", onClick = onReset),
            contentAlignment = Alignment.Center,
        ) {
            BasicText("$percent%", style = SchedulerTheme.type.valueRegular.copy(color = colors.ink, textAlign = TextAlign.Center))
        }
        RoundIcon(Icons.Plus, "Zoom in", onZoomIn)
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(icon, SchedulerTheme.colors.ink2, size = 20.dp)
    }
}

/** New task button. 56 dp square, radius 18. */
@Composable
fun NewTaskButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SchedulerTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .size(56.dp)
            .elevation(Elevation.Floating, shape)
            .clip(shape)
            .background(colors.accent)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "New task" },
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(Icons.Add, colors.onAccent, size = 24.dp)
    }
}

/** Primary button, 52 tall, radius 16. One per surface. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SchedulerTheme.colors
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(Radius.Lg))
            .background(colors.accent)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = SchedulerTheme.type.action.copy(color = colors.onAccent))
    }
}

/** The bottom toast shown while dragging: "Snapping to 15 min". */
@Composable
fun Toast(text: String, modifier: Modifier = Modifier) {
    val colors = SchedulerTheme.colors
    Row(
        modifier
            .height(44.dp)
            .elevation(Elevation.Floating, CircleShape)
            .background(colors.surface, CircleShape)
            .border(1.dp, colors.line, CircleShape)
            .padding(start = 14.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StrokeIcon(Icons.Magnet, colors.accentInk, size = 18.dp)
        BasicText(text, style = SchedulerTheme.type.label.copy(color = colors.ink))
    }
}

/**
 * The zoom slider: a 4 dp track and a 24 dp thumb. Drawn by hand to match the design, with
 * slider semantics so screen readers can still adjust it.
 */
@Composable
fun ZoomSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = SchedulerTheme.colors
    val onChange by rememberUpdatedState(onValueChange)
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier
            .height(44.dp)
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(value, range)
                setProgress { onValueChange(it.coerceIn(range)); true }
            }
            .pointerInput(range) {
                fun update(x: Float) {
                    val f = (x / size.width).coerceIn(0f, 1f)
                    onChange(range.start + f * (range.endInclusive - range.start))
                }
                detectTapGestures { update(it.x) }
            }
            .pointerInput(range, "drag") {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val f = (change.position.x / size.width).coerceIn(0f, 1f)
                    onChange(range.start + f * (range.endInclusive - range.start))
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(4.dp).background(colors.sunken, CircleShape))
        Box(Modifier.width(maxWidth * fraction).height(4.dp).background(colors.accent, CircleShape))
        Box(
            Modifier
                .offset(x = maxWidth * fraction - 12.dp)
                .size(24.dp)
                .elevation(Elevation.Low, CircleShape)
                .background(colors.surface, CircleShape)
                .border(2.dp, colors.accent, CircleShape),
        )
    }
}

/**
 * "Deleted "Lunch"" with Undo, instead of a confirm dialog. A line along the bottom counts down
 * the 5 seconds it stays; after that the deletion is final.
 */
@Composable
fun UndoBar(
    deleted: DeletedTask?,
    onUndo: (DeletedTask) -> Unit,
    onTimeout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val last = rememberLastNonNull(deleted)
    val remaining = remember { Animatable(1f) }
    val timeout by rememberUpdatedState(onTimeout)
    LaunchedEffect(deleted) {
        if (deleted == null) return@LaunchedEffect
        remaining.snapTo(1f)
        remaining.animateTo(0f, tween(UndoMillis, easing = LinearEasing))
        timeout()
    }
    val shape = RoundedCornerShape(14.dp)
    AnimatedVisibility(
        visible = deleted != null,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
        exit = fadeOut(tween(150)),
        modifier = modifier,
    ) {
        val d = last ?: return@AnimatedVisibility
        Box(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .elevation(Elevation.Floating, shape)
                .clip(shape)
                .background(colors.ink)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Row(
                Modifier.fillMaxSize().padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    "Deleted \"${d.task.title}\"",
                    style = type.label.copy(color = colors.surface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = { onUndo(d) })
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("Undo", style = type.labelStrong.copy(color = colors.accentSoft, fontWeight = FontWeight.Bold))
                }
            }
            // Countdown, inset so it reads as a line inside the bar rather than a broken edge.
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, end = 16.dp, bottom = 6.dp)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(colors.surface.copy(alpha = 0.16f), CircleShape),
            ) {
                Box(Modifier.fillMaxWidth(remaining.value).height(2.dp).background(colors.surface.copy(alpha = 0.6f), CircleShape))
            }
        }
    }
}

private const val UndoMillis = 5_000
