package xyz.milosworks.ktest.init

import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack
import xyz.milosworks.klib.registry.RegistryHelper
import xyz.milosworks.klib.registry.create
import xyz.milosworks.ktest.KTest

object TCreativeTabs : RegistryHelper<CreativeModeTab>(KTest.MOD, Registries.CREATIVE_MODE_TAB) {
    val TAB by create("tab") { ->
        title(Component.literal("Test"))
        icon { ItemStack(TBlocks.TEST) }
        displayItems { _, o ->
            o.accept(TBlocks.TEST)
            o.accept(TItems.TEST_ITEM)
        }
    }
}
