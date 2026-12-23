package xyz.milosworks.klib.ui.modifiers.position.margin

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.layout.primitive.IntOffset
import xyz.milosworks.klib.ui.modifiers.core.LayoutChangingModifier
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/** Leaves space around the composable. See [margin]. If there are several, they are added up. */
data class MarginModifier(val margin: MarginValues) : Modifier.Element<MarginModifier>, LayoutChangingModifier {
    override fun mergeWith(other: MarginModifier): MarginModifier = MarginModifier(margin + other.margin)

    /** The left and the right one added up. */
    val horizontal get() = margin.left + margin.right

    /** The top and the bottom one added up. */
    val vertical get() = margin.top + margin.bottom

    override fun modifyPosition(offset: IntOffset): IntOffset = offset + margin.getOffset()

    override fun toString(): String = buildString {
        append("MarginModifier(")
        val sides = buildList {
            if (margin.left != 0) add("left=${margin.left}")
            if (margin.right != 0) add("right=${margin.right}")
            if (margin.top != 0) add("top=${margin.top}")
            if (margin.bottom != 0) add("bottom=${margin.bottom}")
        }
        append(sides.joinToString(", "))
        append(")")
    }
}

/** Leaves space around this composable, in pixels. */
@Stable
fun Modifier.margin(left: Int = 0, right: Int = 0, top: Int = 0, bottom: Int = 0): Modifier =
    this then MarginModifier(MarginValues(left, right, top, bottom))

/**
 * Leaves space around this composable, in pixels.
 *
 * @param horizontal For the left and the right.
 * @param vertical For the top and the bottom.
 */
@Stable
fun Modifier.margin(horizontal: Int = 0, vertical: Int = 0): Modifier =
    margin(horizontal, horizontal, vertical, vertical)

/** Leaves the same space around this composable on every side, in pixels. */
@Stable
fun Modifier.margin(all: Int = 0): Modifier = margin(all, all, all, all)
