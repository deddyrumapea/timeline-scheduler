package com.deddyrumapea.scheduler.presentation.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.presentation.common.rememberUntilExitFinishes
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Elevation
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import com.deddyrumapea.scheduler.presentation.designsystem.theme.elevation
import com.deddyrumapea.scheduler.presentation.scheduler.DeletedTask
import com.deddyrumapea.scheduler.presentation.scheduler.UndoWindowMillis

@Composable
fun UndoBar(
    deleted: DeletedTask?,
    onUndo: () -> Unit,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val lastDeleted = rememberUntilExitFinishes(value = deleted)
    val countdownLineFraction = remember { Animatable(initialValue = 1f) }
    LaunchedEffect(key1 = deleted) {
        if (deleted == null) return@LaunchedEffect
        countdownLineFraction.snapTo(targetValue = 1f)
        countdownLineFraction.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = UndoWindowMillis,
                easing = LinearEasing,
            ),
        )
    }
    val shape = RoundedCornerShape(size = 14.dp)
    AnimatedVisibility(
        visible = deleted != null,
        enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
            slideInVertically(animationSpec = tween(durationMillis = 220)) { it / 2 },
        exit = fadeOut(animationSpec = tween(durationMillis = 150)),
        modifier = modifier,
    ) {
        val shownDeletion = lastDeleted ?: return@AnimatedVisibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = 52.dp)
                .elevation(
                    level = Elevation.Floating,
                    shape = shape,
                )
                .clip(shape = shape)
                .background(color = colors.ink)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 16.dp,
                        end = 6.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "Deleted \"${shownDeletion.task.title}\"",
                    style = type.label.copy(color = colors.surface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(weight = 1f),
                )
                Box(
                    modifier = Modifier
                        .height(height = TouchTargetSize)
                        .clip(shape = RoundedCornerShape(size = 10.dp))
                        .clickable(
                            role = Role.Button,
                            onClick = onUndo,
                        )
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "Undo",
                        style = type.labelStrong.copy(
                            color = colors.accentSoft,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
            CountdownLineInsetInsideBar(
                remainingFraction = countdownLineFraction.value,
                modifier = Modifier.align(alignment = Alignment.BottomStart),
            )
        }
    }
}

private val UndoCountdownHeight = 2.dp

@Composable
private fun CountdownLineInsetInsideBar(
    remainingFraction: Float,
    modifier: Modifier,
) {
    val colors = SchedulerTheme.colors
    Box(
        modifier = modifier
            .padding(
                start = 16.dp,
                end = 16.dp,
                bottom = 6.dp,
            )
            .fillMaxWidth()
            .height(height = UndoCountdownHeight)
            .background(
                color = colors.surface.copy(alpha = 0.16f),
                shape = CircleShape,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = remainingFraction)
                .height(height = UndoCountdownHeight)
                .background(
                    color = colors.surface.copy(alpha = 0.6f),
                    shape = CircleShape,
                ),
        )
    }
}
