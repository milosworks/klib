package xyz.milosworks.klib.ui.render

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.util.FastColor
import net.minecraft.world.level.material.Fluid

/** The Fabric version. It asks the handler that the fluid has in [FluidRenderHandlerRegistry]. */
internal actual fun stillSpriteOf(fluid: Fluid): TextureAtlasSprite? {
    val handler = FluidRenderHandlerRegistry.INSTANCE.get(fluid) ?: return null
    return handler.getFluidSprites(null, null, fluid.defaultFluidState()).getOrNull(0)
}

internal actual fun tintColorOf(fluid: Fluid): Int {
    val handler = FluidRenderHandlerRegistry.INSTANCE.get(fluid) ?: return -1
    return FastColor.ARGB32.opaque(handler.getFluidColor(null, null, fluid.defaultFluidState()))
}
