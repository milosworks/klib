package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.Composable
import com.mojang.blaze3d.platform.Lighting
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.renderer.LightTexture
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import org.joml.Quaternionf
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.debug
import xyz.milosworks.klib.ui.util.extensions.pose

/**
 * Draws an entity in 3D. It has no size of its own, so give it one with `Modifier.size`. An entity can be
 * wider than the composable, use [clipToBounds][xyz.milosworks.klib.ui.modifiers.appearance.clipToBounds] to
 * hide what is left outside.
 *
 * Entities have depth, so anything that goes over one needs a
 * [zIndex][xyz.milosworks.klib.ui.modifiers.position.zIndex] higher than twice its height.
 *
 * **Note:** An entity that is not in the world never ticks, so its animations stay still until something
 * changes its `tickCount`.
 *
 * ### Example
 * ```kotlin
 * val pig = remember { EntityType.PIG.create(level) }
 * if (pig != null) Entity(pig, Modifier.size(32), yaw = 30f, pitch = 15f)
 * ```
 *
 * @param yaw How many degrees it turns to its side. With 0 it looks at the player.
 * @param pitch How many degrees it leans to the player, to see it from above.
 * @param blocks How many blocks of the world fit from the bottom to the top.
 * @param middle Which height of the entity goes in the middle, in blocks from its feet.
 */
@Composable
fun Entity(
    entity: Entity,
    modifier: Modifier = Modifier,
    yaw: Float = 0f,
    pitch: Float = 0f,
    blocks: Float = entity.bbHeight,
    middle: Float = entity.bbHeight / 2,
) {
    Layout(
        name = "Entity",
        measurePolicy = { _, _, constraints ->
            MeasureResult(constraints.minWidth, constraints.minHeight) {}
        },
        renderer = object : Renderer {
            override fun render(
                node: UINode, x: Int, y: Int,
                guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float,
            ) = guiGraphics.pose {
                val size = node.height / blocks
                translate(x + node.width / 2f, y + node.height / 2f, node.height.toFloat())
                scale(size, -size, size)
                val turn = Quaternionf().rotationX(pitch * Mth.DEG_TO_RAD).rotateY(yaw * Mth.DEG_TO_RAD)
                mulPose(turn)
                translate(0f, -middle, 0f)

                Lighting.setupForEntityInInventory()
                val dispatcher = Minecraft.getInstance().entityRenderDispatcher
                dispatcher.overrideCameraOrientation(turn.conjugate())
                dispatcher.setRenderShadow(false)
                // the partialTick of a screen is the time since the last frame, so animations can't use it
                val tickPart = Minecraft.getInstance().timer.getGameTimeDeltaPartialTick(true)
                @Suppress("DEPRECATION")
                RenderSystem.runAsFancy {
                    dispatcher.render(
                        entity, .0, .0, .0, 0f, tickPart, this, guiGraphics.bufferSource(), LightTexture.FULL_BRIGHT,
                    )
                    guiGraphics.flush()
                }
                dispatcher.setRenderShadow(true)
                Lighting.setupFor3DItems()
            }
        },
        modifier = modifier.debug("Entity: ${entity.type}"),
    )
}
