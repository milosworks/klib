package xyz.milosworks.klib.ui.composables.containers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.theme.TextureStates
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.BoxMeasurePolicy
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.debug
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.theme.minSize
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.util.GuiGraphicsExtractor

/**
 * A [Box] with a background from the current theme. [Panel] is the same with padding. If the background is
 * not nine-sliced, the surface is at least as big as its texture.
 *
 * @param texture Name of the theme to draw it with.
 * @param variant Variant of that theme. See [ThemeVariants].
 */
@Composable
fun Surface(
    contentAlignment: Alignment = Alignment.TopStart,
    modifier: Modifier = Modifier,
    texture: String = "surface",
    variant: String = ThemeVariants.DEFAULT,
    content: @Composable () -> Unit
) {
    val measurePolicy = remember(contentAlignment) { BoxMeasurePolicy(contentAlignment) }
    val theme = LocalTheme.current
    val composableTheme = theme.getComposableTheme(texture)
    val painter = composableTheme.getPainter(TextureStates.DEFAULT, variant)

    Layout(
        name = "Surface",
        measurePolicy = measurePolicy,
        renderer = object : Renderer {
            override fun render(
                node: UINode,
                x: Int,
                y: Int,
                guiGraphics: GuiGraphicsExtractor,
                mouseX: Int,
                mouseY: Int,
                partialTick: Float
            ) = guiGraphics {
                drawPainter(painter, x, y, node.width, node.height)
            }
        },
        modifier = Modifier.debug(texture)
            .then(painter.minSize())
            .then(modifier),
        content = content
    )
}
