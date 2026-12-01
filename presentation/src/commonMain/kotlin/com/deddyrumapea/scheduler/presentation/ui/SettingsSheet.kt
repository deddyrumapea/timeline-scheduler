package com.deddyrumapea.scheduler.presentation.ui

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
import com.deddyrumapea.scheduler.presentation.format.TimeFormat
import com.deddyrumapea.scheduler.presentation.ui.components.ChoiceChip
import com.deddyrumapea.scheduler.presentation.ui.components.Icons
import com.deddyrumapea.scheduler.presentation.ui.components.PrimaryButton
import com.deddyrumapea.scheduler.presentation.ui.components.SegmentedControl
import com.deddyrumapea.scheduler.presentation.ui.components.StrokeIcon
import com.deddyrumapea.scheduler.presentation.ui.components.TextAction
import com.deddyrumapea.scheduler.presentation.ui.components.ZoomSlider
import com.deddyrumapea.scheduler.presentation.ui.theme.Radius
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme
import kotlinx.coroutines.launch
import kotlin.time.Duration

private enum class RowSize(val label: String, val height: Dp) {
    Compact("Compact", TimelineConfig.RowHeightCompact),
    Regular("Regular", TimelineConfig.RowHeightRegular),
    Roomy("Roomy", TimelineConfig.RowHeightRoomy),
}

/** Every configurable parameter of the timeline in one sheet. Changes apply live. */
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
        shape = RoundedCornerShape(topStart = Radius.Xl, topEnd = Radius.Xl),
        containerColor = colors.surface,
        contentColor = colors.ink,
        scrimColor = colors.scrim,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 8.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .background(colors.line, RoundedCornerShape(2.dp)),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    "Timeline settings",
                    style = type.title.copy(color = colors.ink),
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                TextAction("Reset", onReset, emphasis = true)
            }

            Section("Time scale") {
                SegmentedControl(
                    options = TimeScale.entries,
                    selected = config.timeScale,
                    label = { it.label },
                    onSelect = onTimeScale,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Section("Zoom", value = "${config.unitWidth.value.toInt()} dp per $unitName") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StrokeIcon(Icons.Minus, colors.ink3, size = 18.dp)
                    ZoomSlider(
                        value = config.unitWidth.value,
                        range = TimelineConfig.MinUnitWidth.value..TimelineConfig.MaxUnitWidth.value,
                        onValueChange = { onUnitWidth(Dp(it)) },
                        description = "Zoom, dp per $unitName",
                        modifier = Modifier.weight(1f),
                    )
                    StrokeIcon(Icons.Plus, colors.ink3, size = 18.dp)
                }
            }

            Section("Snap interval") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    config.timeScale.snapOptions.forEach { step ->
                        ChoiceChip(
                            label = TimeFormat.snapChip(step),
                            selected = step == config.snap,
                            mono = step != null,
                            onClick = { onSnap(step) },
                        )
                    }
                }
            }

            Section("Row height", value = "${config.rowHeight.value.toInt()} dp") {
                SegmentedControl(
                    options = RowSize.entries,
                    selected = RowSize.entries.minBy { (it.height - config.rowHeight).value.let { d -> d * d } },
                    label = { it.label },
                    onSelect = { onRowHeight(it.height) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            PrimaryButton("Done", onClick = {
                scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
            })
        }
    }
}

@Composable
private fun Section(title: String, value: String? = null, content: @Composable () -> Unit) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(title, style = type.section.copy(color = colors.ink2), modifier = Modifier.weight(1f))
            if (value != null) BasicText(value, style = type.valueRegular.copy(color = colors.ink))
        }
        content()
    }
}
