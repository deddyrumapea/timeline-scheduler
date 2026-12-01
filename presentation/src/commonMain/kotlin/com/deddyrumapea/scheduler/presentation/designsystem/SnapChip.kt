package com.deddyrumapea.scheduler.presentation.designsystem

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Radius
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SnapChip(
    label: String,
    onCycle: () -> Unit,
    onOpenSettings: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    Row(
        modifier = modifier
            .height(height = TouchTargetSize)
            .clip(shape = RoundedCornerShape(size = Radius.Md))
            .background(color = colors.surface)
            .border(
                width = 1.dp,
                color = colors.line,
                shape = RoundedCornerShape(size = Radius.Md),
            )
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = "Next snap step",
                onLongClickLabel = "Timeline settings",
                onLongClick = onOpenSettings,
                onClick = onCycle,
            )
            .semantics { contentDescription = "Snap $label" }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
    ) {
        StrokeIcon(
            icon = Icons.Magnet,
            tint = colors.ink,
            size = 18.dp,
            modifier = Modifier,
        )
        BasicText(
            text = label,
            style = SchedulerTheme.type.valueRegular.copy(color = colors.ink),
        )
    }
}
