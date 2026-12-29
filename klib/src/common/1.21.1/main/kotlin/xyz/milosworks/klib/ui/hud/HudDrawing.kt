package xyz.milosworks.klib.ui.hud

import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import org.lwjgl.opengl.GL11
import xyz.milosworks.klib.ui.layer.Layer

/** Calls [draw] for each of the [layers], with what the HUD needs from the render system. */
internal inline fun drawHudLayers(guiGraphics: GuiGraphics, layers: List<Layer>, draw: (Layer) -> Unit) {
    RenderSystem.enableBlend()
    RenderSystem.defaultBlendFunc()
    for (layer in layers) {
        clearDepth(guiGraphics)
        draw(layer)
    }
    clearDepth(guiGraphics)
    RenderSystem.disableBlend()
    RenderSystem.enableDepthTest()
}

// items are taller than the gap between the layers of vanilla so they would show over the next one
internal fun clearDepth(guiGraphics: GuiGraphics) {
    guiGraphics.flush()
    RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX)
}
