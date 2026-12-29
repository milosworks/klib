package xyz.milosworks.ktest.block

import earth.terrarium.common_storage_lib.item.util.ItemProvider
import earth.terrarium.common_storage_lib.resources.item.ItemResource
import earth.terrarium.common_storage_lib.storage.base.CommonStorage
import net.minecraft.core.Direction
import xyz.milosworks.klib.transfer.KItemStorage

/** A block entity whose items the hoppers and the pipes can use. */
interface ItemHolder : ItemProvider.BlockEntity {
    val items: KItemStorage

    override fun getItems(direction: Direction?): CommonStorage<ItemResource> = items
}

/** Does nothing, Common Storage Lib finds the [ItemHolder] by itself. */
fun registerItemHolders() = Unit
