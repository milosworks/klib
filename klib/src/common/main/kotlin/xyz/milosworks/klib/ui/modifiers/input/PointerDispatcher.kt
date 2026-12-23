package xyz.milosworks.klib.ui.modifiers.input

import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.layout.LayoutNode

/**
 * Sends the events of the mouse to the composables of a screen. The one that consumes a
 * [PointerEventType.Press] gets the drags and the release that follow, even outside of it.
 */
internal class PointerDispatcher {

    private val path = ArrayList<LayoutNode>()

    /** The nodes that got the last event, children before their parents. */
    val hitPath: List<LayoutNode> get() = path

    private var captured: LayoutNode? = null
    private var capturedRoot: LayoutNode? = null
    private var consumedBy: LayoutNode? = null
    private var resets = 0

    /**
     * Sends [event] to every node under the pointer, once for each [PointerEventPass].
     *
     * @return The same [event].
     */
    fun dispatch(root: LayoutNode, event: PointerEvent): PointerEvent {
        // the tree that had the pointer is gone so let go of it
        if (capturedRoot !== root) release()

        path.clear()
        collectHitPath(root, event.mouseX.toInt(), event.mouseY.toInt())

        val capturedNode = captured
        if (capturedNode != null &&
            (event.type == PointerEventType.Drag || event.type == PointerEventType.Release)
        ) {
            // added to the path and not sent apart, or it could get the event twice
            if (!path.contains(capturedNode)) path.add(0, capturedNode)
        }

        consumedBy = null
        val generation = resets
        if (!dispatchPass(event, PointerEventPass.Initial, generation)) return event
        if (!dispatchPass(event, PointerEventPass.Main, generation)) return event
        if (!dispatchPass(event, PointerEventPass.Final, generation)) return event

        when (event.type) {
            PointerEventType.Press -> if (captured == null && consumedBy != null) {
                captured = consumedBy
                capturedRoot = root
            }

            PointerEventType.Release -> release()
        }
        return event
    }

    /** Forgets which node was being dragged, and stops the event that is being sent. */
    fun reset() {
        resets++
        release()
        path.clear()
    }

    private fun release() {
        captured?.interactionState()?.cancelPress()
        captured = null
        capturedRoot = null
    }

    private fun dispatchPass(event: PointerEvent, pass: PointerEventPass, generation: Int): Boolean {
        if (pass == PointerEventPass.Main) {
            for (i in path.indices) if (!dispatchNode(path[i], event, pass, generation)) return false
        } else {
            for (i in path.lastIndex downTo 0) if (!dispatchNode(path[i], event, pass, generation)) return false
        }
        return true
    }

    private fun dispatchNode(node: LayoutNode, event: PointerEvent, pass: PointerEventPass, generation: Int): Boolean {
        val modifiers = node.pointerModifiers
        for (i in modifiers.indices) {
            val element = modifiers[i]
            if (element.eventType != event.type || element.pass != pass) continue
            @Suppress("UNCHECKED_CAST")
            (element.onEvent as (UINode, PointerEvent) -> Unit)(node, event)
            if (resets != generation) return false
            if (consumedBy == null && event.isConsumed) consumedBy = node
        }
        return true
    }

    // checks every node bc a child can be outside its parent, that's how Popup works
    private fun collectHitPath(node: LayoutNode, mouseX: Int, mouseY: Int) {
        if (node.clipsOut(mouseX, mouseY)) return

        val children = node.childrenByHitPriority()
        for (i in children.indices) collectHitPath(children[i], mouseX, mouseY)
        if (node.isBounded(mouseX, mouseY)) path.add(node)
    }
}
