package com.deddyrumapea.scheduler.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig
import com.deddyrumapea.scheduler.presentation.common.MaxUnitWidth
import com.deddyrumapea.scheduler.presentation.common.MinUnitWidth
import com.deddyrumapea.scheduler.presentation.common.RowHeightCompact
import com.deddyrumapea.scheduler.presentation.common.RowHeightRegular
import com.deddyrumapea.scheduler.presentation.common.RowHeightRoomy
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.common.rowHeight
import com.deddyrumapea.scheduler.presentation.common.unitWidth
import com.deddyrumapea.scheduler.presentation.designsystem.ChoiceChip
import com.deddyrumapea.scheduler.presentation.designsystem.Icons
import com.deddyrumapea.scheduler.presentation.designsystem.PrimaryButton
import com.deddyrumapea.scheduler.presentation.designsystem.SegmentedControl
import com.deddyrumapea.scheduler.presentation.designsystem.StrokeIcon
import com.deddyrumapea.scheduler.presentation.designsystem.TextAction
import com.deddyrumapea.scheduler.presentation.designsystem.ZoomSlider
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Radius
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.timeline.Timeline
import kotlin.time.Duration
import kotlinx.coroutines.launch

private enum class RowSize(
    val label: String,
    val height: Dp,
) {
    Compact(
        label = "Compact",
        height = TimelineConfig.RowHeightCompact,
    ),
    Regular(
        label = "Regular",
        height = TimelineConfig.RowHeightRegular,
    ),
    Roomy(
        label = "Roomy",
        height = TimelineConfig.RowHeightRoomy,
    ),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    config: TimelineConfig,
    onTimeScale: (TimeScale) -> Unit,
    onUnitWidth: (Dp) -> Unit,
    onSnap: (Duration?) -> Unit,
    onRowHeight: (Dp) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val unitName = config.timeScale.label.lowercase()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = Radius.Xl,
            topEnd = Radius.Xl,
        ),
        containerColor = colors.surface,
        contentColor = colors.ink,
        scrimColor = colors.scrim,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(
                        top = 8.dp,
                        bottom = 4.dp,
                    )
                    .width(width = 36.dp)
                    .height(height = 4.dp)
                    .background(
                        color = colors.line,
                        shape = RoundedCornerShape(size = 2.dp),
                    ),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(space = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = "Timeline settings",
                    style = type.title.copy(color = colors.ink),
                    modifier = Modifier
                        .weight(weight = 1f)
                        .semantics { heading() },
                )
                TextAction(
                    text = "Reset",
                    onClick = onReset,
                    modifier = Modifier,
                    emphasis = true,
                )
            }

            Section(
                title = "Time scale",
                value = null,
            ) {
                SegmentedControl(
                    options = TimeScale.entries,
                    selected = config.timeScale,
                    label = { it.label },
                    onSelect = onTimeScale,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = true,
                )
            }

            Section(
                title = "Zoom",
                value = "${config.unitWidth.value.toInt()} dp per $unitName",
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                ) {
                    StrokeIcon(
                        icon = Icons.Minus,
                        tint = colors.ink3,
                        size = 18.dp,
                        modifier = Modifier,
                    )
                    ZoomSlider(
                        value = config.unitWidth.value,
                        range = TimelineConfig.MinUnitWidth.value..TimelineConfig.MaxUnitWidth.value,
                        onValueChange = { onUnitWidth(Dp(value = it)) },
                        description = "Zoom, dp per $unitName",
                        modifier = Modifier.weight(weight = 1f),
                    )
                    StrokeIcon(
                        icon = Icons.Plus,
                        tint = colors.ink3,
                        size = 18.dp,
                        modifier = Modifier,
                    )
                }
            }

            Section(
                title = "Snap interval",
                value = null,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                    config.timeScale.snapOptions.forEach { step ->
                        ChoiceChip(
                            label = TimeFormat.snapChip(step = step),
                            selected = step == config.snap,
                            mono = step != null,
                            onClick = { onSnap(step) },
                        )
                    }
                }
            }

            Section(
                title = "Row height",
                value = "${config.rowHeight.value.toInt()} dp",
            ) {
                SegmentedControl(
                    options = RowSize.entries,
                    selected = RowSize.entries.minBy { (it.height - config.rowHeight).value.let { d -> d * d } },
                    label = { it.label },
                    onSelect = { onRowHeight(it.height) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = true,
                )
            }

            PrimaryButton(
                text = "Done",
                enabled = true,
                onClick = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                },
                modifier = Modifier,
            )
        }
    }
}

@Composable
private fun Section(title: String, value: String?, content: @Composable () -> Unit) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                text = title,
                style = type.section.copy(color = colors.ink2),
                modifier = Modifier.weight(weight = 1f),
            )
            if (value != null) {
                BasicText(
                    text = value,
                    style = type.valueRegular.copy(color = colors.ink),
                )
            }
        }
        content()
    }
}
