package com.deddyrumapea.scheduler.presentation.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.deddyrumapea.scheduler.domain.model.TimeScale
import com.deddyrumapea.scheduler.domain.model.TimelineConfig

// The domain keeps sizes as plain dp numbers. These read them as Compose `Dp`.

val TimelineConfig.unitWidth: Dp get() = unitWidthDp.dp
val TimelineConfig.rowHeight: Dp get() = rowHeightDp.dp
val TimeScale.defaultUnitWidth: Dp get() = defaultUnitWidthDp.dp

val TimelineConfig.Companion.MinUnitWidth: Dp get() = MinUnitWidthDp.dp
val TimelineConfig.Companion.MaxUnitWidth: Dp get() = MaxUnitWidthDp.dp
val TimelineConfig.Companion.RowHeightCompact: Dp get() = RowHeightCompactDp.dp
val TimelineConfig.Companion.RowHeightRegular: Dp get() = RowHeightRegularDp.dp
val TimelineConfig.Companion.RowHeightRoomy: Dp get() = RowHeightRoomyDp.dp

/** Below this row height the time range line inside a bar is hidden. */
val TimelineConfig.Companion.RangeLineMinRowHeight: Dp get() = 52.dp
