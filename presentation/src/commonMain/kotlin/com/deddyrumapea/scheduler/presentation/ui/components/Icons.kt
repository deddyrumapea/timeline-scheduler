package com.deddyrumapea.scheduler.presentation.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val IconDefaultSize = 24.dp
private const val IconViewportSize = 24f
private val UntintedStrokeReplacedByStrokeIconTint = SolidColor(value = Color.Black)

object Icons {
    val Sliders = strokeIcon(
        strokeWidth = 1.8f,
        "M4 7h10M18 7h2M4 17h2M10 17h10",
        "M16 5a2 2 0 1 0 0 4a2 2 0 1 0 0-4",
        "M8 15a2 2 0 1 0 0 4a2 2 0 1 0 0-4",
    )
    val Minus = strokeIcon(
        strokeWidth = 2f,
        "M6 12h12",
    )
    val Plus = strokeIcon(
        strokeWidth = 2f,
        "M6 12h12M12 6v12",
    )
    val Add = strokeIcon(
        strokeWidth = 2.2f,
        "M5 12h14M12 5v14",
    )
    val ChevronLeft = strokeIcon(
        strokeWidth = 2.4f,
        "M15 6l-6 6 6 6",
    )
    val ChevronRight = strokeIcon(
        strokeWidth = 2.4f,
        "M9 6l6 6-6 6",
    )
    val ChevronDown = strokeIcon(
        strokeWidth = 2.4f,
        "M6 9l6 6 6-6",
    )
    val Pencil = strokeIcon(
        strokeWidth = 1.8f,
        "M4 20h4L18.5 9.5a2.1 2.1 0 0 0-3-3L5 17v3z",
    )
    val Copy = strokeIcon(
        strokeWidth = 1.8f,
        "M11 9h6a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2h-6a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z",
        "M5 15V7a2 2 0 0 1 2-2h8",
    )
    val Trash = strokeIcon(
        strokeWidth = 1.8f,
        "M5 7h14M10 11v6M14 11v6M7 7l1 12h8l1-12M9 7V4h6v3",
    )
    val Magnet = strokeIcon(
        strokeWidth = 1.8f,
        "M6 4v8a6 6 0 0 0 12 0V4h-4v8a2 2 0 0 1-4 0V4z",
        "M6 8h4M14 8h4",
    )

    private fun strokeIcon(
        strokeWidth: Float,
        vararg paths: String,
    ): ImageVector =
        ImageVector.Builder(
            defaultWidth = IconDefaultSize,
            defaultHeight = IconDefaultSize,
            viewportWidth = IconViewportSize,
            viewportHeight = IconViewportSize,
        ).apply {
            paths.forEach {
                addPath(
                    pathData = addPathNodes(pathStr = it),
                    stroke = UntintedStrokeReplacedByStrokeIconTint,
                    strokeLineWidth = strokeWidth,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}

@Composable
fun StrokeIcon(
    icon: ImageVector,
    tint: Color,
    size: Dp,
    modifier: Modifier,
) {
    Image(
        imageVector = icon,
        contentDescription = null,
        modifier = modifier.size(size = size),
        colorFilter = ColorFilter.tint(color = tint),
    )
}
