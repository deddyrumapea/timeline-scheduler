package com.deddyrumapea.scheduler.presentation.common

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig

val TimelineConfig.unitWidth: Dp get() = unitWidthDp.dp
val TimelineConfig.rowHeight: Dp get() = rowHeightDp.dp
val TimeScale.defaultUnitWidth: Dp get() = defaultUnitWidthDp.dp

val TimelineConfig.Companion.MinUnitWidth: Dp get() = MinUnitWidthDp.dp
val TimelineConfig.Companion.MaxUnitWidth: Dp get() = MaxUnitWidthDp.dp
val TimelineConfig.Companion.RowHeightCompact: Dp get() = RowHeightCompactDp.dp
val TimelineConfig.Companion.RowHeightRegular: Dp get() = RowHeightRegularDp.dp
val TimelineConfig.Companion.RowHeightRoomy: Dp get() = RowHeightRoomyDp.dp

val TimelineConfig.Companion.RangeLineMinRowHeight: Dp get() = 52.dp
