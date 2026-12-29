package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.Composable
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.modifiers.core.DrawScope
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.theme.CustomPainter
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.util.GuiGraphicsExtractor

/**
 * An area to draw with code. It has no size of its own, so give it one with `Modifier.size`.
 *
 * ### Example
 * ```kotlin
 * Canvas(Modifier.size(16)) {
 *     guiGraphics.fill(x, y, x + width, y + height, KColor.WHITE.argb)
 * }
 * ```
 */
@Composable
fun Canvas(modifier: Modifier, onDraw: DrawScope.() -> Unit) {
    Layout(
        name = "Canvas",
        measurePolicy = { _, _, constraints ->
            MeasureResult(constraints.minWidth, constraints.minHeight) {}
        },
        renderer = object : Renderer {
            override fun render(
                node: UINode, x: Int, y: Int,
                guiGraphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float,
            ) = guiGraphics.drawPainter(CustomPainter(draw = onDraw), x, y, node.width, node.height)
        },
        modifier = modifier,
    )
}
