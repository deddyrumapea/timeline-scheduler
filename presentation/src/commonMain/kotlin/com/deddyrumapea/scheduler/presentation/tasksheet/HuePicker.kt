package com.deddyrumapea.scheduler.presentation.tasksheet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.domain.model.TaskHue
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme

@Composable
internal fun HuePicker(selected: TaskHue, onHue: (TaskHue) -> Unit) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
        BasicText(
            text = "Color",
            style = type.section.copy(color = colors.ink2),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 0.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TaskHue.entries.forEach { hue ->
                val isSelected = hue == selected
                val solid = colors.hue(hue = hue).liftedSolid
                Box(
                    modifier = Modifier
                        .size(size = 44.dp)
                        .clip(shape = CircleShape)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                        ) { onHue(hue) }
                        .semantics { contentDescription = hue.name },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(size = 32.dp)
                            .then(
                                other = if (isSelected) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = solid,
                                        shape = CircleShape,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .padding(all = 4.dp)
                            .background(
                                color = solid,
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
    }
}
