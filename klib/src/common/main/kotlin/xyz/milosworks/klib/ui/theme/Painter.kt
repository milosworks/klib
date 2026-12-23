package xyz.milosworks.klib.ui.theme

import xyz.milosworks.klib.ui.layout.primitive.Size
import xyz.milosworks.klib.ui.modifiers.core.DrawScope
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.util.extensions.drawThemeState

/** Draws one state of a widget, with a texture ([SpritePainter]) or with code ([CustomPainter]). */
sealed interface Painter {
    /** The minimum size of the widget, or `null` for none. */
    val intrinsicSize: Size?

    /** Draws the widget in the area of this scope. */
    fun DrawScope.onDraw()
}

/** A [Painter] that draws a texture. */
data class SpritePainter(
    val state: ThemeState,
    override val intrinsicSize: Size? = null,
) : Painter {
    override fun DrawScope.onDraw() = guiGraphics.drawThemeState(state, x, y, width, height)
}

/**
 * A [Painter] that draws with code.
 *
 * ### Example
 * ```kotlin
 * CustomPainter {
 *     guiGraphics {
 *         fill(x, y, x + width, y + height, KColor.DARK_GRAY.argb)
 *         drawRectOutline(x, y, width, height, KColor.WHITE.argb)
 *     }
 * }
 * ```
 *
 * @param intrinsicSize The minimum size of the widget, `null` for none.
 */
class CustomPainter(
    override val intrinsicSize: Size? = null,
    private val draw: DrawScope.() -> Unit,
) : Painter {
    override fun DrawScope.onDraw() = draw()
}

/** Makes a widget at least as big as [Painter.intrinsicSize]. If it is `null`, it does nothing. */
fun Painter.minSize(): Modifier {
    val size = intrinsicSize ?: return Modifier
    return Modifier.sizeIn(minWidth = size.width, minHeight = size.height)
}
