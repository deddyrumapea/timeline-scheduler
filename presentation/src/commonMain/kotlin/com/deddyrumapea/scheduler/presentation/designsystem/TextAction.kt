package com.deddyrumapea.scheduler.presentation.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Radius
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme

@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    emphasis: Boolean,
) {
    val colors = SchedulerTheme.colors
    Box(
        modifier = modifier
            .height(height = TouchTargetSize)
            .clip(shape = RoundedCornerShape(size = Radius.Md))
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = SchedulerTheme.type.labelStrong.copy(color = if (emphasis) colors.accentInk else colors.ink2),
        )
    }
}
