package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.common.rememberUntilExitFinishes
import com.deddyrumapea.scheduler.presentation.designsystem.Icons
import com.deddyrumapea.scheduler.presentation.designsystem.StrokeIcon
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

enum class NowSide { OnScreen, Ahead, Behind }

private val EdgeInset = 8.dp
private val DockedTouchTargetWidth = 104.dp
private val ChevronSlotWidth = 17.dp
private const val PressedScale = 0.96f
private val OnLineTop = 27.dp
private val DockedTop = 21.dp
private val OnLineHeight = 20.dp
private val DockedHeight = 28.dp
private val DockedShadowElevation = 8.dp
private val PillEndPadding = 7.dp
private val PillChevronEndPadding = 10.dp

@Composable
internal fun BoxScope.NowPill(
    state: TimelineState,
    now: () -> Instant,
    zone: TimeZone,
    side: NowSide,
    onJumpToNow: () -> Unit,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val haptics = LocalHapticFeedback.current
    val jump by rememberUpdatedState(newValue = onJumpToNow)
    val label = TimeFormat.timePillLabel(
        scale = state.scale,
        time = now(),
        zone = zone,
    )

    val isDockedToEdge = side != NowSide.OnScreen
    val dockFraction by animateFloatAsState(
        targetValue = if (isDockedToEdge) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
    )
    var pressed by remember { mutableStateOf(value = false) }
    val press by animateFloatAsState(
        targetValue = if (pressed) PressedScale else 1f,
        animationSpec = tween(durationMillis = 90),
    )
    val sideToKeepChevronOnWhileUndocking = rememberUntilExitFinishes(value = side.takeIf { isDockedToEdge }) ?: NowSide.Ahead
    val chevronFirst = sideToKeepChevronOnWhileUndocking == NowSide.Behind

    Row(
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints = Constraints())
                layout(
                    width = constraints.maxWidth,
                    height = constraints.maxHeight,
                ) {
                    val inset = EdgeInset.toPx()
                    val center = state.timeToContentX(time = now()) - state.scrollX
                    val maxX = (constraints.maxWidth - placeable.width - inset).coerceAtLeast(inset)
                    val x = (center - placeable.width / 2f).coerceIn(inset, maxX)
                    val top = lerp(
                        start = OnLineTop,
                        stop = DockedTop,
                        fraction = dockFraction,
                    ).toPx()
                    placeable.place(
                        x = x.roundToInt(),
                        y = top.roundToInt(),
                    )
                }
            }
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .shadow(
                elevation = lerp(
                    start = 0.dp,
                    stop = DockedShadowElevation,
                    fraction = dockFraction,
                ),
                shape = CircleShape,
                clip = false,
                ambientColor = colors.shadow,
                spotColor = colors.shadow,
            )
            .background(
                color = colors.now,
                shape = CircleShape,
            )
            .height(
                height = lerp(
                    start = OnLineHeight,
                    stop = DockedHeight,
                    fraction = dockFraction,
                ),
            )
            .padding(
                start = lerp(
                    start = PillEndPadding,
                    stop = if (chevronFirst) PillEndPadding else PillChevronEndPadding,
                    fraction = dockFraction,
                ),
                end = lerp(
                    start = PillEndPadding,
                    stop = if (chevronFirst) PillChevronEndPadding else PillEndPadding,
                    fraction = dockFraction,
                ),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (chevronFirst) {
            Chevron(
                icon = Icons.ChevronLeft,
                progress = dockFraction,
                tint = colors.onNow,
            )
        }
        BasicText(
            text = label,
            style = type.timeStrong.copy(color = colors.onNow),
            maxLines = 1,
            softWrap = false,
        )
        if (!chevronFirst) {
            Chevron(
                icon = Icons.ChevronRight,
                progress = dockFraction,
                tint = colors.onNow,
            )
        }
    }

    if (isDockedToEdge) {
        val dockedScreenEdge = if (side == NowSide.Behind) Alignment.CenterStart else Alignment.CenterEnd
        Box(
            modifier = Modifier
                .align(alignment = dockedScreenEdge)
                .width(width = DockedTouchTargetWidth)
                .fillMaxHeight()
                .pointerInput(key1 = Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        },
                        onTap = {
                            haptics.performHapticFeedback(hapticFeedbackType = HapticFeedbackType.SegmentTick)
                            jump()
                        },
                    )
                }
                .semantics {
                    role = Role.Button
                    val distance = now() - state.timeAtViewport(viewportX = state.viewportWidth / 2f)
                    val direction = if (side == NowSide.Ahead) "ahead" else "back"
                    contentDescription = "Jump to now, $label, about ${TimeFormat.spokenApproxDuration(d = distance)} $direction"
                    onClick { jump(); true }
                },
        )
    }
}

@Composable
private fun Chevron(
    icon: ImageVector,
    progress: Float,
    tint: Color,
) {
    Box(
        modifier = Modifier
            .width(width = ChevronSlotWidth * progress)
            .clipToBounds()
            .alpha(alpha = progress),
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(
            icon = icon,
            tint = tint,
            size = 14.dp,
            modifier = Modifier.padding(horizontal = 1.5.dp),
        )
    }
}
