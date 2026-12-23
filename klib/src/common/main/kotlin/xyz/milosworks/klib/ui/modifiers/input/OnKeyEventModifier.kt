package xyz.milosworks.klib.ui.modifiers.input

import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/** Calls [onEvent] when a key is pressed. See [onKeyEvent]. */
data class OnKeyEventModifier(
    val onEvent: (UINode, KeyEvent) -> Unit,
) : Modifier.Element<OnKeyEventModifier> {

    override fun mergeWith(other: OnKeyEventModifier): OnKeyEventModifier =
        OnKeyEventModifier { node, event ->
            onEvent(node, event)
            if (!event.isConsumed) other.onEvent(node, event)
        }

    override fun toString(): String = "OnKeyEventModifier()"
}

/**
 * Calls [onEvent] when a key is pressed. It does not need the focus. Every composable gets it, children
 * before their parents, until one calls [InputEvent.consume]. While a modal is open only what is inside it
 * does.
 */
fun Modifier.onKeyEvent(onEvent: (UINode, KeyEvent) -> Unit): Modifier =
    this then OnKeyEventModifier(onEvent)
