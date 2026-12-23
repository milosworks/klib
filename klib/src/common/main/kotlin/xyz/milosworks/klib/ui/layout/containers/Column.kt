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
 * Puts its children one below the other. Each one can only use the height that the ones before it left, and
 * the ones with a [weight][ColumnScope.weight] share what is left at the end.
 *
 * ### Example
 * ```kotlin
 * Column(
 *     verticalArrangement = Arrangement.spacedBy(8),
 *     horizontalAlignment = Alignment.CenterHorizontally,
 * ) {
 *     Text(Component.literal("Title"))
 *     Text(Component.literal("Subtitle"))
 * }
 * ```
 *
 * @param verticalArrangement Where the children go vertically, and how much space there is between them.
 * @param horizontalAlignment Where the children go horizontally.
 */
@Composable
fun Column(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    val measurePolicy = remember(verticalArrangement, horizontalAlignment) {
        ColumnMeasurePolicy(
            verticalArrangement,
            horizontalAlignment
        )
    }
    Layout(
        name = "Column",
        measurePolicy,
        modifier = modifier,
        content = { ColumnScopeInstance.content() }
    )
}

private data class ColumnMeasurePolicy(
    private val verticalArrangement: Arrangement.Vertical,
    private val horizontalAlignment: Alignment.Horizontal,
) : RowColumnMeasurePolicy(
    sumHeight = true,
    arrangementSpacing = verticalArrangement.spacing
) {
    override fun placeChildren(scope: MeasureScope, measurables: List<Measurable>, placeables: List<Placeable>, width: Int, height: Int): MeasureResult {
        val childCount = placeables.size
        val positions = IntArray(childCount)
        val sizes = IntArray(childCount)
        for (index in 0 until childCount) {
            sizes[index] = placeables[index].height
        }

        verticalArrangement.arrange(
            totalSize = height,
            sizes = sizes,
            outPositions = positions
        )

        return MeasureResult(width, height) {
            val inset = (scope as? LayoutNode)?.get<PaddingModifier>()?.padding
                ?: PaddingValues()

            for (index in 0 until childCount) {
                val child = placeables[index]
                child.placeAt(horizontalAlignment.align(child.width, width, LayoutDirection.Ltr) + inset.left, positions[index] + inset.top)
            }
        }
    }
}
