package com.deddyrumapea.scheduler.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Elevation
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation

@Composable
fun Toast(
    text: String,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    Row(
        modifier = modifier
            .height(height = TouchTargetSize)
            .elevation(
                level = Elevation.Floating,
                shape = CircleShape,
            )
            .background(
                color = colors.surface,
                shape = CircleShape,
            )
            .border(
                width = 1.dp,
                color = colors.line,
                shape = CircleShape,
            )
            .padding(
                start = 14.dp,
                end = 18.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
    ) {
        StrokeIcon(
            icon = Icons.Magnet,
            tint = colors.accentInk,
            size = 18.dp,
            modifier = Modifier,
        )
        BasicText(
            text = text,
            style = SchedulerTheme.type.label.copy(color = colors.ink),
        )
    }
}
