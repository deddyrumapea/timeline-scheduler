package com.deddyrumapea.scheduler.presentation.timeline

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme

@Composable
fun LiftedBarOriginGhost(
    hue: TaskHue,
    modifier: Modifier,
) {
    val solid = SchedulerTheme.colors.hue(hue = hue).liftedSolid
    Box(
        modifier = modifier
            .fillMaxHeight()
            .alpha(alpha = 0.6f)
            .dashedBorder(
                color = solid,
                width = 1.5.dp,
                radius = 8.dp,
            ),
    )
}
