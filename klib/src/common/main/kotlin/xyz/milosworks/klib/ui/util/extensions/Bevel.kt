package xyz.milosworks.klib.ui.util.extensions

import xyz.milosworks.klib.ui.modifiers.core.DrawScope
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.util.GuiGraphicsExtractor

/**
 * The colors of a [bevel].
 *
 * @property surface The face.
 * @property inner A line of 1 pixel around the face.
 * @property shadow The band at the bottom, below [inner].
 * @property border A line of 1 pixel around everything.
 */
data class BevelColors(val surface: KColor, val inner: KColor, val shadow: KColor, val border: KColor)

/**
 * Draws a raised surface, like a button.
 *
 * @param shadowThickness The height of the shadow, in pixels. With `0` there is none.
 * @param press How many pixels it sinks, for when it is pressed. The bottom edge stays in its place.
 */
fun GuiGraphicsExtractor.bevel(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    colors: BevelColors,
    shadowThickness: Int = 2,
    press: Int = 0,
) {
    val top = y + press
    val right = x + width
    val bottom = y + height
    val band = (shadowThickness - press).coerceIn(0, (bottom - top - 4).coerceAtLeast(0))

    fill(x, top, right, bottom, colors.border.argb)
    fill(x + 1, top + 1, right - 1, bottom - 1, colors.inner.argb)
    fill(x + 2, top + 2, right - 2, bottom - 2 - band, colors.surface.argb)
    if (band > 0) fill(x + 1, bottom - 1 - band, right - 1, bottom - 1, colors.shadow.argb)
}

/** Draws a [bevel] that fills all the space. */
fun DrawScope.bevel(colors: BevelColors, shadowThickness: Int = 2, press: Int = 0) =
    guiGraphics.bevel(x, y, width, height, colors, shadowThickness, press)
