package xyz.milosworks.klib.ui.blockentity

import kotlinx.serialization.Serializable
import xyz.milosworks.klib.serialization.serializers.SBlockPos
import net.minecraft.core.BlockPos

/**
 * The changes a player makes to a block entity from its screen, from the client to the server.
 *
 * @property updates The new value of each property, by its name in snake case.
 */
@Serializable
data class BlockEntityUpdatePacket(
    val pos: SBlockPos,
    val updates: Map<String, BlockEntityStatePacket.SerializedValue>,
) {
    companion object {
        /** Returns a packet with the change of one property. */
        fun singleUpdate(
            pos: BlockPos,
            propertyName: String,
            value: BlockEntityStatePacket.SerializedValue,
        ): BlockEntityUpdatePacket = BlockEntityUpdatePacket(
            pos = pos,
            updates = mapOf(propertyName to value),
        )
    }
}
