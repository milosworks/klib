package xyz.milosworks.klib.ui.modifiers.input

import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/** Calls [onEvent] when a character is typed. See [onCharTyped]. */
data class OnCharTypedModifier(
    val onEvent: (UINode, CharEvent) -> Unit,
) : Modifier.Element<OnCharTypedModifier> {

    override fun mergeWith(other: OnCharTypedModifier): OnCharTypedModifier =
        OnCharTypedModifier { node, event ->
            onEvent(node, event)
            if (!event.isConsumed) other.onEvent(node, event)
        }
}

/**
 * Calls [onEvent] when a character is typed. It does not need the focus. Every composable gets it, children
 * before their parents, until one calls [InputEvent.consume]. While a modal is open only what is inside it
 * does.
 */
fun Modifier.onCharTyped(onEvent: (UINode, CharEvent) -> Unit): Modifier =
    this then OnCharTypedModifier(onEvent)
