package xyz.milosworks.klib.ui.focus

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/** Lets a widget have the focus. See [focusable]. */
data class FocusableModifier(
    val enabled: Boolean,
    val interactionSource: MutableInteractionSource?,
) : Modifier.Element<FocusableModifier> {
    override fun mergeWith(other: FocusableModifier): FocusableModifier = other
}

/**
 * Calls [onFocusChanged] when the focus changes. See
 * [Modifier.onFocusChanged][xyz.milosworks.klib.ui.focus.onFocusChanged].
 */
data class OnFocusChangedModifier(
    val onFocusChanged: (FocusState) -> Unit,
) : Modifier.Element<OnFocusChangedModifier> {
    override fun mergeWith(other: OnFocusChangedModifier): OnFocusChangedModifier = other
}

/** Lets [focusRequester] find the widget. See [Modifier.focusRequester][xyz.milosworks.klib.ui.focus.focusRequester]. */
data class FocusRequesterModifier(
    val focusRequester: FocusRequester,
) : Modifier.Element<FocusRequesterModifier> {
    override fun mergeWith(other: FocusRequesterModifier): FocusRequesterModifier = other
}

/**
 * Lets a widget have the focus. It gets it with a click, with Tab, or from a [FocusRequester].
 *
 * ### Example
 * ```kotlin
 * val source = remember { MutableInteractionSource() }
 * val focused by source.collectIsFocusedAsState()
 *
 * Spacer(Modifier.size(20).focusable(interactionSource = source)
 *     .border(if (focused) KColor.WHITE else KColor.GRAY))
 * ```
 *
 * @param enabled With `false` it can't get the focus. If it already has it, it doesn't lose it.
 * @param interactionSource Where it reports that it got or lost the focus.
 */
@Stable
fun Modifier.focusable(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
): Modifier = this then FocusableModifier(enabled, interactionSource)

/**
 * Calls [onFocusChanged] when this widget, or one inside it, gets or loses the focus. Sometimes it is
 * called again with the same state.
 */
@Stable
fun Modifier.onFocusChanged(onFocusChanged: (FocusState) -> Unit): Modifier =
    this then OnFocusChangedModifier(onFocusChanged)

/**
 * Lets [focusRequester] give the focus to this widget. It needs [focusable] too, and text fields already
 * have it.
 */
@Stable
fun Modifier.focusRequester(focusRequester: FocusRequester): Modifier =
    this then FocusRequesterModifier(focusRequester)
