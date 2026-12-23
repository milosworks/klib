package xyz.milosworks.klib.ui.util.extensions

import net.minecraft.client.gui.screens.Screen
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.modifiers.input.*

/**
 * Sends [event] to [node] and to everything inside it until something consumes it. Children get it before their
 * parents, and the ones on top get it first. The mouse uses [PointerDispatcher] instead.
 *
 * @param process Gives the event to a node.
 */
internal fun <T : InputEvent> Screen.processInputEvent(
    node: LayoutNode,
    event: T,
    process: (LayoutNode, T) -> Unit
) {
    for (child in node.childrenByHitPriority()) {
        if (event.isConsumed) break
        processInputEvent(child, event, process)
    }

    if (!event.isConsumed) process(node, event)
}

/**
 * Sends [PointerEventType.Enter] and [PointerEventType.Exit] to the nodes the pointer moved to and from.
 * Only the topmost node under the pointer and its parents are hovered, the same ones a click would reach.
 *
 * @param root The root of the top layer.
 * @return The topmost node under the pointer, or `null` if there is none or nothing listens to hovers.
 */
internal fun Screen.processHoverEvents(root: LayoutNode, mouseX: Double, mouseY: Double): LayoutNode? {
    if (!root.subtreeHasHoverHandlers()) return null

    val topmost = topmostAt(root, mouseX.toInt(), mouseY.toInt())
    var node = topmost
    while (node != null) {
        node.hoverCandidate = true
        node = node.parent
    }
    applyHover(root, mouseX, mouseY)
    return topmost
}

private fun topmostAt(node: LayoutNode, mouseX: Int, mouseY: Int): LayoutNode? {
    if (node.clipsOut(mouseX, mouseY)) return null

    val children = node.childrenByHitPriority()
    for (i in children.indices) topmostAt(children[i], mouseX, mouseY)?.let { return it }
    return if (node.isBounded(mouseX, mouseY)) node else null
}

private fun applyHover(node: LayoutNode, mouseX: Double, mouseY: Double) {
    val hovered = node.hoverCandidate
    node.hoverCandidate = false
    if (hovered != node.isHovered) {
        node.isHovered = hovered
        dispatchHoverEvent(
            node,
            if (hovered) PointerEventType.Enter else PointerEventType.Exit,
            mouseX,
            mouseY,
        )
    }
    val children = node.childrenByHitPriority()
    for (i in children.indices) applyHover(children[i], mouseX, mouseY)
}

private fun dispatchHoverEvent(node: LayoutNode, type: PointerEventType, mouseX: Double, mouseY: Double) {
    val modifiers = node.pointerModifiers
    if (modifiers.isEmpty()) return
    val event = BasicPointerEvent(type, mouseX, mouseY)
    for (i in modifiers.indices) {
        val element = modifiers[i]
        if (element.eventType != type) continue
        @Suppress("UNCHECKED_CAST")
        (element.onEvent as (UINode, PointerEvent) -> Unit)(node, event)
    }
}

/**
 * Sends a key that was pressed to everything inside [node]. See [processInputEvent].
 *
 * @return The event, to know whether something consumed it.
 */
@Suppress("NOTHING_TO_INLINE")
internal inline fun Screen.processKeyEvent(
    node: LayoutNode,
    keyCode: Int,
    scanCode: Int,
    modifiers: Int
): KeyEvent {
    val event = KeyEvent(keyCode, scanCode, modifiers)

    processInputEvent(node, event) { currentNode, currentEvent ->
        currentNode.modifier.foldIn(Unit) { _, el ->
            if (el is OnKeyEventModifier && !currentEvent.isConsumed)
                el.onEvent(currentNode, currentEvent)
        }
    }

    return event
}

/**
 * Sends a character that was typed to everything inside [node]. See [processInputEvent].
 *
 * @return The event, to know whether something consumed it.
 */
@Suppress("NOTHING_TO_INLINE")
internal inline fun Screen.processCharEvent(
    node: LayoutNode,
    codePoint: Char,
    modifiers: Int
): CharEvent {
    val event = CharEvent(codePoint, modifiers)

    processInputEvent(node, event) { currentNode, currentEvent ->
        currentNode.modifier.foldIn(Unit) { _, el ->
            if (el is OnCharTypedModifier && !currentEvent.isConsumed)
                el.onEvent(currentNode, currentEvent)
        }
    }

    return event
}
