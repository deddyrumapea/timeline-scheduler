package com.deddyrumapea.scheduler.presentation.tasksheet

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class TitleInputTest {

    private val newTaskTitle = TitleInput(
        focused = true,
        keyboardUp = false,
        keyboardShownSinceFocus = false,
        hasHadFocus = false,
    )
    private val editedTaskTitle = TitleInput(
        focused = false,
        keyboardUp = false,
        keyboardShownSinceFocus = false,
        hasHadFocus = false,
    )

    @Test
    fun aFocusedTitleKeepsTheSheetCompactWhileTheKeyboardIsComing() {
        assertTrue(newTaskTitle.keepsSheetCompact)
        assertFalse(editedTaskTitle.keepsSheetCompact)
    }

    @Test
    fun theSheetStaysCompactWhileTheKeyboardIsUp() {
        val typing = newTaskTitle
            .focusChanged(now = true)
            .keyboardChanged(up = true)
        assertTrue(typing.keepsSheetCompact)
        assertTrue(typing.keyboardShownSinceFocus)
    }

    @Test
    fun dismissingTheKeyboardWhileStillFocusedExpandsTheSheet() {
        val dismissed = newTaskTitle
            .focusChanged(now = true)
            .keyboardChanged(up = true)
            .keyboardChanged(up = false)
        assertTrue(dismissed.focused)
        assertFalse(dismissed.keepsSheetCompact)
    }

    @Test
    fun focusingAgainWaitsForTheKeyboardOnceMore() {
        val refocused = newTaskTitle
            .focusChanged(now = true)
            .keyboardChanged(up = true)
            .keyboardChanged(up = false)
            .focusChanged(now = false)
            .focusChanged(now = true)
        assertFalse(refocused.keyboardShownSinceFocus)
        assertTrue(refocused.keepsSheetCompact)
    }

    @Test
    fun onlyAnUnfocusAfterRealFocusCounts() {
        assertSame(
            expected = newTaskTitle,
            actual = newTaskTitle.focusChanged(now = false),
        )
        val blurred = newTaskTitle
            .focusChanged(now = true)
            .focusChanged(now = false)
        assertFalse(blurred.focused)
        assertTrue(blurred.hasHadFocus)
        assertFalse(blurred.keepsSheetCompact)
    }
}
