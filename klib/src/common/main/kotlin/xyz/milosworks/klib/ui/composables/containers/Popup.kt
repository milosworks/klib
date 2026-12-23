package xyz.milosworks.klib.ui.composables.containers

import androidx.compose.runtime.Composable
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.position.offset
import xyz.milosworks.klib.ui.modifiers.position.zIndex

/**
 * Draws [content] over the rest without taking up space, like the list of a dropdown. Place it with
 * `Modifier.offset`. It also needs `Modifier.zIndex` to be drawn over what it covers and to get its clicks.
 * It can be as tall as it needs, but not wider than the place it is in.
 *
 * ### Example
 * ```kotlin
 * Box {
 *     Button(onClick = { expanded = !expanded }) { Text(label) }
 *     if (expanded) {
 *         Popup(modifier = Modifier.offset(y = 20).zIndex(100f)) {
 *             Panel { Column { options.forEach { Text(it) } } }
 *         }
 *     }
 * }
 * ```
 */
@Composable
fun Popup(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        name = "Popup",
        measurePolicy = { _, measurables, constraints ->
            val placeables = measurables.map {
                it.measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Int.MAX_VALUE))
            }
            MeasureResult(0, 0) { placeables.forEach { it.placeAt(0, 0) } }
        },
        modifier = modifier,
        content = content,
    )
}
