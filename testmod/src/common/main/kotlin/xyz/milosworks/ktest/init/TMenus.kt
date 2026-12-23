package xyz.milosworks.ktest.init

import dev.architectury.registry.menu.MenuRegistry
import net.minecraft.core.registries.Registries
import net.minecraft.world.inventory.MenuType
import xyz.milosworks.klib.registry.RegistryHelper
import xyz.milosworks.ktest.KTest
import xyz.milosworks.ktest.ui.UIMenu
import xyz.milosworks.ktest.ui.UIScreen

object TMenus : RegistryHelper<MenuType<*>>(KTest.MOD, Registries.MENU) {
    val UI: MenuType<UIMenu> by register("ui") { ->
        MenuRegistry.ofExtended { id, inventory, buf ->
            UIMenu(
                id,
                inventory,
                TBlockEntities.TEST.getBlockEntity(inventory.player.level(), buf.readBlockPos())!!
            )
        }
    }

    override fun initClient() {
        MenuRegistry.registerScreenFactory(UI, ::UIScreen)
    }
}
