package xyz.milosworks.klib.ui.render

import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.world.level.material.Fluid
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions

/** The NeoForge version. It asks the [IClientFluidTypeExtensions] of the fluid. */
internal actual fun stillSpriteOf(fluid: Fluid): TextureAtlasSprite? {
    val loc = IClientFluidTypeExtensions.of(fluid).stillTexture ?: return null
    return Minecraft.getInstance().modelManager.getAtlas(InventoryMenu.BLOCK_ATLAS).getSprite(loc)
}

internal actual fun tintColorOf(fluid: Fluid): Int = IClientFluidTypeExtensions.of(fluid).tintColor
