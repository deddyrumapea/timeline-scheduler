package com.deddyrumapea.scheduler.presentation.timeline

data class ComposedWindow(
    val startPx: Float,
    val endPx: Float,
) {
    fun clip(
        leftPx: Float,
        widthPx: Float,
    ): ClippedSpan {
        val clippedLeftPx = maxOf(leftPx, startPx)
        val clippedRightPx = minOf(leftPx + widthPx, endPx)
        return ClippedSpan(
            leftPx = clippedLeftPx,
            widthPx = maxOf(clippedRightPx - clippedLeftPx, 0f),
        )
    }
}
