package xyz.milosworks.klib.ui.util.extensions

import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.FormattedCharSequence
import xyz.milosworks.klib.ui.layout.primitive.IntRect
import xyz.milosworks.klib.ui.modifiers.core.DrawScope
import xyz.milosworks.klib.ui.theme.Painter
import xyz.milosworks.klib.ui.theme.SimpleThemeState
import xyz.milosworks.klib.ui.theme.ThemeState
import xyz.milosworks.klib.ui.util.KColor

private fun ResourceLocation.isAtlasSprite(): Boolean =
    !path.startsWith("textures/") && !path.endsWith(".png")

/**
 * Runs [block] with the depth test on, and turns it off after.
 *
 * Use it for every `blit`. Without it textures ignore
 * [zIndex][xyz.milosworks.klib.ui.modifiers.position.zIndex] and show over the popups and dialogs that cover them.
 */
fun <T> GuiGraphics.depthTested(block: GuiGraphics.() -> T): T {
    RenderSystem.enableDepthTest()
    try {
        return block()
    } finally {
        RenderSystem.disableDepthTest()
    }
}

/**
 * Draws a [state] of a theme. If its texture is a sprite, it fills [width] and [height] the way its `.mcmeta`
 * says. Any other texture has the size that the theme gives it, and ignores them.
 */
fun GuiGraphics.drawThemeState(state: ThemeState, x: Int, y: Int, width: Int, height: Int) {
    state as SimpleThemeState
    if (state.texture.isAtlasSprite()) drawSprite(state.texture, x, y, width, height)
    else depthTested { blit(state, x, y) }
}

private inline fun GuiGraphics.tinted(tint: KColor, crossinline draw: GuiGraphics.() -> Unit) = depthTested {
    setColor(tint.red / 255f, tint.green / 255f, tint.blue / 255f, tint.alpha / 255f)
    draw()
    setColor(1f, 1f, 1f, 1f)
}

/**
 * Draws a sprite of the GUI atlas the way its `.mcmeta` says.
 *
 * @param sprite Without the folder or the extension. `mymod:book` is `textures/gui/sprites/book.png`.
 * @param tint Color multiplied over the sprite. White leaves it as it is.
 */
fun GuiGraphics.drawSprite(
    sprite: ResourceLocation, x: Int, y: Int, width: Int, height: Int, tint: KColor = KColor.WHITE,
) = tinted(tint) { blitSprite(sprite, x, y, width, height) }

/** Draws a [sprite] of any atlas, for example the one of a block. */
fun GuiGraphics.drawSprite(
    sprite: TextureAtlasSprite, x: Int, y: Int, width: Int, height: Int, tint: KColor = KColor.WHITE,
) = tinted(tint) { blit(x, y, 0, width, height, sprite) }

/**
 * Draws part of a texture file, stretched to [width] and [height].
 *
 * @param u Where the part starts, in pixels from the left of the file.
 * @param v Where the part starts, in pixels from the top of the file.
 * @param uWidth Width of the part, in pixels.
 * @param vHeight Height of the part, in pixels.
 * @param textureWidth Width of the whole file, not only the part.
 * @param textureHeight Height of the whole file, not only the part.
 * @param tint Color multiplied over the texture. White leaves it as it is.
 */
fun GuiGraphics.drawTexture(
    texture: ResourceLocation, x: Int, y: Int, width: Int, height: Int, u: Float, v: Float,
    uWidth: Int, vHeight: Int, textureWidth: Int, textureHeight: Int, tint: KColor = KColor.WHITE,
) = tinted(tint) { blit(texture, x, y, width, height, u, v, uWidth, vHeight, textureWidth, textureHeight) }

/** Inverts the colors of a rectangle, like the text that is selected. */
fun GuiGraphics.fillTextHighlight(minX: Int, minY: Int, maxX: Int, maxY: Int, color: Int) =
    fill(RenderType.guiTextHighlight(), minX, minY, maxX, maxY, color)

fun GuiGraphics.text(font: Font, text: String, x: Int, y: Int, color: Int, dropShadow: Boolean = true) {
    drawString(font, text, x, y, color, dropShadow)
}

fun GuiGraphics.text(font: Font, text: Component, x: Int, y: Int, color: Int, dropShadow: Boolean = true) {
    drawString(font, text, x, y, color, dropShadow)
}

fun GuiGraphics.text(font: Font, text: FormattedCharSequence, x: Int, y: Int, color: Int, dropShadow: Boolean = true) {
    drawString(font, text, x, y, color, dropShadow)
}

fun PoseStack.translate(x: Float, y: Float) = translate(x, y, 0f)

fun PoseStack.scale(x: Float, y: Float) = scale(x, y, 1f)

/** Rotates around a point, with the [angle] in radians. */
fun PoseStack.rotateAbout(angle: Float, x: Float, y: Float) = rotateAround(Axis.ZP.rotation(angle), x, y, 0f)

