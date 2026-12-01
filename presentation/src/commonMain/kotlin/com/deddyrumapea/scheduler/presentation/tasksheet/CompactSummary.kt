package com.deddyrumapea.scheduler.presentation.tasksheet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Radius
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import kotlinx.datetime.TimeZone

@Composable
internal fun CompactSummary(editor: TaskEditor, zone: TimeZone, onClick: () -> Unit) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val draft = editor.draft
    val start = TimeFormat.sheetChipTime(
        time = draft.start,
        reference = editor.original?.start ?: draft.start,
        zone = zone,
    )
    val end = TimeFormat.sheetChipTime(
        time = draft.end,
        reference = draft.start,
        zone = zone,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height = 44.dp)
            .clip(shape = RoundedCornerShape(size = Radius.Md))
            .clickable(
                role = Role.Button,
                onClickLabel = "Change time and color",
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = "$start - $end",
            style = type.value.copy(color = colors.ink),
        )
        BasicText(
            text = "  ${TimeFormat.duration(d = draft.duration)}",
            style = type.valueRegular.copy(color = colors.ink3),
            modifier = Modifier.weight(weight = 1f),
        )
        Box(
            modifier = Modifier
                .size(size = 14.dp)
                .background(
                    color = colors.hue(hue = draft.hue).liftedSolid,
                    shape = CircleShape,
                ),
        )
        BasicText(
            text = "  Time and color",
            style = type.section.copy(color = colors.accentInk),
        )
    }
}
