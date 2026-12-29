package xyz.milosworks.klib.ui.layout

import net.minecraft.client.gui.GuiGraphics
import xyz.milosworks.klib.ui.modifiers.appearance.TooltipModifier
import xyz.milosworks.klib.ui.modifiers.input.PointerHoverIconModifier
import xyz.milosworks.klib.ui.modifiers.input.requestCursor
import xyz.milosworks.klib.ui.util.extensions.pose
import xyz.milosworks.klib.util.minecraftClient

// over the slots of this layer and under the next layer
private const val TOOLTIP_Z = 600f
private const val DEBUG_Z = 700f

private class PendingTooltip(val z: Float, val draw: (GuiGraphics) -> Unit)

private var pendingTooltip: PendingTooltip? = null

/** The z of the layer that is being drawn. */
private var layerZ = 0f

/** Leaves [draw] for [paintTooltip], so that nothing covers it. Only the last one of each frame is drawn. */
internal fun deferTooltip(draw: (GuiGraphics) -> Unit) {
    pendingTooltip = PendingTooltip(layerZ, draw)
}

/** The highest z of this node and the ones inside it. */
internal fun LayoutNode.maxEffectiveZ(): Float =
    maxOf(effectiveZ, children.toList().maxOfOrNull { it.maxEffectiveZ() } ?: effectiveZ)

/** Draws this node and everything inside it. */
internal fun LayoutNode.paint(
    x: Int, y: Int, guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float, z: Float = 0f,
) {
    paintContent(x, y, guiGraphics, mouseX, mouseY, partialTick, z)
    paintTooltip(guiGraphics)
    paintDebug(x, y, guiGraphics, mouseX, mouseY, partialTick, z)
}

/**
 * Like [paint], without the tooltip and the debug info. Screens with slots draw them later with [paintTooltip] and
 * [paintDebug].
 */
internal fun LayoutNode.paintContent(
    x: Int, y: Int, guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float, z: Float,
) = guiGraphics.pose {
    layerZ = z
    translate(0f, 0f, z)
    paintRecursive(x, y, guiGraphics, mouseX, mouseY, partialTick)
}

internal fun paintTooltip(guiGraphics: GuiGraphics) {
    val tooltip = pendingTooltip ?: return
    pendingTooltip = null
    guiGraphics.pose {
        translate(0f, 0f, tooltip.z + TOOLTIP_Z)
        tooltip.draw(guiGraphics)
    }
}

internal fun LayoutNode.paintDebug(
    x: Int, y: Int, guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float, z: Float,
) {
    if (debug) guiGraphics.pose {
        translate(0f, 0f, z + DEBUG_Z)
        renderDebug(x, y, guiGraphics, mouseX, mouseY, partialTick)
    }
}

private fun LayoutNode.paintRecursive(
    x: Int, y: Int, guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float,
) {
    val dx = this.x + x
    val dy = this.y + y

    guiGraphics.pose {
        translate(0f, 0f, zIndex)
        drawWithModifiers(dx, dy, guiGraphics) {
            renderer.render(this@paintRecursive, dx, dy, guiGraphics, mouseX, mouseY, partialTick)
            // before the children so the tooltip and the cursor of a child win
            if (isHovered) {
                get<TooltipModifier>()?.lines?.ifEmpty { null }?.let { lines ->
                    deferTooltip { it.renderComponentTooltip(minecraftClient.font, lines, mouseX, mouseY) }
                }
                get<PointerHoverIconModifier>()?.let { guiGraphics.requestCursor(it.icon.cursor) }
            }
            childrenAscendingZ().forEach { it.paintRecursive(dx, dy, guiGraphics, mouseX, mouseY, partialTick) }
            renderer.renderAfterChildren(this@paintRecursive, dx, dy, guiGraphics, mouseX, mouseY, partialTick)
        }
    }
}
