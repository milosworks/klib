package xyz.milosworks.klib.ui.layout.containers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.layout.measure.*
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.LayoutDirection
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.core.get
import xyz.milosworks.klib.ui.modifiers.position.padding.PaddingModifier
import xyz.milosworks.klib.ui.modifiers.position.padding.PaddingValues

/**
 * Puts its children one next to the other. Each one can only use the width that the ones before it left, and
 * the ones with a [weight][RowScope.weight] share what is left at the end.
 *
 * ### Example
 * ```kotlin
 * Row(
 *     horizontalArrangement = Arrangement.spacedBy(8),
 *     verticalAlignment = Alignment.CenterVertically,
 * ) {
 *     Text(Component.literal("Energy"))
 *     Text(Component.literal("100 FE"))
 * }
 * ```
 *
 * @param horizontalArrangement Where the children go horizontally, and how much space there is between them.
 * @param verticalAlignment Where the children go vertically.
 */
@Composable
fun Row(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: @Composable RowScope.() -> Unit
) {
    val measurePolicy = remember(horizontalArrangement, verticalAlignment) {
        RowMeasurePolicy(
            horizontalArrangement,
            verticalAlignment
        )
    }
    Layout(
        name = "Row",
        measurePolicy,
        modifier = modifier,
        content = { RowScopeInstance.content() }
    )
}

private data class RowMeasurePolicy(
    private val horizontalArrangement: Arrangement.Horizontal,
    private val verticalAlignment: Alignment.Vertical,
) : RowColumnMeasurePolicy(sumWidth = true, arrangementSpacing = horizontalArrangement.spacing) {
    override fun placeChildren(scope: MeasureScope, measurables: List<Measurable>, placeables: List<Placeable>, width: Int, height: Int): MeasureResult {
        val childCount = placeables.size
        val positions = IntArray(childCount)
        val sizes = IntArray(childCount)
        for (index in 0 until childCount) {
            sizes[index] = placeables[index].width
        }

        horizontalArrangement.arrange(totalSize = width, sizes = sizes, layoutDirection = LayoutDirection.Ltr, outPositions = positions)

        return MeasureResult(width, height) {
            val inset = (scope as? LayoutNode)?.get<PaddingModifier>()?.padding
                ?: PaddingValues()

            for (index in 0 until childCount) {
                val child = placeables[index]
                child.placeAt(positions[index] + inset.left, verticalAlignment.align(child.height, height) + inset.top)
            }
        }
    }
}
