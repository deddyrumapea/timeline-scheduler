package com.deddyrumapea.scheduler.presentation.tasksheet

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deddyrumapea.scheduler.presentation.common.TimeFormat
import com.deddyrumapea.scheduler.presentation.designsystem.Icons
import com.deddyrumapea.scheduler.presentation.designsystem.StrokeIcon
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private val CellHeight = 40.dp
private const val DaysPerWeek = 7
private const val UnselectableDayAlpha = 0.35f
private val MondayFirstWeekdayInitials = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
internal fun MonthCalendar(
    month: LocalDate,
    selected: LocalDate,
    today: LocalDate,
    selectableDates: ClosedRange<LocalDate>,
    canShowPrevious: Boolean,
    canShowNext: Boolean,
    onShowMonth: (by: Int) -> Unit,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = TimeFormat.monthYear(date = month),
                style = type.labelStrong.copy(
                    color = colors.ink,
                    fontSize = 15.sp,
                ),
                modifier = Modifier
                    .weight(weight = 1f)
                    .padding(start = 4.dp)
                    .semantics { heading() },
            )
            PageButton(
                icon = Icons.ChevronLeft,
                description = "Previous month",
                enabled = canShowPrevious,
            ) { onShowMonth(-1) }
            PageButton(
                icon = Icons.ChevronRight,
                description = "Next month",
                enabled = canShowNext,
            ) { onShowMonth(1) }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
        ) {
            MondayFirstWeekdayInitials.forEach {
                BasicText(
                    text = it,
                    style = type.overline.copy(
                        color = colors.ink3,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier.weight(weight = 1f),
                )
            }
        }
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                val forward = targetState > initialState
                val enter = slideInHorizontally(animationSpec = tween(durationMillis = 220)) {
                    if (forward) it / 3 else -it / 3
                } + fadeIn(animationSpec = tween(durationMillis = 220))
                val exit = slideOutHorizontally(animationSpec = tween(durationMillis = 180)) {
                    if (forward) -it / 3 else it / 3
                } + fadeOut(animationSpec = tween(durationMillis = 120))
                enter.togetherWith(exit)
            },
        ) { shownMonth ->
            MonthGrid(
                month = shownMonth,
                selected = selected,
                today = today,
                selectableDates = selectableDates,
                onPick = onPick,
            )
        }
    }
}

@Composable
private fun MonthGrid(
    month: LocalDate,
    selected: LocalDate,
    today: LocalDate,
    selectableDates: ClosedRange<LocalDate>,
    onPick: (LocalDate) -> Unit,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val leadingBlankDays = month.dayOfWeek.isoDayNumber - 1
    val daysInMonth = month.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1)).day
    val weekCount = (leadingBlankDays + daysInMonth + DaysPerWeek - 1) / DaysPerWeek
    Column {
        repeat(weekCount) { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(DaysPerWeek) { column ->
                    val dayOfMonth = week * DaysPerWeek + column - leadingBlankDays + 1
                    Box(
                        modifier = Modifier
                            .weight(weight = 1f)
                            .height(height = CellHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (dayOfMonth in 1..daysInMonth) {
                            val date = month.plus(DatePeriod(days = dayOfMonth - 1))
                            val isSelectable = date in selectableDates
                            val isSelected = date == selected
                            val isToday = date == today
                            Box(
                                modifier = Modifier
                                    .size(size = 36.dp)
                                    .clip(shape = CircleShape)
                                    .then(
                                        other = if (isSelected) {
                                            Modifier.background(
                                                color = colors.accent,
                                                shape = CircleShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .then(
                                        other = if (isToday && !isSelected) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = colors.accent,
                                                shape = CircleShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable(
                                        enabled = isSelectable,
                                        role = Role.Button,
                                    ) { onPick(date) }
                                    .semantics {
                                        contentDescription = TimeFormat.relativeDate(
                                            date = date,
                                            today = today,
                                        )
                                        this.selected = isSelected
                                    }
                                    .alpha(alpha = if (isSelectable) 1f else UnselectableDayAlpha),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = dayOfMonth.toString(),
                                    style = (if (isSelected || isToday) type.value else type.valueRegular).copy(
                                        color = when {
                                            isSelected -> colors.onAccent
                                            isToday -> colors.accentInk
                                            else -> colors.ink
                                        },
                                        fontSize = 14.sp,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size = 44.dp)
            .clip(shape = RoundedCornerShape(size = 10.dp))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description }
            .alpha(alpha = if (enabled) 1f else 0.3f),
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(
            icon = icon,
            tint = SchedulerTheme.colors.ink2,
            size = 20.dp,
            modifier = Modifier,
        )
    }
}
