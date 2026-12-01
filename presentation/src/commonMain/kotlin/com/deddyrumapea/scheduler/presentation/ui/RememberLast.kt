package com.deddyrumapea.scheduler.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * The latest non-null [value], kept after [value] turns null. Content that animates out (a sheet
 * sliding down, a bar fading, a pill folding away) keeps showing what it showed instead of going
 * blank on its first exit frame.
 *
 * The holder is not snapshot state on purpose: it is written during composition, and every
 * caller already recomposes when [value] changes.
 */
@Composable
fun <T : Any> rememberLastNonNull(value: T?): T? {
    val holder = remember { Holder<T>() }
    if (value != null) holder.value = value
    return holder.value
}

private class Holder<T : Any> {
    var value: T? = null
}
