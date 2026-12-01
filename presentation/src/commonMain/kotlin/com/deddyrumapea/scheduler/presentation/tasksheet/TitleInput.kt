package com.deddyrumapea.scheduler.presentation.tasksheet

data class TitleInput(
    val focused: Boolean,
    val keyboardUp: Boolean,
    val keyboardShownSinceFocus: Boolean,
    // The field reports "unfocused" on its first frame before focus lands, so the first unfocused report is ignored.
    val hasHadFocus: Boolean,
) {
    private val isAwaitingKeyboard: Boolean get() = focused && !keyboardShownSinceFocus

    val keepsSheetCompact: Boolean get() = keyboardUp || isAwaitingKeyboard

    fun focusChanged(now: Boolean): TitleInput = when {
        now -> copy(
            focused = true,
            hasHadFocus = true,
            keyboardShownSinceFocus = false,
        )
        hasHadFocus -> copy(focused = false)
        else -> this
    }

    fun keyboardChanged(up: Boolean): TitleInput = copy(
        keyboardUp = up,
        keyboardShownSinceFocus = keyboardShownSinceFocus || up,
    )
}
