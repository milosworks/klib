package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.Composable
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.DebugModifier
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.ui.util.extensions.depthTested
import xyz.milosworks.klib.ui.util.extensions.invoke
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.resources.ResourceLocation

/**
 * Draws part of a texture file, stretched to the size of the composable. It has no size of its own, so give
 * it one with `Modifier.size`.
 *
 * ### Example
 * ```kotlin
 * Texture(
 *     loc = MyMod.MOD["textures/gui/icons.png"],
 *     uOffset = 16f, vOffset = 0f, u = 16, v = 16,
 *     textureWidth = 256, textureHeight = 256,
 *     modifier = Modifier.size(32),
 * )
 * ```
 *
 * @param uOffset Where the part starts, in pixels from the left of the file.
 * @param vOffset Where the part starts, in pixels from the top of the file.
 * @param u Width of the part, in pixels.
 * @param v Height of the part, in pixels.
 * @param textureWidth Width of the whole file, not only the part.
 * @param textureHeight Height of the whole file, not only the part.
 * @param tint Color multiplied over the texture. White leaves it as it is.
 */
@Composable
fun Texture(
    loc: ResourceLocation,
    uOffset: Float,
    vOffset: Float,
    u: Int,
    v: Int,
    textureWidth: Int,
    textureHeight: Int,
    modifier: Modifier = Modifier,
    tint: KColor = KColor.WHITE,
) {
    TintedTexture(loc, modifier, tint) { x, y, width, height ->
        blit(loc, x, y, width, height, uOffset, vOffset, u, v, textureWidth, textureHeight)
    }
}

/**
 * Draws a sprite of the GUI atlas over the whole composable, the way its `.mcmeta` says. It has no size of its
 * own, so give it one with `Modifier.size`.
 *
 * @param sprite Without the folder or the extension. `mymod:book` is `textures/gui/sprites/book.png`.
 * @param tint Color multiplied over the sprite. White leaves it as it is.
 */
@Composable
fun Texture(sprite: ResourceLocation, modifier: Modifier = Modifier, tint: KColor = KColor.WHITE) {
    TintedTexture(sprite, modifier, tint) { x, y, width, height -> blitSprite(sprite, x, y, width, height) }
}

@Composable
private fun TintedTexture(
    loc: ResourceLocation,
    modifier: Modifier,
    tint: KColor,
    draw: GuiGraphics.(x: Int, y: Int, width: Int, height: Int) -> Unit,
) {
    Layout(
        name = "Texture",
        measurePolicy = { _, _, constraints ->
            MeasureResult(constraints.minWidth, constraints.minHeight) {}
        },
        renderer = object : Renderer {
            override fun render(
                node: UINode, x: Int, y: Int,
                guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float,
            ) = guiGraphics {
                depthTested {
                    setColor(tint.red / 255f, tint.green / 255f, tint.blue / 255f, tint.alpha / 255f)
                    draw(x, y, node.width, node.height)
                    setColor(1f, 1f, 1f, 1f)
                }
            }
        },
        modifier = Modifier.then(DebugModifier(strs = listOf(loc.toString()))).then(modifier),
    )
}
