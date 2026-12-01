package com.deddyrumapea.scheduler.presentation.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp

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
