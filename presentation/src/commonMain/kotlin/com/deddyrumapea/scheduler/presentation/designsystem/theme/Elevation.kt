package com.deddyrumapea.scheduler.presentation.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class Elevation(val blur: Dp) {
    Low(blur = 1.5.dp),
    Floating(blur = 8.dp),
    Drag(blur = 18.dp),
}

@Composable
fun Modifier.elevation(
    level: Elevation,
    shape: Shape,
): Modifier {
    val shadowColor = SchedulerTheme.colors.shadow
    return shadow(
        elevation = level.blur,
        shape = shape,
        clip = false,
        ambientColor = shadowColor,
        spotColor = shadowColor,
    )
}
