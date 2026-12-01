package com.deddyrumapea.scheduler.presentation.scheduler

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme

@Composable
fun MemoryOnlyNotice() {
    BasicText(
        text = "Couldn't open your saved tasks. Changes in this session won't be saved.",
        style = SchedulerTheme.type.caption.copy(color = SchedulerTheme.colors.danger),
        modifier = Modifier
            .padding(
                start = 20.dp,
                end = 20.dp,
                bottom = 12.dp,
            )
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}
