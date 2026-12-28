package xyz.milosworks.ktest.ui.sections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.EntityType
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Blocks
import xyz.milosworks.klib.ui.composables.basic.Block
import xyz.milosworks.klib.ui.composables.basic.Canvas
import xyz.milosworks.klib.ui.composables.basic.Entity
import xyz.milosworks.klib.ui.composables.basic.Item
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.basic.Texture
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.appearance.clipToBounds
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.size
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.ui.util.extensions.drawRectOutline

/** Big enough to see the shading of the blocks. */
private const val RENDERABLE_SIZE = 48

/**
 * Blocks, items, entities, textures and a canvas. The blocks are a full one, one that is not full, a translucent one, and a chest, which
 * [Block] has to draw in another way because it has no model, only a block entity renderer.
 */
@Composable
internal fun RenderablesSection() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Label("Block - full, partial, translucent, block entity")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Block(Blocks.FURNACE.defaultBlockState(), modifier = Modifier.size(RENDERABLE_SIZE))
            Block(Blocks.OAK_STAIRS.defaultBlockState(), modifier = Modifier.size(RENDERABLE_SIZE))
            Block(Blocks.BLUE_STAINED_GLASS.defaultBlockState(), modifier = Modifier.size(RENDERABLE_SIZE))
            Block(Blocks.CHEST.defaultBlockState(), modifier = Modifier.size(RENDERABLE_SIZE))
        }

        Label("Item - hover for the stack's own tooltip")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Item(Items.DIAMOND_AXE.defaultInstance, showTooltip = true, modifier = Modifier.size(RENDERABLE_SIZE))
            Item(ItemStack(Items.GOLDEN_APPLE, 12), showTooltip = true, modifier = Modifier.size(RENDERABLE_SIZE))
            Item(Items.OAK_LOG.defaultInstance, showTooltip = true, modifier = Modifier.size(RENDERABLE_SIZE))
        }

        Label("Entity - whole, turned, and closer than what fits")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val pig = remember { Minecraft.getInstance().level?.let { EntityType.PIG.create(it) } }
            if (pig != null) {
                Entity(pig, Modifier.size(RENDERABLE_SIZE))
                Entity(pig, Modifier.size(RENDERABLE_SIZE), yaw = 35f, pitch = 25f)
                Entity(pig, Modifier.size(RENDERABLE_SIZE).clipToBounds(), yaw = 35f, blocks = .5f)
            }
        }

        Label("Texture - a UV region of a raw png, and a sprite. Canvas - a square")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Texture(
                ResourceLocation.parse("minecraft:textures/block/diamond_block.png"),
                0f,
                0f,
                16,
                16,
                16,
                16,
                Modifier.size(RENDERABLE_SIZE),
            )
            Texture(ResourceLocation.parse("minecraft:hud/heart/full"), Modifier.size(RENDERABLE_SIZE))
            Canvas(Modifier.size(RENDERABLE_SIZE)) {
                guiGraphics.drawRectOutline(x, y, width, height, KColor.WHITE.argb, thickness = 3)
            }
        }
    }
}

@Composable
private fun Label(text: String) =
    Text(Component.literal(text), dropShadow = false, fontScale = 0.85f)
