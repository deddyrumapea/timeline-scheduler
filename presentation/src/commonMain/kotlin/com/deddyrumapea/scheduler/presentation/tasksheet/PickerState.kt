package com.deddyrumapea.scheduler.presentation.tasksheet

import kotlinx.datetime.LocalDate

data class PickerState(
    val target: PickerTarget,
    val calendarOpen: Boolean,
    val month: LocalDate,
)
