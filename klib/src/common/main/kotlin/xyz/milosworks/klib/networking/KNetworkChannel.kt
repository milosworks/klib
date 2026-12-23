package xyz.milosworks.klib.networking

import xyz.milosworks.klib.KLib
import xyz.milosworks.klib.ui.base.ComposeContainerMenu
import xyz.milosworks.klib.ui.blockentity.BlockEntityStatePacketRegistry
import xyz.milosworks.klib.util.get

/**
 * klib's own [NetworkChannel], used for its internal packets: the slots of a [ComposeContainerMenu] and the state
 * of its block entity. Not intended for other mods, create your own [NetworkChannel] instead.
 */
object KNetworkChannel : NetworkChannel(KLib["main"]) {
    /** Registers the packets of klib, and then the channel. Called once from [KLib.init]. */
    fun init() {
        ComposeContainerMenu.register()
        BlockEntityStatePacketRegistry.register()
        register()
    }
}
