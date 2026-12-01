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
import androidx.compose.ui.graphics.graphicsLayer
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

/** Where "now" is relative to the visible window. */
enum class NowSide { OnScreen, Ahead, Behind }

private val EdgeInset = 8.dp
private val DockTarget = 104.dp

/**
 * The now pill. While the now line is on screen it rides the line as a 20 dp label. When the line
 * scrolls out, the pill clamps to that edge, grows to 28 dp with a chevron and a shadow, and
 * becomes the button that brings the timeline back to now. One object, two roles: nothing new
 * appears on screen, and the way back lives on the axis where time is.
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
    val jump by rememberUpdatedState(onJumpToNow)
    val label = TimeFormat.pillLabel(state.scale, now(), zone)

    val docked = side != NowSide.OnScreen
    val dock by animateFloatAsState(if (docked) 1f else 0f, tween(180))
    var pressed by remember { mutableStateOf(false) }
    val press by animateFloatAsState(if (pressed) 0.96f else 1f, tween(90))
    // Keep the chevron on the side it docked to while it folds away on the way back.
    val lastDocked = rememberLastNonNull(side.takeIf { docked }) ?: NowSide.Ahead
    val chevronFirst = lastDocked == NowSide.Behind

    Row(
        Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(Constraints())
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val inset = EdgeInset.toPx()
                    val center = state.timeToX(now()) - state.scrollX
                    val maxX = (constraints.maxWidth - placeable.width - inset).coerceAtLeast(inset)
                    val x = (center - placeable.width / 2f).coerceIn(inset, maxX)
                    val top = lerp(27.dp, 21.dp, dock).toPx()
                    placeable.place(x.roundToInt(), top.roundToInt())
                }
            }
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .shadow(lerp(0.dp, 8.dp, dock), CircleShape, clip = false, ambientColor = colors.shadow, spotColor = colors.shadow)
            .background(colors.now, CircleShape)
            .height(lerp(20.dp, 28.dp, dock))
            .padding(
                start = lerp(7.dp, if (chevronFirst) 7.dp else 10.dp, dock),
                end = lerp(7.dp, if (chevronFirst) 10.dp else 7.dp, dock),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (chevronFirst) Chevron(Icons.ChevronLeft, dock, colors.onNow)
        BasicText(label, style = type.timeStrong.copy(color = colors.onNow), maxLines = 1, softWrap = false)
        if (!chevronFirst) Chevron(Icons.ChevronRight, dock, colors.onNow)
    }

    if (docked) {
        // Touch target: the full header height, reaching to the screen edge.
        Box(
            Modifier
                .align(if (side == NowSide.Behind) Alignment.CenterStart else Alignment.CenterEnd)
                .width(DockTarget)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        },
                        onTap = {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            jump()
                        },
                    )
                }
                .semantics {
                    role = Role.Button
                    val distance = now() - state.timeAtViewport(state.viewportWidth / 2f)
                    val direction = if (side == NowSide.Ahead) "ahead" else "back"
                    contentDescription = "Jump to now, $label, about ${TimeFormat.approxDuration(distance)} $direction"
                    onClick { jump(); true }
                },
        )
    }
}

@Composable
private fun Chevron(icon: androidx.compose.ui.graphics.vector.ImageVector, progress: Float, tint: androidx.compose.ui.graphics.Color) {
    Box(Modifier.width(17.dp * progress).clipToBounds().alpha(progress), contentAlignment = Alignment.Center) {
        StrokeIcon(icon, tint, size = 14.dp, modifier = Modifier.padding(horizontal = 1.5.dp))
    }
}
