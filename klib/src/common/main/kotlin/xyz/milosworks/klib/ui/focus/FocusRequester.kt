package xyz.milosworks.klib.ui.focus

/**
 * Gives the focus to a widget from code. Put it on the widget with
 * [Modifier.focusRequester][focusRequester], and call [requestFocus].
 *
 * ### Example
 * ```kotlin
 * val requester = remember { FocusRequester() }
 * var name by remember { mutableStateOf("") }
 *
 * TextField(value = name, onValueChange = { name = it },
 *     modifier = Modifier.focusRequester(requester))
 * Button(onClick = { requester.requestFocus() }) { Text(Component.literal("Rename")) }
 * ```
 */
class FocusRequester {
    /**
     * Gives the focus to the widget.
     *
     * @return `false` if the widget is disabled, or it is not on the top layer of the screen.
     */
    fun requestFocus(): Boolean = FocusOwner.current?.requestFocus(this) ?: false

    /**
     * Takes the focus away from the widget.
     *
     * @return `false` if it didn't have it.
     */
    fun freeFocus(): Boolean = FocusOwner.current?.freeFocus(this) ?: false
}
