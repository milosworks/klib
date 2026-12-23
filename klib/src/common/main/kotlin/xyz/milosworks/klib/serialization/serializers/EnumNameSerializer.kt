package xyz.milosworks.klib.serialization.serializers

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Saves an enum as its name.
 *
 * NBT can't save an enum with the serializer it has by default. Every enum that is saved with
 * [KSerializer.codec][xyz.milosworks.klib.serialization.codec] or in an
 * [NBTHolder][xyz.milosworks.klib.serialization.NBTHolder] needs one of these.
 *
 * ### Example
 * ```kotlin
 * @Serializable(ModeSerializer::class)
 * enum class Mode { ON, OFF }
 *
 * object ModeSerializer : EnumNameSerializer<Mode>("Mode", Mode.entries)
 * ```
 */
abstract class EnumNameSerializer<T : Enum<T>>(
    name: String,
    private val entries: List<T>,
) : KSerializer<T> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor(name, PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: T) = encoder.encodeString(value.name)

    override fun deserialize(decoder: Decoder): T {
        val name = decoder.decodeString()

        return entries.firstOrNull { it.name == name }
            ?: throw SerializationException("Unknown ${descriptor.serialName} $name")
    }
}
