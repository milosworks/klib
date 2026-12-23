package xyz.milosworks.klib.ui.base

import androidx.compose.runtime.AbstractApplier
import xyz.milosworks.klib.ui.layout.LayoutNode

/** Adds, moves and removes the [LayoutNode]s inside [root] when Compose recomposes. Each layer has one. */
class UINodeApplier(root: LayoutNode) : AbstractApplier<LayoutNode>(root) {
    override fun insertTopDown(index: Int, instance: LayoutNode) {
        // Ignored, we insert bottom-up.
    }

    override fun insertBottomUp(index: Int, instance: LayoutNode) {
        current.children.add(index, instance)
        current.invalidateChildrenZCache()
        check(instance.parent == null) {
            "$instance must not have a parent when being inserted."
        }
        instance.parent = current
    }

    override fun remove(index: Int, count: Int) {
        repeat(count) {
            current.children.removeAt(index).apply {
                parent = null
                detach()
            }
        }
        current.invalidateChildrenZCache()
    }

    override fun move(from: Int, to: Int, count: Int) {
        current.children.move(from, to, count)
        current.invalidateChildrenZCache()
    }

    override fun onClear() {
        current.children.forEach {
            it.parent = null
            it.detach()
        }
        current.children.clear()
        current.invalidateChildrenZCache()
    }
}
