package com.deddyrumapea.scheduler.domain.model

import kotlin.time.Duration
import kotlin.time.Instant

enum class TaskHue { Indigo, Teal, Amber, Rose, Violet, Slate }

data class Task(
    val id: String,
    val title: String,
    val start: Instant,
    val end: Instant,
    val hue: TaskHue,
) {
    val duration: Duration get() = end - start
}

data class ScrollableTimeRange(
    val start: Instant,
    val end: Instant,
) {
    val length: Duration get() = end - start
}
