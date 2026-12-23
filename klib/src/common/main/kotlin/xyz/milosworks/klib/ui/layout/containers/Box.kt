package xyz.milosworks.klib.ui.layout.containers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.layout.measure.*
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.IntSize
import xyz.milosworks.klib.ui.layout.primitive.LayoutDirection
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.core.get
import xyz.milosworks.klib.ui.modifiers.position.padding.PaddingModifier
import xyz.milosworks.klib.ui.modifiers.position.padding.PaddingValues

/**
 * Puts its children on top of each other. The last one is over the rest.
 *
 * ### Example
 * ```kotlin
 * Box(contentAlignment = Alignment.Center, modifier = Modifier.size(100, 60)) {
 *     Spacer(modifier = Modifier.fillMaxSize().background(KColor.DARK_GRAY))
 *     Text(Component.literal("Centered"))
 * }
 * ```
 *
 * @param contentAlignment Where the children go inside the box.
 */
@Composable
fun Box(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit
) {
    val measurePolicy = remember(contentAlignment) { BoxMeasurePolicy(contentAlignment) }
    Layout(
        name = "Box",
        measurePolicy,
        modifier = modifier,
        content = content
    )
}

internal data class BoxMeasurePolicy(
    private val alignment: Alignment,
) : RowColumnMeasurePolicy() {

    override fun placeChildren(scope: MeasureScope, measurables: List<Measurable>, placeables: List<Placeable>, width: Int, height: Int): MeasureResult {
        return MeasureResult(width, height) {
            val node = scope as? LayoutNode
            val inset = node?.get<PaddingModifier>()?.padding ?: PaddingValues()
            // the final size and not `width` and `height`, the parent can make the node smaller after measuring
            val space = if (node != null) {
                IntSize(node.width - inset.left - inset.right, node.height - inset.top - inset.bottom)
            } else {
                IntSize(width, height)
            }
            for (child in placeables) {
                child.placeAt(alignment.align(child.size, space, LayoutDirection.Ltr) + inset.getOffset())
            }
        }
    }
}
