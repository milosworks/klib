package xyz.milosworks.klib.ui.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ComposeNode
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.base.UINodeApplier
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.measure.MeasurePolicy
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/**
 * Creates a composable that measures, places and draws on its own. [Box], [Row], [Column] and the rest are
 * made with it, so use it only for what they can't do.
 *
 * ### Example
 * ```kotlin
 * @Composable
 * fun RedBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
 *     Layout(
 *         name = "RedBox",
 *         measurePolicy = { _, measurables, constraints ->
 *             val children = measurables.map { it.measure(constraints) }
 *             val width = children.maxOfOrNull { it.width } ?: 0
 *             val height = children.maxOfOrNull { it.height } ?: 0
 *
 *             MeasureResult(width, height) {
 *                 children.forEach { it.placeAt(0, 0) }
 *             }
 *         },
 *         renderer = RedRenderer,
 *         modifier = modifier,
 *         content = content,
 *     )
 * }
 *
 * object RedRenderer : Renderer {
 *     override fun render(
 *         node: UINode, x: Int, y: Int,
 *         guiGraphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float,
 *     ) {
 *         guiGraphics.fill(x, y, x + node.width, y + node.height, 0xFFFF0000.toInt())
 *     }
 * }
 * ```
 *
 * @param name Name for the debug overlay.
 * @param measurePolicy Decides the size, and where the children go.
 * @param renderer Draws the composable. By default it draws nothing.
 */
@Composable
inline fun Layout(
    name: String,
    measurePolicy: MeasurePolicy,
    renderer: Renderer = EmptyRenderer,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {}
) {
    ComposeNode<LayoutNode, UINodeApplier>(
        factory = { LayoutNode(name) },
        update = {
            set(measurePolicy) { this.measurePolicy = it }
            set(renderer) { this.renderer = it }
            set(modifier) { this.modifier = it }
        },
        content = content,
    )
}
