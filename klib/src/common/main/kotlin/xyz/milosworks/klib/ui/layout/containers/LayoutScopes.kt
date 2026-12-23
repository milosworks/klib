package xyz.milosworks.klib.ui.layout.containers

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.LayoutWeightModifier

/** The modifiers that only the children of a [Row] can use. */
@Immutable
interface RowScope {
    /**
     * Gives this child a part of the width that is left after measuring the ones without a weight. With the weights
     * `1f` and `2f`, the second one gets twice as much as the first.
     *
     * **Note:** Inside a horizontal `Scrollable` there is no limit for the width, so there is nothing left to share.
     *
     * ### Example
     * ```kotlin
     * Row(modifier = Modifier.width(200)) {
     *     Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
     *     Button(onClick = onRemove) { Text(Component.literal("Remove")) }
     * }
     * ```
     *
     * @param weight Has to be greater than `0`.
     * @param fill With `false` the child can be narrower than its part. What it does not use stays empty.
     */
    @Stable
    fun Modifier.weight(weight: Float, fill: Boolean = true): Modifier = this then LayoutWeightModifier(weight, fill)
}

/** The modifiers that only the children of a [Column] can use. */
@Immutable
interface ColumnScope {
    /**
     * Gives this child a part of the height that is left after measuring the ones without a weight. With the weights
     * `1f` and `2f`, the second one gets twice as much as the first.
     *
     * **Note:** Inside a vertical `Scrollable` there is no limit for the height, so there is nothing left to share.
     *
     * @param weight Has to be greater than `0`.
     * @param fill With `false` the child can be shorter than its part. What it does not use stays empty.
     */
    @Stable
    fun Modifier.weight(weight: Float, fill: Boolean = true): Modifier = this then LayoutWeightModifier(weight, fill)
}

internal object RowScopeInstance : RowScope

internal object ColumnScopeInstance : ColumnScope
