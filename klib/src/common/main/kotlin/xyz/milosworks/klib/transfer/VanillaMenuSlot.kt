package xyz.milosworks.klib.transfer

import earth.terrarium.common_storage_lib.item.impl.vanilla.AbstractVanillaContainer
import earth.terrarium.common_storage_lib.item.impl.vanilla.VanillaDelegatingSlot
import earth.terrarium.common_storage_lib.storage.base.UpdateManager
import net.minecraft.world.SimpleContainer
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import xyz.milosworks.klib.ui.base.ComposeContainerMenu
import java.util.function.Predicate

/**
 * A menu slot for an [AbstractVanillaContainer]. [ComposeContainerMenu] creates it from the storage
 * passed to `handler`.
 *
 * @param filter Only the stacks it accepts can be placed in the slot.
 */
class VanillaMenuSlot(
    private val storage: AbstractVanillaContainer,
    val filter: Predicate<ItemStack> = Predicate { true },
    slot: Int, x: Int, y: Int,
    private val owningMenu: ComposeContainerMenu<*, *>,
) : Slot(SimpleContainer(0), slot, x, y) {
    override fun isActive(): Boolean = owningMenu.isSlotVisible(index)

    override fun getItem(): ItemStack {
        val slot = storage[containerSlot] as VanillaDelegatingSlot
        return slot.createSnapshot()
    }

    override fun set(stack: ItemStack) {
        val slot = storage[containerSlot] as VanillaDelegatingSlot
        slot.readSnapshot(stack)
        setChanged()
    }

    override fun getMaxStackSize(): Int {
        val slot = storage[containerSlot] as VanillaDelegatingSlot
        return slot.getLimit(slot.resource).toInt()
    }

    override fun setChanged() {
        UpdateManager.batch(storage)
    }

    override fun remove(amount: Int): ItemStack {
        // set() already calls setChanged()
        return if (!item.isEmpty && amount > 0) item.let {
            val ret = it.split(amount)
            set(it)
            ret
        } else ItemStack.EMPTY
    }

    override fun mayPlace(stack: ItemStack): Boolean {
        return filter.test(stack)
    }
}
