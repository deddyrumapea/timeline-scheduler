package com.deddyrumapea.scheduler.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
fun <T : Any> rememberUntilExitFinishes(value: T?): T? {
    val holder = remember { NonObservableHolder<T>() }
    if (value != null) holder.value = value
    return holder.value
}

private class NonObservableHolder<T : Any> {
    var value: T? = null
}
