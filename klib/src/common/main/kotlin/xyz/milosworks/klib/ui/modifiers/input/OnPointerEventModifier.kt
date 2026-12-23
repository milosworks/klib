package xyz.milosworks.klib.ui.modifiers.input

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/** Calls [onEvent] when the pointer does [eventType] over the composable. See [onPointerEvent]. */
data class OnPointerEventModifier<T : UINode>(
    val eventType: PointerEventType,
    val pass: PointerEventPass,
    val onEvent: (T, PointerEvent) -> Unit,
) : Modifier.Element<OnPointerEventModifier<*>> {
    override fun mergeWith(other: OnPointerEventModifier<*>): OnPointerEventModifier<*> = other
    override fun toString(): String = "OnPointerEventModifier(eventType=$eventType, pass=$pass)"
}

/**
 * Calls [onEvent] when the pointer does [type] over this composable. It is called even if something else
 * already used the event, so check [InputEvent.isConsumed] if that matters.
 *
 * @param T Type of the node [onEvent] gets. [UINode] is enough if you don't need anything from it.
 * @param pass When it is called, compared to its parents and its children. See [PointerEventPass].
 */
@Stable
fun <T : UINode> Modifier.onPointerEvent(
    type: PointerEventType,
    pass: PointerEventPass = PointerEventPass.Main,
    onEvent: (T, PointerEvent) -> Unit,
): Modifier = this then OnPointerEventModifier(type, pass, onEvent)

/**
 * Calls [onScrollEvent] when the wheel moves over this composable. It works like [onPointerEvent].
 *
 * @param pass When it is called, compared to its parents and its children. See [PointerEventPass].
 */
@Suppress("UNCHECKED_CAST")
@Stable
fun <T : UINode> Modifier.onScroll(
    pass: PointerEventPass = PointerEventPass.Main,
    onScrollEvent: (T, ScrollEvent) -> Unit,
): Modifier = this then OnPointerEventModifier(
    PointerEventType.Scroll,
    pass,
    onScrollEvent as (T, PointerEvent) -> Unit,
)

/**
 * Calls [onDragEvent] when the mouse moves over this composable with a button held. It works like
 * [onPointerEvent]. To still get it outside of this composable, consume the [PointerEventType.Press] first.
 * [draggable] already does.
 *
 * @param pass When it is called, compared to its parents and its children. See [PointerEventPass].
 */
@Suppress("UNCHECKED_CAST")
@Stable
fun <T : UINode> Modifier.onDrag(
    pass: PointerEventPass = PointerEventPass.Main,
    onDragEvent: (T, DragEvent) -> Unit,
): Modifier = this then OnPointerEventModifier(
    PointerEventType.Drag,
    pass,
    onDragEvent as (T, PointerEvent) -> Unit,
)
