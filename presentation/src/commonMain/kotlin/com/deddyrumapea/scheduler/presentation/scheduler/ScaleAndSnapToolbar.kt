package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.designsystem.SegmentedControl
import com.deddyrumapea.scheduler.presentation.designsystem.SnapChip

@Composable
fun ColumnScope.ScaleAndSnapToolbar(
    visible: Boolean,
    enabled: Boolean,
    config: TimelineConfig,
    onTimeScale: (TimeScale) -> Unit,
    onCycleSnap: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Row(
            modifier = Modifier
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 16.dp,
                )
                .alpha(alpha = if (enabled) 1f else 0.4f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            SegmentedControl(
                options = TimeScale.entries,
                selected = config.timeScale,
                label = { it.label },
                onSelect = onTimeScale,
                enabled = enabled,
                modifier = Modifier.weight(weight = 1f),
            )
            SnapChip(
                label = TimeFormat.snapChip(step = config.snap),
                onCycle = onCycleSnap,
                onOpenSettings = onOpenSettings,
                enabled = enabled,
                modifier = Modifier,
            )
        }
    }
}
