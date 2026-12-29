package xyz.milosworks.klib.ui.blockentity

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import net.minecraft.server.level.ServerPlayer
import xyz.milosworks.klib.networking.KNetworkChannel
import xyz.milosworks.klib.serialization.SerializationManager
import xyz.milosworks.klib.ui.base.ComposeContainerMenu
import xyz.milosworks.klib.util.minecraftServer

/**
 * What each side does with the changes of a block entity. The client puts the ones from a
 * [BlockEntityStatePacket] in the [ComposeBlockEntityState] of the open menu, and the server puts the ones
 * from a [BlockEntityUpdatePacket] in the
 * [NBTBlockEntity][xyz.milosworks.klib.block.entity.NBTBlockEntity], only if the player has its menu open.
 */
object BlockEntityStatePacketRegistry {
    /** Registers both packets in [KNetworkChannel]. klib already calls it. */
    fun register() {
        KNetworkChannel.clientbound<BlockEntityStatePacket> { packet, context ->
            val state = (context.player.containerMenu as? ComposeContainerMenu<*, *>)?.blockEntityState
            if (state?.pos != packet.pos) return@clientbound

            packet.updates.forEach { (propertyName, value) -> state.updateProperty(propertyName, value) }
        }

        KNetworkChannel.serverbound<BlockEntityUpdatePacket> { packet, context ->
            val player = context.player as? ServerPlayer ?: return@serverbound
            BlockEntityStateManager.applyEdits(packet, player, minecraftServer!!.tickCount.toLong())
        }
    }
}

/**
 * Returns the value that is inside. Without a [serializer], one that goes as bytes is returned as a
 * [ByteArray].
 */
@OptIn(ExperimentalSerializationApi::class)
internal fun BlockEntityStatePacket.SerializedValue.deserialize(serializer: KSerializer<out Any>? = null): Any? = when (this) {
    is BlockEntityStatePacket.SerializedValue.IntValue -> this.value
    is BlockEntityStatePacket.SerializedValue.StringValue -> this.value
    is BlockEntityStatePacket.SerializedValue.BooleanValue -> this.value
    is BlockEntityStatePacket.SerializedValue.FloatValue -> this.value
    is BlockEntityStatePacket.SerializedValue.DoubleValue -> this.value
    is BlockEntityStatePacket.SerializedValue.LongValue -> this.value
    is BlockEntityStatePacket.SerializedValue.ByteValue -> this.value
    is BlockEntityStatePacket.SerializedValue.NullValue -> null
    is BlockEntityStatePacket.SerializedValue.CBORValue -> {
        if (serializer != null) {
            SerializationManager.cbor.decodeFromByteArray(serializer, this.value)
        } else {
            this.value
        }
    }
}

/** Returns this value ready to go in a packet. The [serializer] is only used for the types that go as bytes. */
@Suppress("UNCHECKED_CAST")
@OptIn(ExperimentalSerializationApi::class)
fun <T> T?.toSerializedValue(serializer: KSerializer<T>): BlockEntityStatePacket.SerializedValue = when (this) {
    null -> BlockEntityStatePacket.SerializedValue.NullValue
    is Int -> BlockEntityStatePacket.SerializedValue.IntValue(this)
    is String -> BlockEntityStatePacket.SerializedValue.StringValue(this)
    is Boolean -> BlockEntityStatePacket.SerializedValue.BooleanValue(this)
    is Float -> BlockEntityStatePacket.SerializedValue.FloatValue(this)
    is Double -> BlockEntityStatePacket.SerializedValue.DoubleValue(this)
    is Long -> BlockEntityStatePacket.SerializedValue.LongValue(this)
    is Byte -> BlockEntityStatePacket.SerializedValue.ByteValue(this)
    else -> BlockEntityStatePacket.SerializedValue.CBORValue(SerializationManager.cbor.encodeToByteArray(serializer, this))
}
