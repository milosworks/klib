package xyz.milosworks.klib.ui.focus

import androidx.compose.runtime.staticCompositionLocalOf

/** Moves the focus between the widgets of a screen that have [focusable]. Get it from [LocalFocusManager]. */
interface FocusManager {
    /**
     * Takes the focus away from the widget that has it.
     *
     * @param force It does nothing. It is here because Compose has it.
     */
    fun clearFocus(force: Boolean = false)

    /**
     * Moves the focus to another widget. After the last one, it goes back to the first one.
     *
     * @return `false` if there is no widget that can have the focus.
     */
    fun moveFocus(focusDirection: FocusDirection): Boolean
}

/** The [FocusManager] of the screen. It throws outside of a klib screen. */
val LocalFocusManager = staticCompositionLocalOf<FocusManager> {
    error("No FocusManager provided. Are you inside a ComposeScreen?")
}
