package xyz.milosworks.klib.ui.layout.measure

import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.modifiers.core.Constraints
import xyz.milosworks.klib.ui.modifiers.core.offset
import xyz.milosworks.klib.ui.modifiers.layout.LayoutWeightModifier
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * The [MeasurePolicy] of [Row][xyz.milosworks.klib.ui.layout.containers.Row] and
 * [Column][xyz.milosworks.klib.ui.layout.containers.Column]. It measures the children, and [placeChildren] decides
 * where they go.
 *
 * @param sumWidth Whether the children go one next to the other, so that each one takes width from the rest.
 * @param sumHeight Whether the children go one below the other, so that each one takes height from the rest.
 * @param arrangementSpacing Space between the children, in pixels.
 */
abstract class RowColumnMeasurePolicy(
    val sumWidth: Boolean = false,
    val sumHeight: Boolean = false,
    val arrangementSpacing: Int = 0,
) : MeasurePolicy {

    override fun measure(scope: MeasureScope, measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        var remaining = constraints.copy(minWidth = 0, minHeight = 0)
        val measured = arrayOfNulls<Placeable>(measurables.size)
        val weights = measurables.map { (it as? LayoutNode)?.get<LayoutWeightModifier>() }

        for (index in measurables.indices) {
            if (weights[index] != null) continue

            val placeable = measurables[index].measure(remaining)
            measured[index] = placeable
            remaining = remaining.offset(
                horizontal = if (sumWidth) -placeable.width else 0,
                vertical = if (sumHeight) -placeable.height else 0,
            )
        }

        val spacing = (arrangementSpacing * (measurables.size - 1)).coerceAtLeast(0)
        val totalWeight = weights.sumOf { it?.weight?.toDouble() ?: 0.0 }

        if (totalWeight > 0) {
            val taken = spacing + measured.sumOf { it?.let(::mainSize) ?: 0 }
            val free = (constraints.mainTarget() - taken).coerceAtLeast(0)
            val sizes = weights.map { ((it?.weight ?: 0f) * free / totalWeight).roundToInt() }
            var remainder = free - sizes.sum()

            for ((index, weight) in weights.withIndex()) {
                if (weight == null) continue

                val size = (sizes[index] + remainder.sign).coerceAtLeast(0)
                val least = if (weight.fill) size else 0
                remainder -= remainder.sign
                measured[index] = measurables[index].measure(
                    if (sumWidth) Constraints(least, size, 0, constraints.maxHeight)
                    else Constraints(0, constraints.maxWidth, least, size),
                )
            }
        }

        val placeables = measured.requireNoNulls().asList()
        val width = if (sumWidth) placeables.sumOf { it.width } + spacing else placeables.maxOfOrNull { it.width } ?: 0
        val height = if (sumHeight) placeables.sumOf { it.height } + spacing else placeables.maxOfOrNull { it.height } ?: 0

        return placeChildren(
            scope, measurables, placeables,
            max(width, constraints.minWidth),
            max(height, constraints.minHeight),
        )
    }

    private fun mainSize(placeable: Placeable): Int = if (sumWidth) placeable.width else placeable.height

    private fun Constraints.mainTarget(): Int {
        val most = if (sumWidth) maxWidth else maxHeight

        return if (most != Int.MAX_VALUE) most else if (sumWidth) minWidth else minHeight
    }

    /**
     * Decides where the children go.
     *
     * @param scope The node that is being measured. See [MeasureScope].
     * @param measurables The children, to read their modifiers.
     * @param placeables The same children, already measured.
     * @param width Width of the content in pixels, without the padding.
     * @param height Height of the content in pixels, without the padding.
     */
    abstract fun placeChildren(
        scope: MeasureScope,
        measurables: List<Measurable>,
        placeables: List<Placeable>,
        width: Int,
        height: Int,
    ): MeasureResult
}
