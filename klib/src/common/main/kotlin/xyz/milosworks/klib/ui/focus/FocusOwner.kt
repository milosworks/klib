package xyz.milosworks.klib.ui.focus

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.screens.Screen
import xyz.milosworks.klib.ui.interaction.FocusInteraction
import xyz.milosworks.klib.ui.interaction.OngoingInteraction
import xyz.milosworks.klib.ui.layout.LayoutNode

/**
 * Knows which widget of a screen has the focus.
 *
 * @param rootsProvider Returns the root of each layer. The focus only moves inside the top one, which is the last.
 */
internal class FocusOwner(private val rootsProvider: () -> List<LayoutNode>) : FocusManager {

    /** The node that has the focus, or `null` if there is none. */
    var focusedNode: LayoutNode? = null
        private set

    private var focusedParents = emptyList<LayoutNode>()
    private val focusedBelow = mutableMapOf<LayoutNode, LayoutNode>()
    private var topRoot: LayoutNode? = null

    override fun clearFocus(force: Boolean) = focus(null)

    override fun moveFocus(focusDirection: FocusDirection): Boolean {
        val root = rootsProvider().lastOrNull() ?: return false
        val targets = mutableListOf<LayoutNode>()
        collectFocusable(root, targets)
        if (targets.isEmpty()) return false

        val current = targets.indexOf(focusedNode)
        val next = when {
            current < 0 -> if (focusDirection.isForward) 0 else targets.lastIndex
            focusDirection.isForward -> (current + 1) % targets.size
            else -> (current - 1 + targets.size) % targets.size
        }
        focus(targets[next])
        return true
    }

    /**
     * Gives the focus to the widget that was pressed. If it can't have it, no widget has the focus.
     *
     * @param hitPath The nodes under the pointer, children before their parents.
     */
    fun onPress(hitPath: List<LayoutNode>) {
        focus(hitPath.firstOrNull { it.get<FocusableModifier>()?.enabled == true })
    }

    /** Moves the focus with Tab, or back with Shift and Tab. Returns whether the key was Tab. */
    fun onKeyPressed(keyCode: Int): Boolean {
        if (keyCode != InputConstants.KEY_TAB) return false
        moveFocus(if (Screen.hasShiftDown()) FocusDirection.Previous else FocusDirection.Next)
        return true
    }

    internal fun requestFocus(requester: FocusRequester): Boolean {
        val root = rootsProvider().lastOrNull() ?: return false
        val target = findRequesterTarget(root, requester) ?: return false
        if (target.get<FocusableModifier>()?.enabled != true) return false
        focus(target)
        return true
    }

    internal fun freeFocus(requester: FocusRequester): Boolean {
        val focused = focusedNode ?: return false
        if (focused.get<FocusRequesterModifier>()?.focusRequester !== requester) return false
        focus(null)
        return true
    }

    /**
     * Forgets the focused widget if it was removed, and gives the focus back to the one that had it before a
     * layer on top took it. Call it on each frame, after the changes are applied.
     */
    fun update() {
        val roots = rootsProvider()
        val focused = focusedNode
        if (focused != null && focused.root() !in roots) {
            focusedNode = null
            focusedParents.filter { it.root() in roots }.forEach(::notify)
        }

        val top = roots.lastOrNull()
        if (top === topRoot) return
        topRoot = top
        focusedBelow.keys.retainAll(roots)
        val previous = focusedBelow.remove(top) ?: return
        if (previous.root() === top && previous.get<FocusableModifier>()?.enabled == true) focus(previous)
    }

    /** Takes the focus away. It is called when the screen closes. */
    fun dispose() {
        focus(null)
        focusedBelow.clear()
        if (current === this) current = null
    }

    private fun focus(node: LayoutNode?) {
        val previous = focusedNode
        if (previous === node) return
        focusedNode = node
        focusedParents = generateSequence(node?.parent) { it.parent }.toList()

        val previousRoot = previous?.root()
        if (previousRoot != null && previousRoot !== rootsProvider().lastOrNull()) focusedBelow[previousRoot] = previous

        previous?.let { emitFocusInteraction(it, focused = false) }
        node?.let { emitFocusInteraction(it, focused = true) }
        notifyChain(previous)
        notifyChain(node)
    }

    // onFocusChanged also tells a parent when something inside it has the focus
    private fun notifyChain(from: LayoutNode?) {
        var node = from
        while (node != null) {
            notify(node)
            node = node.parent
        }
    }

    private fun notify(node: LayoutNode) {
        node.get<OnFocusChangedModifier>()?.onFocusChanged?.invoke(focusStateOf(node))
    }

    private fun LayoutNode.root(): LayoutNode {
        var node = this
        while (true) node = node.parent ?: return node
    }

    private fun focusStateOf(node: LayoutNode): FocusState {
        val focused = focusedNode ?: return FocusStateImpl.Inactive
        if (focused === node) return FocusStateImpl.Active
        var ancestor = focused.parent
        while (ancestor != null) {
            if (ancestor === node) return FocusStateImpl.ActiveParent
            ancestor = ancestor.parent
        }
        return FocusStateImpl.Inactive
    }

    private fun emitFocusInteraction(node: LayoutNode, focused: Boolean) {
        val state = node.interactionState()
        if (focused) {
            state.focus = OngoingInteraction(FocusInteraction.Focus(), node.get<FocusableModifier>()?.interactionSource)
        } else {
            state.focus?.let { it.end(FocusInteraction.Unfocus(it.start)) }
            state.focus = null
        }
    }

    private fun collectFocusable(node: LayoutNode, out: MutableList<LayoutNode>) {
        if (node.get<FocusableModifier>()?.enabled == true) out.add(node)
        for (child in node.children.toList()) collectFocusable(child, out)
    }

    private fun findRequesterTarget(node: LayoutNode, requester: FocusRequester): LayoutNode? {
        if (node.get<FocusRequesterModifier>()?.focusRequester === requester) return node
        for (child in node.children.toList()) {
            findRequesterTarget(child, requester)?.let { return it }
        }
        return null
    }

    internal companion object {
        /** The one of the screen that is open. A [FocusRequester] uses it to find its widget. */
        internal var current: FocusOwner? = null
    }
}
