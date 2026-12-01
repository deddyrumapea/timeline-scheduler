package com.deddyrumapea.scheduler.presentation.tasksheet

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deddyrumapea.scheduler.presentation.designsystem.theme.Radius
import com.deddyrumapea.scheduler.presentation.designsystem.theme.SchedulerTheme
import kotlin.math.abs
import kotlin.time.Instant
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop

@Composable
internal fun TimeWheel(
    options: List<Instant>,
    selected: Instant,
    label: (Instant) -> String,
    onSelect: (Instant) -> Unit,
) {
    if (options.isEmpty()) return
    val colors = SchedulerTheme.colors
    val type = SchedulerTheme.type
    val haptics = LocalHapticFeedback.current
    val select by rememberUpdatedState(newValue = onSelect)
    val closestToSelected = remember(key1 = options) {
        options.indices.minBy { abs((options[it] - selected).inWholeMinutes) }
    }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = closestToSelected)
    val fling = rememberSnapFlingBehavior(lazyListState = list)
    val rowPx = with(LocalDensity.current) { WheelRow.toPx() }
    val centeredIndex by remember(key1 = options) {
        derivedStateOf {
            val pastHalfRow = list.firstVisibleItemScrollOffset > rowPx / 2
            val index = list.firstVisibleItemIndex + if (pastHalfRow) 1 else 0
            index.coerceIn(0, options.lastIndex)
        }
    }
    LaunchedEffect(
        key1 = list,
        key2 = options,
    ) {
        snapshotFlow { centeredIndex }.distinctUntilChanged().drop(1).collect {
            haptics.performHapticFeedback(hapticFeedbackType = SnapStepTick)
            select(options[it])
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height = WheelRow * WheelVisibleRows),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = WheelRow)
                .background(
                    color = colors.accentSoft,
                    shape = RoundedCornerShape(size = Radius.Md),
                ),
        )
        LazyColumn(
            state = list,
            flingBehavior = fling,
            contentPadding = PaddingValues(vertical = WheelRow),
            modifier = Modifier
                .fillMaxWidth()
                .height(height = WheelRow * WheelVisibleRows),
        ) {
            items(count = options.size) { index ->
                val isCentered = index == centeredIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height = WheelRow),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = label(options[index]),
                        style = (if (isCentered) type.value else type.valueRegular).copy(
                            color = if (isCentered) colors.accentInk else colors.ink3,
                            fontSize = 16.sp,
                        ),
                    )
                }
            }
        }
    }
}

private val WheelRow = 44.dp
private const val WheelVisibleRows = 3
private val SnapStepTick = HapticFeedbackType.SegmentFrequentTick
