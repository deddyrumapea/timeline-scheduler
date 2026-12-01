package com.deddyrumapea.scheduler.domain.model

import kotlin.time.Duration
import kotlin.time.Instant

data class TimeSpan(
    val start: Instant,
    val end: Instant,
) {
    val length: Duration get() = end - start
}
