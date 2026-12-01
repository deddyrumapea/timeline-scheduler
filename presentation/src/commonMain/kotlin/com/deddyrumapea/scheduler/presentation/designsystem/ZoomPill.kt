package com.deddyrumapea.scheduler.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Elevation
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation

@Composable
fun ZoomPill(
    percent: Int,
    onZoomOut: () -> Unit,
    onReset: () -> Unit,
    onZoomIn: () -> Unit,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    Row(
        modifier = modifier
            .height(height = 48.dp)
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
            .padding(all = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIcon(
            icon = Icons.Minus,
            description = "Zoom out",
            onClick = onZoomOut,
        )
        Box(
            modifier = Modifier
                .widthIn(min = 52.dp)
                .height(height = TouchTargetSize)
                .clip(shape = CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Reset zoom",
                    onClick = onReset,
                ),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = "$percent%",
                style = SchedulerTheme.type.valueRegular.copy(
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                ),
            )
        }
        RoundIcon(
            icon = Icons.Plus,
            description = "Zoom in",
            onClick = onZoomIn,
        )
    }
}

@Composable
private fun RoundIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size = TouchTargetSize)
            .clip(shape = CircleShape)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(
            icon = icon,
            tint = SchedulerTheme.colors.ink2,
            size = 20.dp,
            modifier = Modifier,
        )
    }
}
