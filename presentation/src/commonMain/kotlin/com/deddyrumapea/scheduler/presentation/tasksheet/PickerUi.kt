package com.deddyrumapea.scheduler.presentation.tasksheet

import kotlin.time.Instant
import kotlinx.datetime.LocalDate

data class PickerUi(
    val target: PickerTarget,
    val showsTimeWheel: Boolean,
    val value: Instant,
    val date: LocalDate,
    val allowed: ClosedRange<LocalDate>,
    val calendarOpen: Boolean,
    val month: LocalDate,
    val canShowPreviousMonth: Boolean,
    val canShowNextMonth: Boolean,
    val validTimeOptions: List<Instant>,
)
