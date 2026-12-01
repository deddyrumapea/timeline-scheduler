package com.deddyrumapea.scheduler.presentation.ui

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
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deddyrumapea.scheduler.presentation.format.TimeFormat
import com.deddyrumapea.scheduler.presentation.ui.components.Icons
import com.deddyrumapea.scheduler.presentation.ui.components.StrokeIcon
import com.deddyrumapea.scheduler.presentation.ui.theme.SchedulerTheme
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private val CellHeight = 40.dp
private val WeekdayInitials = listOf("M", "T", "W", "T", "F", "S", "S")

/**
 * A month of days, Monday first, for the task sheet. The selected day is a filled accent circle,
 * today is ringed, and days outside [allowed] are faded and do nothing. The chevrons page months
 * with a short slide, and stop at the months [allowed] covers.
 */
@Composable
internal fun MonthCalendar(
    selected: LocalDate,
    today: LocalDate,
    allowed: ClosedRange<LocalDate>,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    var month by remember { mutableStateOf(firstOfMonth(selected)) }
    val canBack = month > firstOfMonth(allowed.start)
    val canForward = month < firstOfMonth(allowed.endInclusive)

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                TimeFormat.monthYear(month),
                style = type.labelStrong.copy(color = colors.ink, fontSize = 15.sp),
                modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
            )
            PageButton(Icons.ChevronLeft, "Previous month", canBack) { month = month.minus(DatePeriod(months = 1)) }
            PageButton(Icons.ChevronRight, "Next month", canForward) { month = month.plus(DatePeriod(months = 1)) }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
            WeekdayInitials.forEach {
                BasicText(
                    it,
                    style = type.overline.copy(color = colors.ink3, fontSize = 11.sp, textAlign = TextAlign.Center),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(tween(220)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(tween(180)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(120)))
            },
        ) { shown ->
            MonthGrid(shown, selected, today, allowed, onPick)
        }
    }
}

@Composable
private fun MonthGrid(
    month: LocalDate,
    selected: LocalDate,
    today: LocalDate,
    allowed: ClosedRange<LocalDate>,
    onPick: (LocalDate) -> Unit,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val lead = month.dayOfWeek.isoDayNumber - 1
    val days = month.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1)).day
    val weeks = (lead + days + 6) / 7
    Column {
        repeat(weeks) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val n = week * 7 + col - lead + 1
                    Box(Modifier.weight(1f).height(CellHeight), contentAlignment = Alignment.Center) {
                        if (n in 1..days) {
                            val date = month.plus(DatePeriod(days = n - 1))
                            val enabled = date in allowed
                            val isSelected = date == selected
                            val isToday = date == today
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .then(if (isSelected) Modifier.background(colors.accent, CircleShape) else Modifier)
                                    .then(if (isToday && !isSelected) Modifier.border(1.5.dp, colors.accent, CircleShape) else Modifier)
                                    .clickable(enabled = enabled, role = Role.Button) { onPick(date) }
                                    .semantics {
                                        contentDescription = TimeFormat.relativeDate(date, today)
                                        this.selected = isSelected
                                    }
                                    .alpha(if (enabled) 1f else 0.35f),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    n.toString(),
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
private fun PageButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .alpha(if (enabled) 1f else 0.3f),
        contentAlignment = Alignment.Center,
    ) {
        StrokeIcon(icon, SchedulerTheme.colors.ink2, size = 20.dp)
    }
}

private fun firstOfMonth(date: LocalDate): LocalDate = LocalDate(date.year, date.month, 1)
