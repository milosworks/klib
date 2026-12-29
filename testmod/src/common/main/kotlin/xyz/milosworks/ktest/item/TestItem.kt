package xyz.milosworks.ktest.item

import net.minecraft.client.Minecraft
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import xyz.milosworks.klib.serialization.NBTHolder
import xyz.milosworks.klib.util.*
import xyz.milosworks.ktest.ui.ItemScreen

/**
 * The item of the testmod. It opens [ItemScreen], and saves how many times it was used, to test [NBTHolder] with an
 * item. [TestBlockEntity][xyz.milosworks.ktest.block.TestBlockEntity] tests it with a block.
 */
class TestItem(properties: Properties) : UsableItem(properties) {

    override fun onUse(level: Level, stack: ItemStack) {
        val data = Data(stack)
        data.uses++

        if (level.isClientSide) {
            Minecraft.getInstance().setScreen(ItemScreen(data.uses))
        }
    }

    /** What is saved in the item, inside its `custom_data` component. */
    class Data(stack: ItemStack) : NBTHolder by NBTHolder.item(stack) {
        var uses by intField()
    }
}
