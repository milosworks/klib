package xyz.milosworks.ktest.ui.sections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import dev.architectury.fluid.FluidStack
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.level.material.Fluids
import xyz.milosworks.klib.ui.blockentity.observeProperty
import xyz.milosworks.klib.ui.composables.basic.EnergyBar
import xyz.milosworks.klib.ui.composables.basic.FluidTank
import xyz.milosworks.klib.ui.composables.basic.Icon
import xyz.milosworks.klib.ui.composables.basic.ProgressBar
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.ktest.block.TestBlockEntity
import xyz.milosworks.ktest.ui.CONTENT_WIDTH

/**
 * The bars, with the values of [TestBlockEntity]. You don't have to do anything for them to move, because the block
 * changes its values on the server and [observeProperty] receives them.
 */
@Composable
internal fun IndicatorsSection() {
    val progress by observeProperty("progress", 0f)
    val energy by observeProperty("energy", 0L)
    val fluid by observeProperty("fluid", 0L)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            Component.literal("All three are driven by the block entity's tick."),
            dropShadow = false,
            fontScale = 0.85f,
        )

        ProgressBar(progress = progress ?: 0f, modifier = Modifier.width(CONTENT_WIDTH))
        Text(Component.literal("Progress: ${((progress ?: 0f) * 100).toInt()}%"), dropShadow = false)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            EnergyBar(
                energy = energy ?: 0L,
                capacity = TestBlockEntity.ENERGY_CAPACITY,
            )
            FluidTank(
                fluid = FluidStack.create(Fluids.WATER, fluid ?: 0L),
                capacity = TestBlockEntity.FLUID_CAPACITY,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(Component.literal("Energy: ${energy ?: 0L}"), dropShadow = false, fontScale = 0.85f)
                Text(Component.literal("Fluid: ${fluid ?: 0L} mB"), dropShadow = false, fontScale = 0.85f)
                Icon(
                    texture = ResourceLocation.parse("minecraft:textures/item/diamond.png"),
                    size = 16,
                    textureWidth = 16,
                    textureHeight = 16,
                )
            }
        }
    }
}
