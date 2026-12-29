package xyz.milosworks.klib.ui.modifiers.core

import xyz.milosworks.klib.util.GuiGraphicsExtractor

/**
 * A modifier that draws something before or after the content of the composable.
 *
 * ### Example
 * ```kotlin
 * data class DotModifier(val color: Int) : Modifier.Element<DotModifier>, DrawModifier {
 *     override fun mergeWith(other: DotModifier) = other
 *
 *     override fun ContentDrawScope.draw() {
 *         drawContent()
 *         guiGraphics.fill(x, y, x + 2, y + 2, color)
 *     }
 * }
 * ```
 */
interface DrawModifier {
    /**
     * Draws the modifier. Call [ContentDrawScope.drawContent] where the content goes. Without it the
     * composable is not drawn.
     */
    fun ContentDrawScope.draw()
}

/**
 * Where to draw, and the [GuiGraphicsExtractor] to do it with. A [DrawModifier] and a
 * [Painter][xyz.milosworks.klib.ui.theme.Painter] use it.
 */
interface DrawScope {
    /** The current [GuiGraphicsExtractor] context. */
    val guiGraphics: GuiGraphicsExtractor

    /** The width of the node being drawn, in pixels. */
    val width: Int

    /** The height of the node being drawn, in pixels. */
    val height: Int

    /** The absolute x coordinate of the node's top-left corner on screen. */
    val x: Int

    /** The absolute y coordinate of the node's top-left corner on screen. */
    val y: Int
}

/** A [DrawScope] that can also draw the content of the composable. */
interface ContentDrawScope : DrawScope {
    /** Draws the composable with everything inside it, and the [DrawModifier]s that come after this one. */
    fun drawContent()
}
