package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.presentation.designsystem.Icons
import com.deddyrumapea.scheduler.presentation.designsystem.StrokeIcon
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Elevation
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation

private val ToolbarHeight = 44.dp
private val ToolbarButtonShape = RoundedCornerShape(size = 10.dp)

@Composable
internal fun SelectionToolbar(
    hue: TaskHue,
    centerX: () -> Float,
    viewportWidth: () -> Float,
    barTop: Int,
    barHeightPx: Int,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onCycleHue: () -> Unit,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val shape = RoundedCornerShape(size = 12.dp)
    Row(
        modifier = Modifier
            .zIndex(zIndex = 5f)
            .placeCenteredAboveOrBelowBar(
                centerX = centerX,
                viewportWidth = viewportWidth,
                barTop = barTop,
                barHeightPx = barHeightPx,
            )
            .semantics { contentDescription = "Task actions" }
            .elevation(
                level = Elevation.Floating,
                shape = shape,
            )
            .background(
                color = colors.ink,
                shape = shape,
            )
            .height(height = ToolbarHeight)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .height(height = ToolbarHeight)
                .clip(shape = ToolbarButtonShape)
                .clickable(
                    role = Role.Button,
                    onClick = onEdit,
                )
                .padding(
                    start = 8.dp,
                    end = 10.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StrokeIcon(
                icon = Icons.Pencil,
                tint = colors.surface,
                size = 18.dp,
                modifier = Modifier,
            )
            Spacer(modifier = Modifier.width(width = 6.dp))
            BasicText(
                text = "Edit",
                style = type.labelStrong.copy(color = colors.surface),
            )
        }
        ToolbarDivider()
        ToolbarIcon(
            icon = Icons.Copy,
            description = "Duplicate",
            onClick = onDuplicate,
        )
        ToolbarIcon(
            icon = Icons.Trash,
            description = "Delete",
            onClick = onDelete,
        )
        ToolbarDivider()
        Box(
            modifier = Modifier
                .size(size = ToolbarHeight)
                .clip(shape = ToolbarButtonShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Next color",
                    onClick = onCycleHue,
                )
                .semantics { contentDescription = "Color, ${hue.name.lowercase()}" },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(size = 24.dp)
                    .background(
                        color = colors.surface,
                        shape = CircleShape,
                    )
                    .padding(all = 2.dp)
                    .background(
                        color = colors.hue(hue = hue).liftedSolid,
                        shape = CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun ToolbarIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size = ToolbarHeight)
            .clip(shape = ToolbarButtonShape)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(
            icon = icon,
            tint = SchedulerTheme.colors.surface,
            size = 20.dp,
            modifier = Modifier,
        )
    }
}

@Composable
private fun ToolbarDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 1.dp)
            .width(width = 1.dp)
            .height(height = 20.dp)
            .background(color = SchedulerTheme.colors.ink3.copy(alpha = 0.6f)),
    )
}
