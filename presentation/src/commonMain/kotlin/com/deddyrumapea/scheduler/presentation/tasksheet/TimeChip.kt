package com.deddyrumapea.scheduler.presentation.tasksheet

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Radius
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
internal fun TimeChip(
    label: String,
    time: Instant,
    withTime: Boolean,
    today: LocalDate,
    zone: TimeZone,
    open: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val shape = RoundedCornerShape(size = Radius.Md)
    val local = time.toLocalDateTime(timeZone = zone)
    val date = TimeFormat.relativeDate(
        date = local.date,
        today = today,
    )
    val value = if (withTime) TimeFormat.hhmm(t = local) else date
    Column(
        modifier = modifier
            .height(height = if (withTime) 72.dp else 56.dp)
            .clip(shape = shape)
            .border(
                width = if (open) 2.dp else 1.dp,
                color = if (open) colors.accent else colors.line,
                shape = shape,
            )
            .clickable(
                role = Role.Button,
                onClickLabel = "Change ${label.lowercase()}",
                onClick = onClick,
            )
            .semantics { contentDescription = if (withTime) "$label $date $value" else "$label $date" }
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(
            text = label.uppercase(),
            style = type.overline.copy(
                color = colors.ink3,
                fontSize = 11.sp,
            ),
        )
        BasicText(
            text = value,
            style = type.value.copy(
                color = colors.ink,
                fontSize = 16.sp,
            ),
            maxLines = 1,
        )
        if (withTime) {
            BasicText(
                text = date,
                style = type.caption.copy(
                    color = colors.ink2,
                    fontSize = 12.sp,
                ),
                maxLines = 1,
            )
        }
    }
}
