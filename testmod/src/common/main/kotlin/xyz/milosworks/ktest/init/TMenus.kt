package xyz.milosworks.ktest.init

import net.minecraft.core.registries.Registries
import net.minecraft.world.inventory.MenuType
import xyz.milosworks.klib.registry.RegistryHelper
import xyz.milosworks.ktest.KTest
import xyz.milosworks.ktest.blockMenuType
import xyz.milosworks.ktest.ui.UIMenu

object TMenus : RegistryHelper<MenuType<*>>(KTest.MOD, Registries.MENU) {
    val UI: MenuType<UIMenu> by register("ui") {
        blockMenuType { id, inventory, pos ->
            UIMenu(id, inventory, TBlockEntities.TEST.getBlockEntity(inventory.player.level(), pos)!!)
        }
    }
}
