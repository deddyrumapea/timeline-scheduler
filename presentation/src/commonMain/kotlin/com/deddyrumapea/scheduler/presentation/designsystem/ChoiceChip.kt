package com.deddyrumapea.scheduler.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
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
fun RowScope.ChoiceChip(
    label: String,
    selected: Boolean,
    mono: Boolean,
    onClick: () -> Unit,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val shape = RoundedCornerShape(size = Radius.Md)
    Box(
        modifier = Modifier
            .weight(weight = 1f)
            .height(height = TouchTargetSize)
            .clip(shape = shape)
            .then(
                other = if (selected) {
                    Modifier.background(color = colors.accent)
                } else {
                    Modifier.border(
                        width = 1.dp,
                        color = colors.line,
                        shape = shape,
                    )
                },
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val baseStyle = if (mono) (if (selected) type.value else type.valueRegular) else type.section
        BasicText(
            text = label,
            style = baseStyle.copy(color = if (selected) colors.onAccent else colors.ink2),
        )
    }
}
