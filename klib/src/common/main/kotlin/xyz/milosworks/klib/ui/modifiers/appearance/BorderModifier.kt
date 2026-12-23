package xyz.milosworks.klib.ui.modifiers.appearance

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.modifiers.core.ContentDrawScope
import xyz.milosworks.klib.ui.modifiers.core.DrawModifier
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.ui.util.extensions.drawRectOutline

/**
 * Draws a border on the edges of the composable. See [border].
 *
 * @property color In ARGB.
 * @property thickness In pixels.
 */
data class BorderModifier(
    val color: Int,
    val thickness: Int,
) : Modifier.Element<BorderModifier>, DrawModifier {

    override fun mergeWith(other: BorderModifier): BorderModifier = other

    override fun ContentDrawScope.draw() {
        guiGraphics.drawRectOutline(x, y, width, height, color, thickness)
        drawContent()
    }

    override fun toString(): String =
        "BorderModifier(width=$thickness, color=#${String.format("%08X", color)})"
}

/**
 * Draws a border on the inner edges of this composable. It does not take up space and the content is drawn
 * over it. Add some padding to keep them apart.
 *
 * @param thickness In pixels.
 */
@Stable
fun Modifier.border(color: KColor, thickness: Int = 1): Modifier =
    this then BorderModifier(color.argb, thickness)

/**
 * Draws a border on the inner edges of this composable. It does not take up space and the content is drawn
 * over it. Add some padding to keep them apart.
 *
 * @param color In ARGB.
 * @param thickness In pixels.
 */
@Stable
fun Modifier.border(color: Int, thickness: Int = 1): Modifier =
    this then BorderModifier(color, thickness)
