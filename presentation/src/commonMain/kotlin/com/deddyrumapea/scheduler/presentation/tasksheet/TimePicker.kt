package com.deddyrumapea.scheduler.presentation.tasksheet

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.designsystem.Icons
import com.deddyrumapea.scheduler.presentation.designsystem.StrokeIcon
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Radius
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
internal fun TimePicker(
    picker: PickerUi,
    draftId: String,
    today: LocalDate,
    zone: TimeZone,
    actions: TaskSheetActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
        if (picker.showsTimeWheel) {
            DateToggle(
                text = TimeFormat.relativeDate(
                    date = picker.date,
                    today = today,
                ),
                open = picker.calendarOpen,
                onClick = actions.onToggleCalendar,
            )
        }
        AnimatedContent(
            targetState = picker.calendarOpen,
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 160)) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 120)) using
                    SizeTransform(clip = true)
            },
        ) { calendarOpen ->
            if (calendarOpen) {
                MonthCalendar(
                    month = picker.month,
                    selected = picker.date,
                    today = today,
                    selectableDates = picker.allowed,
                    canShowPrevious = picker.canShowPreviousMonth,
                    canShowNext = picker.canShowNextMonth,
                    onShowMonth = actions.onShowMonth,
                    onPick = actions.onPickDate,
                    modifier = Modifier,
                )
            } else {
                key(draftId, picker.target, picker.date) {
                    TimeWheel(
                        options = picker.validTimeOptions,
                        selected = picker.value,
                        label = { TimeFormat.hhmm(t = it.toLocalDateTime(timeZone = zone)) },
                        onSelect = actions.onPickTime,
                    )
                }
            }
        }
    }
}

@Composable
private fun DateToggle(text: String, open: Boolean, onClick: () -> Unit) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val chevronRotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height = 44.dp)
            .clip(shape = RoundedCornerShape(size = Radius.Md))
            .background(
                color = colors.sunken,
                shape = RoundedCornerShape(size = Radius.Md),
            )
            .clickable(
                role = Role.Button,
                onClickLabel = if (open) "Close calendar" else "Choose a day",
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = text,
            style = type.labelStrong.copy(color = colors.ink),
            modifier = Modifier.weight(weight = 1f),
        )
        BasicText(
            text = if (open) "Done" else "Change day",
            style = type.section.copy(color = colors.accentInk),
        )
        StrokeIcon(
            icon = Icons.ChevronDown,
            tint = colors.accentInk,
            size = 18.dp,
            modifier = Modifier
                .padding(start = 4.dp)
                .rotate(degrees = chevronRotation),
        )
    }
}
