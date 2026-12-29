package xyz.milosworks.ktest.init

import net.minecraft.core.registries.Registries
import net.minecraft.world.item.Item
import xyz.milosworks.klib.registry.RegistryHelper
import xyz.milosworks.klib.util.*
import xyz.milosworks.ktest.KTest
import xyz.milosworks.ktest.item.TestItem

object TItems : RegistryHelper<Item>(KTest.MOD, Registries.ITEM) {
    val TEST_ITEM by register("test_item") { TestItem(Item.Properties().setId(it)) }
}
