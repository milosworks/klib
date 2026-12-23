package xyz.milosworks.klib.ui.layer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionContext
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.base.UINodeApplier
import java.util.*

/**
 * A part of the UI with its own tree of nodes. The first layer of a screen is its content, and the others are
 * drawn on top of it, like a dialog. Open one with [LayerStackManager.push] or [LayerStackManager.modal], and
 * don't create it yourself.
 */
class Layer(
    val id: UUID = UUID.randomUUID(),
    depth: Int,
    parentComposition: CompositionContext,
    private val content: @Composable () -> Unit,
) {
    val rootNode = LayoutNode("Root").apply { layer = depth }

    /**
     * The node of the [RootContainer][xyz.milosworks.klib.ui.composables.containers.RootContainer], or `null` if
     * there is none.
     */
    val rootContainerNode: LayoutNode? get() = rootNode.findNode("RootContainer")

    /** Returns the first node of this layer with that [name], or `null` if there is none. */
    fun findNode(name: String): LayoutNode? = rootNode.findNode(name)

    val composition = Composition(UINodeApplier(rootNode), parentComposition)

    internal fun compose() = composition.setContent(content)

    /** Removes everything in the layer. [LayerStackManager.pop] and [LayerStackManager.popById] already call it. */
    fun dispose() = composition.dispose()
}
