package xyz.milosworks.klib.ui.base

import net.minecraft.client.gui.GuiGraphics
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.layout.measure.MeasurePolicy
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.layout.primitive.IntCoordinates
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/** The node of a composable, with its size, its position and how it is drawn. It is always a [LayoutNode]. */
interface UINode {
    /** Decides the size of the node, and where its children go. */
    var measurePolicy: MeasurePolicy

    /** Draws the node, without its children. */
    var renderer: Renderer

    /** The modifiers of the node. */
    var modifier: Modifier

    /** This node's measured width, in pixels. */
    var width: Int

    /** This node's measured height, in pixels. */
    var height: Int

    /** This node's placed x position, in pixels, relative to its parent. */
    var x: Int

    /** This node's placed y position, in pixels, relative to its parent. */
    var y: Int

    /**
     * Where the node is on the screen, in pixels. Compare the position of the pointer with this one, because [x]
     * and [y] are inside the parent.
     */
    val absoluteCoords: IntCoordinates

    /**
     * The state of the theme it was last drawn with, like `hovered`. The debug overlay shows it. If your [Renderer]
     * uses a theme, set it there.
     */
    var renderState: String?

    /** Draws the node and everything inside it. It only works on the root node. */
    fun render(x: Int, y: Int, guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float)

    /**
     * Calls [draw] after the whole layer is drawn, so that nothing covers it. Use it for tooltips. Only the last one
     * of each frame is drawn.
     */
    fun deferTooltip(draw: (GuiGraphics) -> Unit)
}
