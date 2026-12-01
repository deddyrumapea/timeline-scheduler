package com.deddyrumapea.scheduler.presentation.ui.timeline

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.deddyrumapea.scheduler.presentation.ui.unitWidth
import com.deddyrumapea.scheduler.presentation.ui.MinUnitWidth
import com.deddyrumapea.scheduler.presentation.ui.MaxUnitWidth
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.deddyrumapea.scheduler.domain.model.TimeRange
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.math.sign
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * The viewport of the timeline: which span of time is on screen and how wide one unit is.
 *
 * The horizontal offset is owned here instead of a ScrollState. The content is weeks long, so the
 * header and grid are drawn for the visible window only and bars are placed from this single value.
 * Header, grid and bars read the same [scrollX], so they cannot drift apart. Owning it also makes
 * focal point zoom and edge auto-scroll a plain assignment.
 *
 * [scrollX] is only read in layout and draw lambdas, so scrolling relayouts and redraws but does not
 * recompose.
 */
@Stable
class TimelineState(
    val range: TimeRange,
    initialScale: TimeScale,
    initialUnitWidth: Dp,
    private val density: Density,
) {
    var scale by mutableStateOf(initialScale)
        private set

    var unitWidth by mutableStateOf(initialUnitWidth)
        private set

    var scrollX by mutableFloatStateOf(0f)
        private set

    var viewportWidth by mutableFloatStateOf(0f)
        private set

    /** Height of the rows area, for keeping a draft row visible above the task sheet. */
    var viewportHeight by mutableFloatStateOf(0f)
        internal set

    private var positioned = false

    val unitPx: Float get() = with(density) { unitWidth.toPx() }

    /** Pixels per millisecond. Double, because the content is hundreds of thousands of pixels wide. */
    val pxPerMs: Double get() = unitPx.toDouble() / scale.unit.inWholeMilliseconds

    val contentWidth: Float get() = (range.length.inWholeMilliseconds * pxPerMs).toFloat()

    val unitCount: Long get() = range.length.inWholeMilliseconds / scale.unit.inWholeMilliseconds

    private val maxScroll: Float get() = (contentWidth - viewportWidth).coerceAtLeast(0f)

    /** Content x of a time. Subtract [scrollX] for the on-screen x. */
    fun timeToX(time: Instant): Float = ((time - range.start).inWholeMilliseconds * pxPerMs).toFloat()

    fun xToTime(contentX: Float): Instant = range.start + (contentX / pxPerMs).roundToLong().milliseconds

    /** Time at a viewport x (0 is the left edge of the timeline). */
    fun timeAtViewport(viewportX: Float): Instant = xToTime(scrollX + viewportX)

    /** Moves the window and returns how far it actually moved (it stops at the range edges). */
    fun scrollBy(delta: Float): Float {
        val target = (scrollX + delta).coerceIn(0f, maxScroll)
        val consumed = target - scrollX
        scrollX = target
        return consumed
    }

    /** Fling-capable scrolling for `Modifier.scrollable`. */
    val scrollableState = ScrollableState { delta -> scrollBy(delta) }

    /**
     * Changes scale or zoom while keeping the time under [focalX] fixed on screen, which is what
     * makes pinch feel anchored to the fingers. Buttons and the slider pass the viewport center.
     */
    fun setGeometry(scale: TimeScale, unitWidth: Dp, focalX: Float = viewportWidth / 2f) {
        val clamped = unitWidth.coerceIn(TimelineConfig.MinUnitWidth, TimelineConfig.MaxUnitWidth)
        if (scale == this.scale && clamped == this.unitWidth) return
        val focalTime = timeAtViewport(focalX)
        this.scale = scale
        this.unitWidth = clamped
        scrollX = (timeToX(focalTime) - focalX).coerceIn(0f, maxScroll)
    }

    internal fun onViewportWidth(width: Float, now: Instant) {
        viewportWidth = width
        if (!positioned && width > 0f) {
            positioned = true
            scrollX = (timeToX(now) - width * NowAnchor).coerceIn(0f, maxScroll)
        } else {
            scrollX = scrollX.coerceIn(0f, maxScroll)
        }
    }

    /**
     * Brings [time] to [anchor] of the viewport with a critically damped spring. From more than
     * three screens away it first jumps to one screen short, so weeks never blur past and the
     * motion has the same length from anywhere.
     */
    suspend fun animateTo(time: Instant, anchor: Float = NowAnchor) {
        val target = (timeToX(time) - viewportWidth * anchor).coerceIn(0f, maxScroll)
        val distance = target - scrollX
        if (abs(distance) > viewportWidth * FarScreens) {
            scrollX = (target - sign(distance) * viewportWidth).coerceIn(0f, maxScroll)
        }
        scrollableState.animateScrollBy(
            target - scrollX,
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        )
    }

    companion object {
        /** Where "now" sits in the viewport after launch or jump to now, as a fraction of its width. */
        const val NowAnchor = 0.4f

        /** Beyond this many viewport widths, a jump to now skips ahead before animating. */
        const val FarScreens = 3f
    }
}

@Composable
fun rememberTimelineState(range: TimeRange, config: TimelineConfig): TimelineState {
    val density = LocalDensity.current
    return remember(range, density) { TimelineState(range, config.timeScale, config.unitWidth, density) }
}
