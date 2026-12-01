package com.deddyrumapea.scheduler.presentation.ui.timeline

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.deddyrumapea.scheduler.presentation.ui.rememberLastNonNull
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.deddyrumapea.scheduler.presentation.format.TimeFormat
import com.deddyrumapea.scheduler.presentation.ui.components.Icons
import com.deddyrumapea.scheduler.presentation.ui.components.StrokeIcon
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme
import kotlinx.datetime.TimeZone
import kotlin.math.roundToInt
import kotlin.time.Instant

enum class NowSide { OnScreen, Ahead, Behind }

private val EdgeInset = 8.dp
private val DockTarget = 104.dp
private val ChevronSlotWidth = 17.dp
private const val PressedScale = 0.96f

/**
 * While the now line is on screen the pill rides it as a 20 dp label. When the line scrolls out,
 * the pill clamps to that edge, grows to 28 dp with a chevron and a shadow, and becomes the
 * button back to now, so the way back lives on the axis where time is.
 *
 * Position is computed in layout from [TimelineState.scrollX], so scrolling never recomposes it;
 * only crossing the edge (a [NowSide] change) does.
 */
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
    val label = TimeFormat.pillLabel(
        scale = state.scale,
        time = now(),
        zone = zone,
    )

    val docked = side != NowSide.OnScreen
    val dock by animateFloatAsState(
        targetValue = if (docked) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
    )
    var pressed by remember { mutableStateOf(value = false) }
    val press by animateFloatAsState(
        targetValue = if (pressed) PressedScale else 1f,
        animationSpec = tween(durationMillis = 90),
    )
    // Keep the chevron on the side it docked to while it folds away on the way back.
    val lastDockedSide = rememberLastNonNull(value = side.takeIf { docked }) ?: NowSide.Ahead
    val chevronFirst = lastDockedSide == NowSide.Behind

    Row(
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints = Constraints())
                layout(
                    width = constraints.maxWidth,
                    height = constraints.maxHeight,
                ) {
                    val inset = EdgeInset.toPx()
                    val center = state.timeToX(time = now()) - state.scrollX
                    val maxX = (constraints.maxWidth - placeable.width - inset).coerceAtLeast(inset)
                    val x = (center - placeable.width / 2f).coerceIn(inset, maxX)
                    val top = lerp(
                        start = 27.dp,
                        stop = 21.dp,
                        fraction = dock,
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
                    stop = 8.dp,
                    fraction = dock,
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
                    start = 20.dp,
                    stop = 28.dp,
                    fraction = dock,
                ),
            )
            .padding(
                start = lerp(
                    start = 7.dp,
                    stop = if (chevronFirst) 7.dp else 10.dp,
                    fraction = dock,
                ),
                end = lerp(
                    start = 7.dp,
                    stop = if (chevronFirst) 10.dp else 7.dp,
                    fraction = dock,
                ),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (chevronFirst) {
            Chevron(
                icon = Icons.ChevronLeft,
                progress = dock,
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
                progress = dock,
                tint = colors.onNow,
            )
        }
    }

    if (docked) {
        // Touch target: the full header height, reaching to the screen edge.
        Box(
            modifier = Modifier
                .align(alignment = if (side == NowSide.Behind) Alignment.CenterStart else Alignment.CenterEnd)
                .width(width = DockTarget)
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
                    contentDescription = "Jump to now, $label, about ${TimeFormat.approxDuration(d = distance)} $direction"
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
