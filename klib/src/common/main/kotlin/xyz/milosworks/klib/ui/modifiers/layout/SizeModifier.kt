package xyz.milosworks.klib.ui.modifiers.layout

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.modifiers.core.Constraints
import xyz.milosworks.klib.ui.modifiers.core.LayoutChangingModifier
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import kotlin.math.roundToInt

/**
 * Limits the size of the composable. See [size], [width], [height] and [sizeIn]. If there are several, the
 * first one wins and the rest stay inside its limits.
 */
data class SizeModifier(
    val constraints: Constraints
) : Modifier.Element<SizeModifier>, LayoutChangingModifier {
    override fun mergeWith(other: SizeModifier) = with(constraints) {
        SizeModifier(
            Constraints(
                other.constraints.minWidth.coerceIn(minWidth, maxWidth),
                other.constraints.maxWidth.coerceIn(minWidth, maxWidth),
                other.constraints.minHeight.coerceIn(minHeight, maxHeight),
                other.constraints.maxHeight.coerceIn(minHeight, maxHeight),
            )
        )
    }

    override fun modifyLayoutConstraints(constraints: Constraints): Constraints {
        return SizeModifier(constraints).mergeWith(this).constraints
    }
}

/** Makes the composable as wide as the space it has. See [fillMaxWidth]. */
data class HorizontalFillModifier(
    val percent: Double
) : Modifier.Element<HorizontalFillModifier>, LayoutChangingModifier {
    override fun mergeWith(other: HorizontalFillModifier) = other

    override fun modifyLayoutConstraints(constraints: Constraints): Constraints {
        if (constraints.maxWidth == Int.MAX_VALUE) return constraints
        val fillWidth = (constraints.minWidth + percent * (constraints.maxWidth - constraints.minWidth)).roundToInt()
        return constraints.copy(
            minWidth = fillWidth,
            maxWidth = fillWidth
        )
    }
}

/** Makes the composable as tall as the space it has. See [fillMaxHeight]. */
data class VerticalFillModifier(
    val percent: Double
) : Modifier.Element<VerticalFillModifier>, LayoutChangingModifier {
    override fun mergeWith(other: VerticalFillModifier) = other

    override fun modifyLayoutConstraints(constraints: Constraints): Constraints {
        if (constraints.maxHeight == Int.MAX_VALUE) return constraints
        val fillHeight =
            (constraints.minHeight + percent * (constraints.maxHeight - constraints.minHeight)).roundToInt()
        return constraints.copy(
            minHeight = fillHeight,
            maxHeight = fillHeight
        )
    }
}

/**
 * Takes all the width there is, or only a part of it. It does nothing if the width has no limit, like
 * inside a horizontal [Scrollable][xyz.milosworks.klib.ui.composables.containers.Scrollable].
 *
 * @param percent How much of it, from `0.0` to `1.0`.
 */
@Stable
fun Modifier.fillMaxWidth(percent: Double = 1.0) = then(HorizontalFillModifier(percent))

/**
 * Takes all the height there is, or only a part of it. It does nothing if the height has no limit, like
 * inside a vertical [Scrollable][xyz.milosworks.klib.ui.composables.containers.Scrollable].
 *
 * @param percent How much of it, from `0.0` to `1.0`.
 */
@Stable
fun Modifier.fillMaxHeight(percent: Double = 1.0) = then(VerticalFillModifier(percent))

/**
 * Takes all the space there is, or only a part of it. See [fillMaxWidth] and [fillMaxHeight].
 *
 * @param percent How much of it, from `0.0` to `1.0`.
 */
@Stable
fun Modifier.fillMaxSize(percent: Double = 1.0) = then(HorizontalFillModifier(percent)).then(VerticalFillModifier(percent))

/**
 * Sets the smallest and the biggest size this composable can have, in pixels. It can't go over the limits
 * of its parent.
 */
@Stable
fun Modifier.sizeIn(
    minWidth: Int = 0,
    maxWidth: Int = Integer.MAX_VALUE,
    minHeight: Int = 0,
    maxHeight: Int = Integer.MAX_VALUE,
) = then(SizeModifier(Constraints(minWidth, maxWidth, minHeight, maxHeight)))

/** Sets the size in pixels, padding included. If its parent has less space, it is only as big as that. */
@Stable
fun Modifier.size(width: Int, height: Int) = sizeIn(width, width, height, height)

/** Sets the width and the height to the same [size], in pixels. */
@Stable
fun Modifier.size(size: Int) = size(size, size)

/** Sets the width, in pixels. */
@Stable
fun Modifier.width(width: Int) = sizeIn(width, width, 0, Integer.MAX_VALUE)

/** Sets the height, in pixels. */
@Stable
fun Modifier.height(height: Int) = sizeIn(0, Integer.MAX_VALUE, height, height)
