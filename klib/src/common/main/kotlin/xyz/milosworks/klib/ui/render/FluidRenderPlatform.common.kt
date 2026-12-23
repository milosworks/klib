package xyz.milosworks.klib.ui.render

import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.world.level.material.Fluid

/** The texture and the color of a fluid, for both loaders. Only use it on the client. */
object FluidRenderPlatform {
    /** The texture of the fluid when it is not flowing, from the atlas of the blocks. It is `null` if it has none. */
    fun getStillSprite(fluid: Fluid): TextureAtlasSprite? = stillSpriteOf(fluid)

    /** The color that [getStillSprite] is multiplied by, in ARGB. White (`0xFFFFFFFF`) leaves it as it is. */
    fun getTintColor(fluid: Fluid): Int = tintColorOf(fluid)
}

internal expect fun stillSpriteOf(fluid: Fluid): TextureAtlasSprite?

internal expect fun tintColorOf(fluid: Fluid): Int