/** Draws [painter] with that position and size. */
fun GuiGraphics.drawPainter(painter: Painter, x: Int, y: Int, width: Int, height: Int) {
    val guiGraphics = this
    val scope = object : DrawScope {
        override val guiGraphics = guiGraphics
        override val width = width
        override val height = height
        override val x = x
        override val y = y
    }
    with(painter) { scope.onDraw() }
}

/** Draws the texture of [state] at [x] and [y], with the size it has in the theme. */
fun GuiGraphics.blit(state: SimpleThemeState, x: Int, y: Int) {
    this.blit(
        state.texture,
        x,
        y,
        state.width,
        state.height,
        state.u.toFloat(),
        state.v.toFloat(),
        state.uWidth,
        state.vHeight,
        state.textureSize.width,
        state.textureSize.height
    )
}

/** Fills a rectangle with a gradient that has an ARGB color in each corner. */
fun GuiGraphics.fillGradient(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    topLeftColor: Int,
    topRightColor: Int,
    bottomLeftColor: Int,
    bottomRightColor: Int
) = fillGradient(
    RenderType.gui(),
    x,
    y,
    width,
    height,
    topLeftColor,
    topRightColor,
    bottomLeftColor,
    bottomRightColor
)

/**
 * Fills a rectangle with a gradient that has an ARGB color in each corner.
 *
 * @param type How it is drawn. The other [fillGradient] uses [RenderType.gui].
 */
fun GuiGraphics.fillGradient(
    type: RenderType,
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    topLeftColor: Int,
    topRightColor: Int,
    bottomLeftColor: Int,
    bottomRightColor: Int
) {
    val buffer = bufferSource().getBuffer(type)
    val matrix = pose().last().pose()

    buffer.addVertex(matrix, x + width, y, 0).setColor(topRightColor)
    buffer.addVertex(matrix, x, y, 0).setColor(topLeftColor)
    buffer.addVertex(matrix, x, y + height, 0).setColor(bottomLeftColor)
    buffer.addVertex(matrix, x + width, y + height, 0).setColor(bottomRightColor)
    flush()
}

/**
 * Draws the border of a rectangle. It is drawn inside of it, so it doesn't make it bigger.
 *
 * @param color In ARGB.
 * @param thickness How many pixels wide the border is.
 */
fun GuiGraphics.drawRectOutline(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    color: Int,
    thickness: Int = 1
) =
    drawRectOutline(RenderType.gui(), x, y, width, height, color, thickness)

/**
 * Draws the border of a rectangle. It is drawn inside of it, so it doesn't make it bigger.
 *
 * @param type How it is drawn. The other [drawRectOutline] uses [RenderType.gui].
 * @param color In ARGB.
 * @param thickness How many pixels wide the border is.
 */
fun GuiGraphics.drawRectOutline(
    type: RenderType,
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    color: Int,
    thickness: Int = 1
) {
    fill(type, x, y, x + width, y + thickness, color)
    fill(type, x, y + height - thickness, x + width, y + height, color)

    fill(type, x, y + thickness, x + thickness, y + height - thickness, color)
    fill(type, x + width - thickness, y + thickness, x + width, y + height - thickness, color)
}

/**
 * Moves, scales or rotates only what is drawn in [block].
 *
 * ### Example
 * ```kotlin
 * guiGraphics.pose {
 *     translate(x.toFloat(), y.toFloat(), 0f)
 *     scale(2f, 2f, 1f)
 *     guiGraphics.drawString(font, "Twice as big", 0, 0, 0xFFFFFF)
 * }
 * ```
 */
fun <T> GuiGraphics.pose(block: PoseStack.() -> T): T {
    val pose = pose()
    pose.pushPose()
    try {
        return pose.block()
    } finally {
        pose.popPose()
    }
}

/**
 * Hides everything that [block] draws outside of a rectangle. Its position is always the one on the screen,
 * [pose] doesn't move it. Inside of another [scissor], only what is in both is visible.
 */
fun <T> GuiGraphics.scissor(minX: Int, minY: Int, maxX: Int, maxY: Int, block: () -> T): T {
    enableScissor(minX, minY, maxX, maxY)
    try {
        return block()
    } finally {
        disableScissor()
    }
}

/** Hides everything that [block] draws outside of [rect]. */
fun <T> GuiGraphics.scissor(rect: IntRect, block: () -> T): T {
    val (minX: Int, minY: Int, maxX: Int, maxY: Int) = rect
    return scissor(minX, minY, maxX, maxY, block)
}

/** Lets you write `guiGraphics { }`, to not repeat `guiGraphics.` on each thing you draw. */
operator fun GuiGraphics.invoke(block: GuiGraphics.() -> Unit): Unit = block()
