package xyz.milosworks.klib.ui.modifiers.appearance

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.modifiers.core.ContentDrawScope
import xyz.milosworks.klib.ui.modifiers.core.DrawModifier
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.ui.util.extensions.fillGradient
import xyz.milosworks.klib.ui.util.extensions.invoke

/** Which way a gradient goes, from its first color to the second. */
enum class GradientDirection {
    TOP_TO_BOTTOM,
    RIGHT_TO_LEFT,
    LEFT_TO_RIGHT,
    BOTTOM_TO_TOP,
}

/**
 * Draws a color or a gradient behind the composable. See [background].
 *
 * @property startColor In ARGB.
 * @property endColor In ARGB. If it is the same as [startColor] there is no gradient.
 */
data class BackgroundModifier(
    val startColor: Int,
    val endColor: Int,
    val gradientDirection: GradientDirection = GradientDirection.TOP_TO_BOTTOM,
) : Modifier.Element<BackgroundModifier>, DrawModifier {

    override fun ContentDrawScope.draw() {
        guiGraphics {
            val (topLeft, topRight, bottomLeft, bottomRight) = when (gradientDirection) {
                GradientDirection.TOP_TO_BOTTOM -> listOf(startColor, startColor, endColor, endColor)
                GradientDirection.BOTTOM_TO_TOP -> listOf(endColor, endColor, startColor, startColor)
                GradientDirection.LEFT_TO_RIGHT -> listOf(startColor, endColor, startColor, endColor)
                GradientDirection.RIGHT_TO_LEFT -> listOf(endColor, startColor, endColor, startColor)
            }
            fillGradient(x, y, width, height, topLeft, topRight, bottomLeft, bottomRight)
        }
        drawContent()
    }

    override fun mergeWith(other: BackgroundModifier): BackgroundModifier = other

    override fun toString(): String =
        if (startColor == endColor)
            "BackgroundModifier(color=#${String.format("%08X", startColor)})"
        else
            "BackgroundModifier(startColor=#${String.format("%08X", startColor)}, endColor=#${String.format("%08X", endColor)}, direction=$gradientDirection)"
}

/** Fills the background with [color]. */
@Stable
fun Modifier.background(color: KColor): Modifier =
    this then BackgroundModifier(color.argb, color.argb)

/** Fills the background with a gradient, from top to bottom. */
@Stable
fun Modifier.background(startColor: KColor, endColor: KColor): Modifier =
    this then BackgroundModifier(startColor.argb, endColor.argb)

/** Fills the background with a gradient. */
@Stable
fun Modifier.background(
    startColor: KColor,
    endColor: KColor,
    gradientDirection: GradientDirection = GradientDirection.TOP_TO_BOTTOM,
): Modifier = this then BackgroundModifier(startColor.argb, endColor.argb, gradientDirection)

/** Fills the background with [color], in ARGB. */
@Stable
fun Modifier.background(color: Int): Modifier =
    this then BackgroundModifier(color, color)

/** Fills the background with a gradient, from top to bottom. The colors are in ARGB. */
@Stable
fun Modifier.background(startColor: Int, endColor: Int): Modifier =
    this then BackgroundModifier(startColor, endColor)

/** Fills the background with a gradient. The colors are in ARGB. */
@Stable
fun Modifier.background(
    startColor: Int,
    endColor: Int,
    gradientDirection: GradientDirection = GradientDirection.TOP_TO_BOTTOM,
): Modifier = this then BackgroundModifier(startColor, endColor, gradientDirection)
