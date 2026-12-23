package xyz.milosworks.klib.serialization.serializers

import kotlinx.serialization.Contextual
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.modules.SerializersModule
import xyz.milosworks.klib.ui.util.argb
import java.awt.Color
import java.util.UUID

typealias SColor = @Contextual Color

/** A [UUID] for the properties of a `@Serializable` class, saved with [UUIDSerializer]. */
typealias SUUID = @Contextual UUID

object ColorSerializer : KSerializer<Color> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Color", PrimitiveKind.INT)
    override fun serialize(encoder: Encoder, value: Color) = encoder.encodeInt(value.argb)
    override fun deserialize(decoder: Decoder): Color = Color(decoder.decodeInt(), true)
}

/** Saves a [UUID] as text. */
object UUIDSerializer : KSerializer<UUID> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("UUID", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: UUID) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): UUID = UUID.fromString(decoder.decodeString())
}

/** The serializers klib adds for [Color] and [UUID]. */
val BuiltInSerializersModule = SerializersModule {
    contextual(Color::class, ColorSerializer)
    contextual(UUID::class, UUIDSerializer)
}
