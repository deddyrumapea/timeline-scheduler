package com.deddyrumapea.scheduler.presentation.designsystem

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Elevation
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Radius
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation

@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    BoxWithConstraints(
        modifier = modifier
            .height(height = TouchTargetSize)
            .background(
                color = colors.sunken,
                shape = RoundedCornerShape(size = Radius.Md),
            )
            .padding(all = 4.dp)
            .selectableGroup(),
    ) {
        val segmentWidth = (maxWidth - SegmentGap * (options.size - 1)) / options.size
        val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
        val thumbX by animateDpAsState(
            targetValue = (segmentWidth + SegmentGap) * selectedIndex,
            animationSpec = SegmentSpring,
        )
        Box(
            modifier = Modifier
                .offset(x = thumbX)
                .width(width = segmentWidth)
                .fillMaxHeight()
                .elevation(
                    level = Elevation.Low,
                    shape = RoundedCornerShape(size = Radius.Sm),
                )
                .background(
                    color = colors.surface,
                    shape = RoundedCornerShape(size = Radius.Sm),
                ),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(space = SegmentGap)) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .width(width = segmentWidth)
                        .fillMaxHeight()
                        .clip(shape = RoundedCornerShape(size = Radius.Sm))
                        .selectable(
                            selected = isSelected,
                            enabled = enabled,
                            role = Role.Tab,
                        ) { onSelect(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = label(option),
                        style = (if (isSelected) type.labelStrong else type.label)
                            .copy(color = if (isSelected) colors.ink else colors.ink2),
                    )
                }
            }
        }
    }
}

private val SegmentSpring = spring<Dp>(
    dampingRatio = 0.8f,
    stiffness = 600f,
)
private val SegmentGap = 2.dp
