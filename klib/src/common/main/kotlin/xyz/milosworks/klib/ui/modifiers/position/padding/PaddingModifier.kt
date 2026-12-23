package xyz.milosworks.klib.ui.modifiers.position.padding

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.modifiers.core.Constraints
import xyz.milosworks.klib.ui.modifiers.core.LayoutChangingModifier
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/**
 * Leaves space between the edges of the composable and its content. See [padding]. If there are several,
 * they are added up.
 */
data class PaddingModifier(val padding: PaddingValues) : Modifier.Element<PaddingModifier>, LayoutChangingModifier {
    override fun mergeWith(other: PaddingModifier): PaddingModifier = PaddingModifier(padding + other.padding)

    /** The left and the right one added up. */
    val horizontal get() = padding.left + padding.right

    /** The top and the bottom one added up. */
    val vertical get() = padding.top + padding.bottom

    override fun modifyInnerConstraints(constraints: Constraints): Constraints =
        constraints.copy(
            maxWidth = (constraints.maxWidth - horizontal).coerceAtLeast(0),
            maxHeight = (constraints.maxHeight - vertical).coerceAtLeast(0),
            minWidth = (constraints.minWidth - horizontal).coerceAtLeast(0),
            minHeight = (constraints.minHeight - vertical).coerceAtLeast(0),
        )

    override fun toString(): String = buildString {
        append("PaddingModifier(")
        val sides = buildList {
            if (padding.left != 0) add("left=${padding.left}")
            if (padding.right != 0) add("right=${padding.right}")
            if (padding.top != 0) add("top=${padding.top}")
            if (padding.bottom != 0) add("bottom=${padding.bottom}")
        }
        append(sides.joinToString(", "))
        append(")")
    }
}

/** Leaves space between the edges of this composable and its content, in pixels. */
@Stable
fun Modifier.padding(left: Int = 0, right: Int = 0, top: Int = 0, bottom: Int = 0): Modifier =
    this then PaddingModifier(PaddingValues(left, right, top, bottom))

/** Leaves the space of [padding] between the edges of this composable and its content. */
@Stable
fun Modifier.padding(padding: PaddingValues): Modifier = this then PaddingModifier(padding)

/**
 * Leaves space between the edges of this composable and its content, in pixels.
 *
 * @param horizontal For the left and the right.
 * @param vertical For the top and the bottom.
 */
@Stable
fun Modifier.padding(horizontal: Int = 0, vertical: Int = 0): Modifier =
    padding(horizontal, horizontal, vertical, vertical)

/** Leaves the same space between the edges of this composable and its content on every side, in pixels. */
@Stable
fun Modifier.padding(all: Int = 0): Modifier = padding(all, all, all, all)
