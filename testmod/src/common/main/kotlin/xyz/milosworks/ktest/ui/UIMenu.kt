package xyz.milosworks.ktest.ui

import net.minecraft.world.entity.player.Inventory
import xyz.milosworks.klib.ui.base.ComposeContainerMenu
import xyz.milosworks.ktest.block.TestBlockEntity
import xyz.milosworks.ktest.init.TMenus

/**
 * The menu of [UIScreen]. It has a group of slots for each [UISection], and all of them have the same items, the ones
 * of [TestBlockEntity]. Only the sections with [UISection.hasSlots] show theirs.
 */
class UIMenu(id: Int, inventory: Inventory, tile: TestBlockEntity) :
    ComposeContainerMenu<TestBlockEntity, UIMenu>(TMenus.UI, id, inventory, tile) {

    override fun registerSlotHandlers() {
        for (section in UISection.entries) {
            handler(section.slotGroup, tile.items)
        }
    }
}
