package com.deddyrumapea.scheduler.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Elevation
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation

@Composable
fun NewTaskButton(
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val shape = RoundedCornerShape(size = 18.dp)
    Box(
        modifier = modifier
            .size(size = 56.dp)
            .elevation(
                level = Elevation.Floating,
                shape = shape,
            )
            .clip(shape = shape)
            .background(color = colors.accent)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = "New task" },
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(
            icon = Icons.Add,
            tint = colors.onAccent,
            size = 24.dp,
            modifier = Modifier,
        )
    }
}
