package xyz.milosworks.klib.ui.hud

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import org.lwjgl.opengl.GL11
import xyz.milosworks.klib.ui.base.ComposeScene
import xyz.milosworks.klib.ui.base.LocalScreenSize
import xyz.milosworks.klib.ui.layer.Layer
import xyz.milosworks.klib.ui.layout.primitive.IntSize
import xyz.milosworks.klib.ui.modifiers.core.Constraints
import xyz.milosworks.klib.util.minecraftClient

// off screen so nothing counts as hovered
private const val NO_POINTER = -1

/**
 * Composes and draws everything in [HudRegistry]. Each loader calls [render] once per slot on every frame, NeoForge
 * from `registerHudLayers` and Fabric from `GuiMixin`. The slot `n` is drawn right before the [VanillaHudLayer] with
 * the ordinal `n`, and there is one more after the last layer.
 */
internal object HudHost {
    private var scene: ComposeScene? = null
    private var mounted = 0
    private val slots = List(VanillaHudLayer.entries.size + 1) { mutableListOf<Layer>() }
    private val ticks = mutableIntStateOf(0)

    // how many HUDs hide each part
    private val hiders = IntArray(VanillaHudPart.entries.size)

    fun hide(part: VanillaHudPart) {
        hiders[part.ordinal]++
    }

    fun show(part: VanillaHudPart) {
        hiders[part.ordinal]--
    }

    fun isHidden(part: VanillaHudPart): Boolean = hiders[part.ordinal] > 0

    fun render(slot: Int, guiGraphics: GuiGraphics, deltaTracker: DeltaTracker) {
        val minecraft = minecraftClient
        if (minecraft.options.hideGui || minecraft.player == null) return

        if (slot == 0) beginFrame(minecraft, guiGraphics)

        val scene = scene ?: return
        val layers = slots[slot].ifEmpty { return }
        val constraints = Constraints(maxWidth = scene.size.width, maxHeight = scene.size.height)
        val partialTick = deltaTracker.getGameTimeDeltaPartialTick(false)

        RenderSystem.enableBlend()
        RenderSystem.defaultBlendFunc()
        scene.withSnapshot {
            for (layer in layers) {
                clearDepth(guiGraphics)
                layer.rootNode.measure(constraints)
                layer.rootNode.render(0, 0, guiGraphics, NO_POINTER, NO_POINTER, partialTick, 0f)
            }
        }
        clearDepth(guiGraphics)
        RenderSystem.disableBlend()
        RenderSystem.enableDepthTest()
    }

    /**
     * Removes every HUD. Called from [KLib][xyz.milosworks.klib.KLib] when the player leaves the world. When they join
     * another one, the HUDs are composed again.
     */
    fun close() {
        scene?.close()
        scene = null
        mounted = 0
        slots.forEach { it.clear() }
    }

    private fun beginFrame(minecraft: Minecraft, guiGraphics: GuiGraphics) {
        val entries = HudRegistry.entries
        if (entries.isEmpty()) return

        // not asynchronous bc HUDs read the player and the level, and those change on this thread
        val scene = scene ?: ComposeScene(asynchronous = false).also {
            it.start()
            scene = it
        }
        scene.size = IntSize(guiGraphics.guiWidth(), guiGraphics.guiHeight())
        ticks.intValue = minecraft.gui.guiTicks

        while (mounted < entries.size) mount(scene, entries[mounted++])
        scene.beginFrame()
    }

    private fun mount(scene: ComposeScene, entry: HudEntry) {
        scene.layerManager.push { _ ->
            CompositionLocalProvider(
                LocalScreenSize provides scene.size,
                LocalHudTicks provides ticks,
            ) {
                entry.content()
            }
        }
        slots[entry.placement.slot] += scene.layerManager.layers.last()
    }

    // items are taller than the gap between the layers of vanilla so they would show over the next one
    private fun clearDepth(guiGraphics: GuiGraphics) {
        guiGraphics.flush()
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX)
    }
}
