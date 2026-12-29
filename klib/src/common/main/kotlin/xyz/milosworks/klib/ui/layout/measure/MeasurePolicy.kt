package xyz.milosworks.klib.ui.layout.measure

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.layout.primitive.IntOffset
import xyz.milosworks.klib.ui.layout.primitive.IntSize
import xyz.milosworks.klib.ui.modifiers.core.Constraints
import xyz.milosworks.klib.util.GuiGraphicsExtractor

/**
 * The node that is being measured. Cast it to
 * [LayoutNode][xyz.milosworks.klib.ui.layout.LayoutNode] to read its modifiers. The space of the padding
 * is already reserved, but the [MeasurePolicy] has to move the children to leave it free.
 */
interface MeasureScope

/**
 * The size a [MeasurePolicy] decided, and how to place the children.
 *
 * @property width Width of the content in pixels, without the padding.
 * @property height Height of the content in pixels, without the padding.
 * @property placer Places the children.
 */
data class MeasureResult(
    val width: Int,
    val height: Int,
    val placer: Placer,
)

/** Decides the size of a [Layout][xyz.milosworks.klib.ui.layout.Layout], and where its children go. */
@Stable
fun interface MeasurePolicy {
    /**
     * Measures the children and returns the size of the content.
     *
     * @param scope The node that is being measured. See [MeasureScope].
     * @param measurables The children.
     * @param constraints The limits for the size of the content, without the padding.
     */
    fun measure(scope: MeasureScope, measurables: List<Measurable>, constraints: Constraints): MeasureResult
}

/** Places the children of a [MeasureResult]. */
@Stable
fun interface Placer {
    /** Calls [Placeable.placeAt] on every child. */
    fun placeChildren()
}

/**
 * Draws a [Layout][xyz.milosworks.klib.ui.layout.Layout], below its children with [render] and over them with
 * [renderAfterChildren].
 */
@Stable
interface Renderer {
    /**
     * Draws below the children.
     *
     * @param x Where [node] is on the screen, in pixels from the left.
     * @param y Where [node] is on the screen, in pixels from the top.
     */
    fun render(
        node: UINode, x: Int, y: Int,
        guiGraphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float,
    ) {
    }

    /**
     * Draws over the children.
     *
     * @param x Where [node] is on the screen, in pixels from the left.
     * @param y Where [node] is on the screen, in pixels from the top.
     */
    fun renderAfterChildren(
        node: UINode, x: Int, y: Int,
        guiGraphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float,
    ) {
    }
}

/** A child that has not been measured yet. */
interface Measurable {
    /**
     * Measures it, and returns it ready to be placed.
     *
     * @param constraints The limits for its size.
     */
    fun measure(constraints: Constraints): Placeable
}

/** A child that was already measured. Place it with [placeAt]. */
interface Placeable {
    /** The measured width in pixels. */
    var width: Int

    /** The measured height in pixels. */
    var height: Int

    /**
     * Places it inside its parent.
     *
     * @param x In pixels from the left of the parent.
     * @param y In pixels from the top of the parent.
     */
    fun placeAt(x: Int, y: Int)

    /** Places it at [offset], inside its parent. */
    fun placeAt(offset: IntOffset) = placeAt(offset.x, offset.y)

    /** The measured size as an [IntSize] value. */
    val size: IntSize get() = IntSize(width, height)
}
