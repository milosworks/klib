package xyz.milosworks.klib.registry

import dev.architectury.registry.CreativeTabRegistry
import dev.architectury.registry.registries.RegistrySupplier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import xyz.milosworks.klib.util.*

/**
 * Registers a tab of the creative inventory. In [block] you give it its title, its icon and its items.
 *
 * ### Example
 * ```kotlin
 * object MyTabs : RegistryHelper<CreativeModeTab>(MyMod.MOD, Registries.CREATIVE_MODE_TAB) {
 *     val MAIN_TAB by create("main") {
 *         title(Component.literal("My Mod Tab"))
 *         icon { ItemStack(MyItems.MY_ITEM) }
 *         displayItems { _, output ->
 *             output.accept(MyItems.MY_ITEM)
 *         }
 *     }
 * }
 * ```
 */
@Suppress("UNCHECKED_CAST", "UnstableApiUsage")
fun <T : CreativeModeTab, V : T> RegistryHelper<T>.create(
    id: String,
    block: CreativeModeTab.Builder.() -> Unit
): RegistrySupplier<V> {
    return register(id) { CreativeTabRegistry.create(block) as V }
}

/**
 * Registers a block, and also its item if you give an [itemRegistry]. Call the `init` of the blocks before the one of
 * the items, because the item needs its block to be registered.
 *
 * ### Example
 * ```kotlin
 * object MyItems : RegistryHelper<Item>(MyMod.MOD, Registries.ITEM)
 *
 * object MyBlocks : RegistryHelper<Block>(MyMod.MOD, Registries.BLOCK) {
 *     // with its item
 *     val MY_BLOCK by block("my_block", itemRegistry = MyItems) { key ->
 *         Block(BlockBehaviour.Properties.of().setId(key))
 *     }
 *
 *     // only the block, no item
 *     val HIDDEN_BLOCK by block("hidden") { key ->
 *         Block(BlockBehaviour.Properties.of().setId(key))
 *     }
 * }
 *
 * // on mod init
 * MyBlocks.init()
 * MyItems.init()
 * ```
 *
 * @param itemRegistry Where the item is registered, with the same [id]. With `null` the block has no item.
 * @param itemSupplier Creates the item. By default it is a normal [BlockItem], and with `null` the block has no item.
 * @param supplier Creates the block. It gets the key that its properties need.
 */
fun <V : Block> RegistryHelper<Block>.block(
    id: String,
    itemRegistry: RegistryHelper<Item>? = null,
    itemSupplier: ((V, Item.Properties) -> BlockItem)? = { block, props -> BlockItem(block, props) },
    supplier: (ResourceKey<Block>) -> V,
): RegistrySupplier<V> {
    val holder = register(id, supplier)

    if (itemRegistry != null && itemSupplier != null) {
        itemRegistry.register(id) { key ->
            itemSupplier(holder.get(), Item.Properties().setId(key).useBlockDescriptionPrefix())
        }
    }

    return holder
}