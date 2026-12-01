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
    var scale by mutableStateOf(value = initialScale)
        private set

    var unitWidth by mutableStateOf(value = initialUnitWidth)
        private set

    var scrollX by mutableFloatStateOf(value = 0f)
        private set

    var viewportWidth by mutableFloatStateOf(value = 0f)
        private set

    /** Read to keep a draft row visible above the task sheet. */
    var viewportHeight by mutableFloatStateOf(value = 0f)
        internal set

    private var hasInitialPosition = false

    val unitPx: Float get() = with(density) { unitWidth.toPx() }

    /** Double, because the content is hundreds of thousands of pixels wide. */
    val pxPerMs: Double get() = unitPx.toDouble() / scale.unit.inWholeMilliseconds

    val contentWidth: Float get() = (range.length.inWholeMilliseconds * pxPerMs).toFloat()

    val unitCount: Long get() = range.length.inWholeMilliseconds / scale.unit.inWholeMilliseconds

    private val maxScroll: Float get() = (contentWidth - viewportWidth).coerceAtLeast(0f)

    /** Content x of a time. Subtract [scrollX] for the on-screen x. */
    fun timeToX(time: Instant): Float = ((time - range.start).inWholeMilliseconds * pxPerMs).toFloat()

    fun xToTime(contentX: Float): Instant = range.start + (contentX / pxPerMs).roundToLong().milliseconds

    fun timeAtViewport(viewportX: Float): Instant = xToTime(contentX = scrollX + viewportX)

    /** Returns how far the window actually moved, since it stops at the range edges. */
    fun scrollBy(delta: Float): Float {
        val target = clampScroll(x = scrollX + delta)
        val consumed = target - scrollX
        scrollX = target
        return consumed
    }

    val scrollableState = ScrollableState { delta -> scrollBy(delta = delta) }

    /**
     * Keeps the time under [focalX] fixed on screen, which is what makes pinch feel anchored to the
     * fingers.
     */
    fun setGeometry(
        scale: TimeScale,
        unitWidth: Dp,
        focalX: Float,
    ) {
        val clamped = unitWidth.coerceIn(
            TimelineConfig.MinUnitWidth,
            TimelineConfig.MaxUnitWidth,
        )
        if (scale == this.scale && clamped == this.unitWidth) return
        val focalTime = timeAtViewport(viewportX = focalX)
        this.scale = scale
        this.unitWidth = clamped
        scrollX = clampScroll(x = timeToX(time = focalTime) - focalX)
    }

    internal fun onViewportWidth(
        width: Float,
        now: Instant,
    ) {
        viewportWidth = width
        if (!hasInitialPosition && width > 0f) {
            hasInitialPosition = true
            scrollX = clampScroll(x = timeToX(time = now) - width * NowAnchor)
        } else {
            scrollX = clampScroll(x = scrollX)
        }
    }

    /**
     * Brings [time] to [anchor] of the viewport with a critically damped spring. From far away it
     * first jumps to one screen short, so weeks never blur past and the motion has the same length
     * from anywhere.
     */
    suspend fun animateTo(
        time: Instant,
        anchor: Float,
    ) {
        val target = clampScroll(x = timeToX(time = time) - viewportWidth * anchor)
        val distance = target - scrollX
        if (abs(distance) > viewportWidth * FarScreens) {
            scrollX = clampScroll(x = target - sign(distance) * viewportWidth)
        }
        scrollableState.animateScrollBy(
            value = target - scrollX,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    private fun clampScroll(x: Float): Float = x.coerceIn(
        0f,
        maxScroll,
    )

    companion object {
        /** Where "now" sits in the viewport after launch or jump to now, as a fraction of its width. */
        const val NowAnchor = 0.4f

        /** Beyond this many viewport widths, a jump to now skips ahead before animating. */
        const val FarScreens = 3f
    }
}

@Composable
fun rememberTimelineState(
    range: TimeRange,
    config: TimelineConfig,
): TimelineState {
    val density = LocalDensity.current
    return remember(
        key1 = range,
        key2 = density,
    ) {
        TimelineState(
            range = range,
            initialScale = config.timeScale,
            initialUnitWidth = config.unitWidth,
            density = density,
        )
    }
}
