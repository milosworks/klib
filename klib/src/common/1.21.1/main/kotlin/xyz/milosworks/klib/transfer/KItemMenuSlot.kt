package xyz.milosworks.klib.transfer

import earth.terrarium.common_storage_lib.storage.base.UpdateManager
import net.minecraft.world.SimpleContainer
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import xyz.milosworks.klib.ui.base.ComposeContainerMenu
import java.util.function.Predicate

/**
 * A menu slot for a [KItemStorage]. [ComposeContainerMenu] creates it from the storage passed to `handler`.
 *
 * @param filter Only the stacks it accepts can be placed in the slot.
 */
class KItemMenuSlot(
    private val storage: KItemStorage,
    val filter: Predicate<ItemStack> = Predicate { true },
    slot: Int, x: Int, y: Int,
    private val owningMenu: ComposeContainerMenu<*, *>,
) : Slot(SimpleContainer(0), slot, x, y) {
    override fun isActive(): Boolean = owningMenu.isSlotVisible(index)

    override fun getItem(): ItemStack {
        val slot = storage[containerSlot]
        return slot.getItem()
    }

    override fun set(stack: ItemStack) {
        val slot = storage[containerSlot]
        slot.set(stack)
        setChanged()
    }

    override fun getMaxStackSize(): Int {
        val slot = storage[containerSlot]
        return slot.getMaxStackSize()
    }

    override fun setChanged() {
        UpdateManager.batch(storage)
    }

    override fun remove(amount: Int): ItemStack {
        val slot = storage[containerSlot]
        val ret = slot.remove(amount)
        setChanged()
        return ret
    }

    override fun mayPlace(stack: ItemStack): Boolean {
        return filter.test(stack)
    }
}
