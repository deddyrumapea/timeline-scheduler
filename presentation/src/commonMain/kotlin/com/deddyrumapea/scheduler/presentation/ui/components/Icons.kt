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

/** Stroke icons from the design, as 24 unit path data. Tinted at draw time. */
object Icons {
    val Sliders = icon(
        1.8f,
        "M4 7h10M18 7h2M4 17h2M10 17h10",
        "M16 5a2 2 0 1 0 0 4a2 2 0 1 0 0-4",
        "M8 15a2 2 0 1 0 0 4a2 2 0 1 0 0-4",
    )
    val Minus = icon(2f, "M6 12h12")
    val Plus = icon(2f, "M6 12h12M12 6v12")
    val Add = icon(2.2f, "M5 12h14M12 5v14")
    val ChevronLeft = icon(2.4f, "M15 6l-6 6 6 6")
    val ChevronRight = icon(2.4f, "M9 6l6 6-6 6")
    val ChevronDown = icon(2.4f, "M6 9l6 6 6-6")
    val Pencil = icon(1.8f, "M4 20h4L18.5 9.5a2.1 2.1 0 0 0-3-3L5 17v3z")
    val Copy = icon(1.8f, "M11 9h6a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2h-6a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z", "M5 15V7a2 2 0 0 1 2-2h8")
    val Trash = icon(1.8f, "M5 7h14M10 11v6M14 11v6M7 7l1 12h8l1-12M9 7V4h6v3")
    val Magnet = icon(1.8f, "M6 4v8a6 6 0 0 0 12 0V4h-4v8a2 2 0 0 1-4 0V4z", "M6 8h4M14 8h4")

    private fun icon(stroke: Float, vararg paths: String): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            paths.forEach {
                addPath(
                    pathData = addPathNodes(it),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = stroke,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}

@Composable
fun StrokeIcon(icon: ImageVector, tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Image(icon, contentDescription = null, modifier = modifier.size(size), colorFilter = ColorFilter.tint(tint))
}
