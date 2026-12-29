package xyz.milosworks.klib.block.entity

import xyz.milosworks.klib.serialization.NBTHolder
import xyz.milosworks.klib.serialization.SerializationRegistries
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState

/**
 * A block entity that saves and loads by itself the fields you declare with the functions of [NBTHolder], like
 * [intField][NBTHolder.intField].
 *
 * ### Example
 * ```kotlin
 * class MyBlockEntity(pos: BlockPos, state: BlockState) : NBTBlockEntity(MY_TYPE, pos, state) {
 *     var energy by intField()
 *     var label by stringField { "default" }
 *     val items by itemField(9)
 * }
 * ```
 *
 * You don't need to call [setChanged][BlockEntity.setChanged] when you change a field, it is already done. To send a
 * field to the players, mark it with [Sync][xyz.milosworks.klib.serialization.Sync].
 */
abstract class NBTBlockEntity(type: BlockEntityType<*>, pos: BlockPos, blockState: BlockState) : BlockEntity(
    type, pos,
    blockState
), NBTHolder by NBTHolder.create() {
    override fun loadAdditional(compoundTag: CompoundTag, provider: HolderLookup.Provider) {
        super.loadAdditional(compoundTag, provider)
        SerializationRegistries.with(provider) { loadFromTag(compoundTag) }
    }

    override fun saveAdditional(compoundTag: CompoundTag, provider: HolderLookup.Provider) {
        super.saveAdditional(compoundTag, provider)
        SerializationRegistries.with(provider) { saveToTag(compoundTag) }
    }

    /**
     * The fields that have [Sync][xyz.milosworks.klib.serialization.Sync]. The game sends them to a player when the
     * chunk of the block loads.
     */
    override fun getUpdateTag(provider: HolderLookup.Provider): CompoundTag {
        return SerializationRegistries.with(provider) { getSyncTag() }
    }

    /**
     * A packet with [getUpdateTag]. The game sends it to the players that are near when you call
     * [Level.sendBlockUpdated][net.minecraft.world.level.Level.sendBlockUpdated].
     */
    override fun getUpdatePacket(): Packet<ClientGamePacketListener>? {
        return ClientboundBlockEntityDataPacket.create(this)
    }
}
