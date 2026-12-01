package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimeSpan
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.common.MaxUnitWidth
import com.deddyrumapea.scheduler.presentation.common.MinUnitWidth
import com.deddyrumapea.scheduler.presentation.common.unitWidth
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sign
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

@Stable
class TimelineState(
    val range: TimeSpan,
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

    var viewportHeight by mutableFloatStateOf(value = 0f)
        internal set

    private var hasInitialPosition = false

    val unitPx: Float get() = with(density) { unitWidth.toPx() }

    val pxPerMs: Double get() = unitPx.toDouble() / scale.unit.inWholeMilliseconds

    val contentWidth: Float get() = (range.length.inWholeMilliseconds * pxPerMs).toFloat()

    val unitCount: Long get() = range.length.inWholeMilliseconds / scale.unit.inWholeMilliseconds

    val composedWindow: ComposedWindow by derivedStateOf {
        val viewport = viewportWidth
        if (viewport <= 0f) {
            ComposedWindow(
                startPx = 0f,
                endPx = contentWidth,
            )
        } else {
            val viewportChunkIndex = floor(scrollX / viewport)
            ComposedWindow(
                startPx = (viewportChunkIndex - ComposedViewportsBefore) * viewport,
                endPx = (viewportChunkIndex + ComposedViewportsAfter) * viewport,
            )
        }
    }

    private val maxScroll: Float get() = (contentWidth - viewportWidth).coerceAtLeast(0f)

    fun timeToContentX(time: Instant): Float = ((time - range.start).inWholeMilliseconds * pxPerMs).toFloat()

    fun contentXToTime(contentX: Float): Instant = range.start + (contentX / pxPerMs).roundToLong().milliseconds

    fun timeAtViewport(viewportX: Float): Instant = contentXToTime(contentX = scrollX + viewportX)

    fun scrollByReturningConsumed(delta: Float): Float {
        val clampedTarget = clampScroll(x = scrollX + delta)
        val consumed = clampedTarget - scrollX
        scrollX = clampedTarget
        return consumed
    }

    val scrollableState = ScrollableState { delta -> scrollByReturningConsumed(delta = delta) }

    fun setGeometryAroundFocalX(
        scale: TimeScale,
        unitWidth: Dp,
        focalX: Float,
    ) {
        val clamped = unitWidth.coerceIn(
            TimelineConfig.MinUnitWidth,
            TimelineConfig.MaxUnitWidth,
        )
        if (scale == this.scale && clamped == this.unitWidth) return
        val timeUnderFocalX = timeAtViewport(viewportX = focalX)
        this.scale = scale
        this.unitWidth = clamped
        scrollX = clampScroll(x = timeToContentX(time = timeUnderFocalX) - focalX)
    }

    internal fun onViewportWidth(
        width: Float,
        now: Instant,
    ) {
        viewportWidth = width
        if (!hasInitialPosition && width > 0f) {
            hasInitialPosition = true
            scrollX = clampScroll(x = timeToContentX(time = now) - width * NowViewportFraction)
        } else {
            scrollX = clampScroll(x = scrollX)
        }
    }

    suspend fun animateTimeToViewportFraction(
        time: Instant,
        viewportFraction: Float,
    ) {
        val targetScrollX = clampScroll(x = timeToContentX(time = time) - viewportWidth * viewportFraction)
        jumpToOneViewportShortIfFar(targetScrollX = targetScrollX)
        scrollableState.animateScrollBy(
            value = targetScrollX - scrollX,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    private fun jumpToOneViewportShortIfFar(targetScrollX: Float) {
        val distance = targetScrollX - scrollX
        val isFar = abs(distance) > viewportWidth * SkipAheadBeyondViewportWidths
        if (isFar) {
            scrollX = clampScroll(x = targetScrollX - sign(distance) * viewportWidth)
        }
    }

    private fun clampScroll(x: Float): Float = x.coerceIn(
        0f,
        maxScroll,
    )

    companion object {
        const val NowViewportFraction = 0.4f

        const val SkipAheadBeyondViewportWidths = 3f
    }
}

@Composable
fun rememberTimelineState(
    range: TimeSpan,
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

private const val ComposedViewportsBefore = 1
private const val ComposedViewportsAfter = 2
