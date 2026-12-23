package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.Composable
import dev.architectury.fluid.FluidStack
import xyz.milosworks.klib.ui.composables.theme.TextureStates
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.render.FluidRenderPlatform
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.util.extensions.depthTested
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.ui.util.extensions.scissor
import net.minecraft.client.gui.GuiGraphics

private const val FLUID_TANK_MIN_WIDTH = 18
private const val FLUID_TANK_MIN_HEIGHT = 54
private const val FLUID_TANK_INSET = 1

/**
 * A tank that fills up with the texture and the color of [fluid]. The texture is stretched to the size of
 * the tank, it does not repeat every 16 pixels.
 *
 * @param capacity How much fits in the tank, in the same unit as the amount of [fluid]. With 0 it is empty.
 * @param variant Variant of the `"fluid_tank"` theme to draw it with.
 */
@Composable
fun FluidTank(
    fluid: FluidStack,
    capacity: Long,
    modifier: Modifier = Modifier,
    variant: String = ThemeVariants.DEFAULT,
) {
    val theme = LocalTheme.current.getComposableTheme("fluid_tank")
    val sizeModifier = Modifier.sizeIn(minWidth = FLUID_TANK_MIN_WIDTH, minHeight = FLUID_TANK_MIN_HEIGHT)

    Layout(
        name = "FluidTank",
        measurePolicy = { _, _, constraints -> MeasureResult(constraints.minWidth, constraints.minHeight) {} },
        modifier = sizeModifier.then(modifier),
        renderer = object : Renderer {
            override fun render(
                node: UINode, x: Int, y: Int,
                guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float,
            ) = guiGraphics {
                val painter = theme.getPainter(TextureStates.DEFAULT, variant)
                drawPainter(painter, x, y, node.width, node.height)

                if (fluid.isEmpty || capacity <= 0L) return@guiGraphics

                val fraction = (fluid.amount.toDouble() / capacity.toDouble()).coerceIn(0.0, 1.0).toFloat()
                val sprite = FluidRenderPlatform.getStillSprite(fluid.fluid) ?: return@guiGraphics

                val innerX = x + FLUID_TANK_INSET
                val innerY = y + FLUID_TANK_INSET
                val innerW = (node.width - FLUID_TANK_INSET * 2).coerceAtLeast(0)
                val innerH = (node.height - FLUID_TANK_INSET * 2).coerceAtLeast(0)
                val fillH = (innerH * fraction).toInt()
                val fillY = innerY + innerH - fillH

                if (innerW <= 0 || fillH <= 0) return@guiGraphics

                val tint = FluidRenderPlatform.getTintColor(fluid.fluid)
                val a = ((tint ushr 24) and 0xFF) / 255f
                val r = ((tint ushr 16) and 0xFF) / 255f
                val g = ((tint ushr 8) and 0xFF) / 255f
                val b = (tint and 0xFF) / 255f

                scissor(innerX, fillY, innerX + innerW, fillY + fillH) {
                    depthTested {
                        blit(innerX, innerY, innerW, innerH, 0, sprite, r, g, b, a)
                    }
                }
            }
        },
    )
}
