package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import kotlin.time.Instant

private val NowLineWidth = 2.dp
private const val OffScreenNowLineAlpha = 0.35f
private const val NowLineZIndex = 1f

@Composable
internal fun NowLine(
    state: TimelineState,
    now: () -> Instant,
) {
    val color = SchedulerTheme.colors.now
    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(zIndex = NowLineZIndex)
            .drawBehind {
                val nowX = state.timeToContentX(time = now()) - state.scrollX
                val lineWidth = NowLineWidth.toPx()
                val lineSize = Size(
                    width = lineWidth,
                    height = size.height,
                )
                when {
                    nowX < 0f -> drawRect(
                        color = color.copy(alpha = OffScreenNowLineAlpha),
                        topLeft = Offset(
                            x = 0f,
                            y = 0f,
                        ),
                        size = lineSize,
                    )
                    nowX > size.width -> drawRect(
                        color = color.copy(alpha = OffScreenNowLineAlpha),
                        topLeft = Offset(
                            x = size.width - lineWidth,
                            y = 0f,
                        ),
                        size = lineSize,
                    )
                    else -> drawRect(
                        color = color,
                        topLeft = Offset(
                            x = nowX - lineWidth / 2,
                            y = 0f,
                        ),
                        size = lineSize,
                    )
                }
            },
    )
}
