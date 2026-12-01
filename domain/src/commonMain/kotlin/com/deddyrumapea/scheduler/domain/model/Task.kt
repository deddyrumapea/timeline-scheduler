package com.deddyrumapea.scheduler.domain.model

import kotlin.time.Duration
import kotlin.time.Instant

/** Each hue maps to a tint, a foreground and a solid token in the theme. */
enum class TaskHue { Indigo, Teal, Amber, Rose, Violet, Slate }

/**
 * Stored as start and end instants (end is exclusive) rather than a start and a length, so a
 * bar's two edges map directly to the two things a user can drag.
 */
data class Task(
    val id: String,
    val title: String,
    val start: Instant,
    val end: Instant,
    val hue: TaskHue,
) {
    val duration: Duration get() = end - start
}

/** The span of time the timeline can scroll across. */
data class TimeRange(
    val start: Instant,
    val end: Instant,
) {
    val length: Duration get() = end - start
}
