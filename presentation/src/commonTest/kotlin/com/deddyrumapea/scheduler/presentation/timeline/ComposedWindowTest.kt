package com.deddyrumapea.scheduler.presentation.timeline

import kotlin.test.Test
import kotlin.test.assertEquals

class ComposedWindowTest {

    private val window = ComposedWindow(
        startPx = 1_000f,
        endPx = 4_000f,
    )

    @Test
    fun aSpanInsideTheWindowIsUnchanged() {
        assertEquals(
            expected = ClippedSpan(
                leftPx = 1_500f,
                widthPx = 200f,
            ),
            actual = window.clip(
                leftPx = 1_500f,
                widthPx = 200f,
            ),
        )
    }

    @Test
    fun aHugeSpanIsClippedToTheWindowOnBothSides() {
        assertEquals(
            expected = ClippedSpan(
                leftPx = 1_000f,
                widthPx = 3_000f,
            ),
            actual = window.clip(
                leftPx = -500_000f,
                widthPx = 1_000_000f,
            ),
        )
    }

    @Test
    fun aSpanStartingBeforeTheWindowKeepsItsVisibleEnd() {
        assertEquals(
            expected = ClippedSpan(
                leftPx = 1_000f,
                widthPx = 500f,
            ),
            actual = window.clip(
                leftPx = 0f,
                widthPx = 1_500f,
            ),
        )
    }

    @Test
    fun aSpanOutsideTheWindowHasNoWidth() {
        assertEquals(
            expected = 0f,
            actual = window.clip(
                leftPx = 5_000f,
                widthPx = 300f,
            ).widthPx,
        )
    }
}
