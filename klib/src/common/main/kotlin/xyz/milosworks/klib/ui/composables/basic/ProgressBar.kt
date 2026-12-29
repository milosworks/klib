package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.Composable
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.theme.TextureStates
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.util.GuiGraphicsExtractor

internal const val FILL_BAR_MIN_WIDTH = 90
internal const val FILL_BAR_MIN_HEIGHT = 16

/** Which way a [ProgressBar] or an [EnergyBar] fills up. */
enum class ProgressDirection {
    LEFT_TO_RIGHT,
    RIGHT_TO_LEFT,
    TOP_TO_BOTTOM,
    BOTTOM_TO_TOP,
}

/** The bar of [ProgressBar] and [EnergyBar], drawn with the theme called [themeName]. */
@Composable
internal fun ThemedFillBar(
    themeName: String,
    progress: Float,
    modifier: Modifier,
    direction: ProgressDirection,
    fillColor: Int,
    variant: String,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val theme = LocalTheme.current.getComposableTheme(themeName)
    val sizeModifier = Modifier.sizeIn(minWidth = FILL_BAR_MIN_WIDTH, minHeight = FILL_BAR_MIN_HEIGHT)

    Layout(
        name = themeName,
        measurePolicy = { _, _, constraints -> MeasureResult(constraints.minWidth, constraints.minHeight) {} },
        modifier = sizeModifier.then(modifier),
        renderer = object : Renderer {
            override fun render(
                node: UINode, x: Int, y: Int,
                guiGraphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float,
            ) = guiGraphics {
                val painter = theme.getPainter(TextureStates.DEFAULT, variant)
                drawPainter(painter, x, y, node.width, node.height)

                var fx = x
                var fy = y
                var fw = node.width
                var fh = node.height
                when (direction) {
                    ProgressDirection.LEFT_TO_RIGHT -> fw = (node.width * clamped).toInt()
                    ProgressDirection.RIGHT_TO_LEFT -> {
                        fw = (node.width * clamped).toInt()
                        fx = x + node.width - fw
                    }

                    ProgressDirection.TOP_TO_BOTTOM -> fh = (node.height * clamped).toInt()
                    ProgressDirection.BOTTOM_TO_TOP -> {
                        fh = (node.height * clamped).toInt()
                        fy = y + node.height - fh
                    }
                }
                if (fw > 0 && fh > 0) fill(fx, fy, fx + fw, fy + fh, fillColor)
            }
        },
    )
}

/**
 * A bar that shows how much of something is done. For a machine, read the progress with
 * [xyz.milosworks.klib.ui.blockentity.observeProperty] so the bar moves when the block entity changes.
 *
 * @param progress From `0f` to `1f`.
 * @param direction Which way it fills up.
 * @param fillColor Color of the fill, in ARGB.
 * @param variant Variant of the `"progress_bar"` theme to draw it with.
 */
@Composable
fun ProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    direction: ProgressDirection = ProgressDirection.LEFT_TO_RIGHT,
    fillColor: Int = 0xFF6BA8FF.toInt(),
    variant: String = ThemeVariants.DEFAULT,
) = ThemedFillBar("progress_bar", progress, modifier, direction, fillColor, variant)
