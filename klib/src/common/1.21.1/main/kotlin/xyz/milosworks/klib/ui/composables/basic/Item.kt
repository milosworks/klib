package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.*
import com.mojang.blaze3d.platform.Lighting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.renderer.LightTexture
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item.TooltipContext
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import com.mojang.blaze3d.systems.RenderSystem
import org.joml.Vector3f
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.deferTooltip
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.collectIsHoveredAsState
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.debug
import xyz.milosworks.klib.ui.modifiers.input.hoverable

/** How far forward the item is drawn, so that its model does not go behind the composable. */
private const val MODEL_DEPTH = 16f

/**
 * Draws an item, stretched to the size of the composable. It has no size of its own, so give it one with
 * `Modifier.size`. A vanilla slot uses 16.
 *
 * Items have depth, so anything that goes over one needs a
 * [zIndex][xyz.milosworks.klib.ui.modifiers.position.zIndex] higher than 32, or higher than 200 with
 * [showTooltip] because of the count.
 *
 * @param showTooltip Shows the count and the durability bar, and the tooltip when hovered.
 * @param tooltip Lines for the tooltip. They replace the ones of the item unless [tooltipFromItem] is `true`.
 * @param tooltipType Normal or advanced tooltip. `null` follows what the player chose with F3+H.
 */
@Composable
fun Item(
    item: ItemStack,
    showTooltip: Boolean = false,
    tooltip: List<Component> = emptyList(),
    tooltipFromItem: Boolean = tooltip.isEmpty(),
    tooltipType: TooltipFlag? = null,
    tooltipContext: TooltipContext = TooltipContext.EMPTY,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val type =
        if (tooltipType == null && Minecraft.getInstance().options.advancedItemTooltips)
            TooltipFlag.ADVANCED
        else tooltipType ?: TooltipFlag.NORMAL

    val tooltipLines = buildList<Component> {
        if (tooltipFromItem) addAll(item.getTooltipLines(tooltipContext, null, type))
        addAll(tooltip)
    }

    Layout(
        name = "Item",
        measurePolicy = { _, _, constraints ->
            MeasureResult(
                constraints.minWidth,
                constraints.minHeight
            ) {}
        },
        renderer = object : Renderer {
            override fun render(
                node: UINode,
                x: Int,
                y: Int,
                guiGraphics: GuiGraphics,
                mouseX: Int,
                mouseY: Int,
                partialTick: Float
            ) {
                val usesBlockLight =
                    Minecraft.getInstance().itemRenderer.getModel(item, null, null, 0)
                        .usesBlockLight()

                if (!usesBlockLight) Lighting.setupForFlatItems()

                val stack = guiGraphics.pose()
                stack.pushPose()

                stack.translate(x.toFloat(), y.toFloat(), MODEL_DEPTH)

                // scales the matrix and not the PoseStack, that one also stretches the normals and NeoForge doesn't fix them
                stack.last().pose().scale(node.width / 16f, node.height / 16f, 1f)
                stack.translate(8.0, 8.0, 0.0)
                stack.scale(16f, -16f, 16f)

                Minecraft.getInstance().itemRenderer.renderStatic(
                    item,
                    ItemDisplayContext.GUI,
                    LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,
                    stack,
                    Minecraft.getInstance().renderBuffers().bufferSource(),
                    Minecraft.getInstance().level,
                    0
                )
                // without this block items get the light of whatever was drawn before them
                if (usesBlockLight) {
                    RenderSystem.setShaderLights(Vector3f(-1.5f, -0.5f, 0f), Vector3f(0f, -1f, 0f))
                }

                Minecraft.getInstance().renderBuffers().bufferSource().endBatch()
                Lighting.setupFor3DItems()

                stack.popPose()

                if (showTooltip) {
                    guiGraphics.renderItemDecorations(Minecraft.getInstance().font, item, x, y)
                }

                if (!usesBlockLight) {
                    Lighting.setupFor3DItems()
                }

                if (hovered && showTooltip && tooltipLines.isNotEmpty()) {
                    deferTooltip {
                        it.renderTooltip(
                            Minecraft.getInstance().font,
                            tooltipLines, item.tooltipImage,
                            mouseX, mouseY,
                        )
                    }
                }
            }
        },
        modifier = modifier.debug("Item: ${item.item}").hoverable(source)
    )
}