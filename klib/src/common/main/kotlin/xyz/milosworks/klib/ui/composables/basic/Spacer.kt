package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.Composable
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.fillMaxSize

/**
 * Empty space. Give it a size to leave a gap, or `Modifier.weight(1f)` to push what comes after it to the
 * end of a row or column. With no modifier it takes all the space left, and nothing after it fits.
 *
 * ### Example
 * ```kotlin
 * Row {
 *     Text(Component.literal("Left"))
 *     Spacer(Modifier.weight(1f))
 *     Text(Component.literal("Right"))
 * }
 * ```
 */
@Composable
fun Spacer(modifier: Modifier = Modifier) {
    Layout(
        name = "Spacer",
        measurePolicy = { _, _, constraints ->
            MeasureResult(constraints.minWidth, constraints.minHeight) {}
        },
        modifier = modifier.fillMaxSize(),
    )
}
