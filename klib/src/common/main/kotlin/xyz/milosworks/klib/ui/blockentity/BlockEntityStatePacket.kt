package xyz.milosworks.klib.ui.blockentity

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import xyz.milosworks.klib.serialization.SerializationManager
import xyz.milosworks.klib.serialization.serializers.SBlockPos
import net.minecraft.core.BlockPos

/**
 * The changes of a block entity, from the server to the players that have it open.
 *
 * @property updates The new value of each property, by its name in snake case.
 * @property timestamp The server tick in which the packet was created.
 */
@Serializable
data class BlockEntityStatePacket(
    val pos: SBlockPos,
    val updates: Map<String, SerializedValue> = emptyMap(),
    val timestamp: Long = 0,
) {
    /**
     * The value of a property inside a packet. A type that has no class of its own here goes in [CBORValue], as
     * bytes.
     */
    @Serializable
    sealed class SerializedValue {
        @Serializable
        data class IntValue(val value: Int) : SerializedValue()

        @Serializable
        data class StringValue(val value: String) : SerializedValue()

        @Serializable
        data class BooleanValue(val value: Boolean) : SerializedValue()

        @Serializable
        data class FloatValue(val value: Float) : SerializedValue()

        @Serializable
        data class DoubleValue(val value: Double) : SerializedValue()

        @Serializable
        data class LongValue(val value: Long) : SerializedValue()

        @Serializable
        data class ByteValue(val value: Byte) : SerializedValue()

        @Serializable
        data class CBORValue(val value: ByteArray) : SerializedValue() {
            override fun equals(other: Any?): Boolean {
                if (this === other) return true
                if (javaClass != other?.javaClass) return false

                other as CBORValue

                return value.contentEquals(other.value)
            }

            override fun hashCode(): Int {
                return value.contentHashCode()
            }
        }

        @Serializable
        object NullValue : SerializedValue()
    }

    companion object {
        /** Returns a packet with the change of one property. */
        fun singleUpdate(
            pos: BlockPos,
            propertyName: String,
            value: SerializedValue,
            timestamp: Long = 0,
        ): BlockEntityStatePacket = BlockEntityStatePacket(
            pos = pos,
            updates = mapOf(propertyName to value),
            timestamp = timestamp,
        )
    }
}
