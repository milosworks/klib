@file:Suppress("FunctionName", "unused")
@file:OptIn(ExperimentalSerializationApi::class)

package xyz.milosworks.klib.serialization

import com.google.gson.JsonParser
import com.mojang.datafixers.util.Pair
import com.mojang.serialization.Codec
import com.mojang.serialization.DataResult
import com.mojang.serialization.DynamicOps
import kotlinx.serialization.*
import kotlinx.serialization.builtins.ArraySerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.descriptors.*
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonElement
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.resources.RegistryOps
import xyz.milosworks.klib.util.*
import kotlin.reflect.KClass
import com.google.gson.JsonElement as GsonElement

/** Gets data from a [RegistryFriendlyByteBuf] using the provided [KSerializer] */
fun <T : Any> RegistryFriendlyByteBuf.read(serializer: KSerializer<T>): T =
    SerializationRegistries.with(registryAccess()) {
        SerializationManager.cbor.decodeFromByteArray(serializer, readByteArray())
    }

/** Writes data into a [RegistryFriendlyByteBuf] using the [KSerializer] of its class */
@OptIn(InternalSerializationApi::class)
@Suppress("UNCHECKED_CAST")
fun <T : Any> RegistryFriendlyByteBuf.write(data: T): FriendlyByteBuf = write(data::class.serializer() as KSerializer<T>, data)

/** Writes data into a [RegistryFriendlyByteBuf] using a [KSerializer] */
fun <T : Any> RegistryFriendlyByteBuf.write(serializer: KSerializer<T>, data: T): FriendlyByteBuf =
    SerializationRegistries.with(registryAccess()) {
        writeByteArray(SerializationManager.cbor.encodeToByteArray(serializer, data))
    }

/**
 * Converts a [Codec] into a [KSerializer].
 *
 * **Note:** By default JSON, NBT and CBOR are supported. Check
 * [registerSerializer][SerializationManager.SerializationManagerBuilder.registerSerializer] to register another
 * format. Trying to use an unregistered one will result in an [UnsupportedOperationException].
 */
val <T : Any> Codec<T>.kSerializer: KSerializer<T>
    get() = CodecSerializer(this)

/**
 * Converts a [KSerializer] into a [Codec].
 *
 * **Note:** By default `JsonOps` and `NbtOps` are supported. Check
 * [registerDynamicOp][SerializationManager.SerializationManagerBuilder.registerDynamicOp] to register another
 * [DynamicOps]. Trying to use an unregistered one will result in an error in the [DataResult].
 *
 * ### Example
 * ```kotlin
 * @Serializable
 * data class TestData(
 *     val str: String,
 *     val int: Int,
 *     val float: Float,
 *     val double: Double,
 *     val boolean: Boolean
 * )
 *
 * val TestCodec = TestData.serializer().codec
 *
 * // by hand it would be
 * val ManualTestCodec: Codec<TestData> = RecordCodecBuilder.create {
 *     it.group(
 *         Codec.STRING.fieldOf("str").forGetter(TestData::str),
 *         Codec.INT.fieldOf("int").forGetter(TestData::int),
 *         Codec.FLOAT.fieldOf("float").forGetter(TestData::float),
 *         Codec.DOUBLE.fieldOf("double").forGetter(TestData::double),
 *         Codec.BOOL.fieldOf("boolean").forGetter(TestData::boolean)
 *     ).apply(it, ::TestData)
 * }
 * ```
 *
 * ### Saving a class in NBT
 * ```kotlin
 * @Serializable
 * @SerialName("machine") // without this, renaming the class loses the data
 * data class Machine(
 *     val mode: Mode, // enums need an EnumNameSerializer
 *     val owner: String? = null, // the default has to be null
 * )
 * ```
 */
val <T : Any> KSerializer<T>.codec: Codec<T>
    get() = SerializerCodec(this)

/** Converts any [KSerializer] into a [StreamCodec] using Cbor */
val <T : Any> KSerializer<T>.streamCodec: StreamCodec<RegistryFriendlyByteBuf, T>
    get() = StreamCodec.of<RegistryFriendlyByteBuf, T>(
        { buffer, value -> buffer.write(this, value) },
        { buffer -> buffer.read(this) }
    )

/**
 * Returns serial descriptor that delegates all the calls to descriptor returned by [deferred] block.
 * Used to resolve cyclic dependencies between recursive serializable structures.
 */
@OptIn(SealedSerializationApi::class)
fun defer(deferred: () -> SerialDescriptor): SerialDescriptor = object : SerialDescriptor {

    private val original: SerialDescriptor by lazy(deferred)

    override val serialName: String
        get() = original.serialName
    override val kind: SerialKind
        get() = original.kind
    override val elementsCount: Int
        get() = original.elementsCount
    override val isInline: Boolean
        get() = original.isInline
    override val isNullable: Boolean
        get() = original.isNullable
    override val annotations: List<Annotation>
        get() = original.annotations

    override fun getElementName(index: Int): String = original.getElementName(index)
    override fun getElementIndex(name: String): Int = original.getElementIndex(name)
    override fun getElementAnnotations(index: Int): List<Annotation> = original.getElementAnnotations(index)
    override fun getElementDescriptor(index: Int): SerialDescriptor = original.getElementDescriptor(index)
    override fun isElementOptional(index: Int): Boolean = original.isElementOptional(index)
}

/**
 * Used for [KSerializer.codec], you could extend this class to make any modifications you like.
 *
 * **Note:** It is HIGHLY recommended to just use the extension [KSerializer.codec] instead of manually using this class.
 */
open class SerializerCodec<T : Any>(private val serializer: KSerializer<T>) : Codec<T> {
    @Suppress("UNCHECKED_CAST")
    override fun <V : Any> encode(input: T, ops: DynamicOps<V>, prefix: V): DataResult<V> {
        return tryOrThrow {
            val cod = SerializationManager[ops]
                ?: throw UnsupportedOperationException("${ops::class.simpleName} is not a supported DynamicOps instance.")

            withRegistriesOf(ops) { cod.encode(input, serializer as KSerializer<Any>) as V }
        }
    }

    @Suppress("UNCHECKED_CAST")
    override fun <V : Any> decode(
        ops: DynamicOps<V>,
        input: V
    ): DataResult<Pair<T, V>> {
        return tryOrThrow {
            val cod = SerializationManager[ops]
                ?: throw UnsupportedOperationException("${ops::class.simpleName} is not a supported DynamicOps instance.")

            val value = withRegistriesOf(ops) { cod.decode(input, serializer as KSerializer<Any>) as T }

            Pair(value, input)
        }
    }
}

private fun <R> withRegistriesOf(ops: DynamicOps<*>, block: () -> R): R =
    if (ops is RegistryOps<*>) SerializationRegistries.with(ops, block) else block()

internal fun <T : Any> tryOrThrow(action: () -> T): DataResult<T> {
    return try {
        DataResult.success(action())
    } catch (err: Exception) {
        DataResult.error { err.message ?: err.toString() }
    }
}

/**
 * Used for [Codec.kSerializer], you could extend this class to make any modifications you like.
 *
 * **Note:** It is HIGHLY recommended to just use the extension [Codec.kSerializer] instead of manually using this class.
 */
@Suppress("UNCHECKED_CAST")
open class CodecSerializer<T : Any>(private val codec: Codec<T>) : KSerializer<T> {
    @OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)
    override val descriptor: SerialDescriptor = defer {
        buildSerialDescriptor("CodecSerializer", PolymorphicKind.SEALED) {
            SerializationManager.serializers.forEach {
                element(it.name ?: it.descriptor.serialName, defer { it.descriptor })
            }
        }
    }

    override fun serialize(encoder: Encoder, value: T) {
        val ser = SerializationManager[encoder]
            ?: throw UnsupportedOperationException("${encoder::class.simpleName} is not a supported serializer type.")

        ser.operation.encode(encoder, codec as Codec<Any>, value as Any)
    }

    override fun deserialize(decoder: Decoder): T {
        val ser = SerializationManager[decoder]
            ?: throw UnsupportedOperationException("${decoder::class.simpleName} is not a supported serializer type.")

        return ser.operation.decode(decoder, codec as Codec<Any>) as T
    }
}

/** Convert any [JsonElement] from kotlinx.serialization.json into [GsonElement] from gson */
val JsonElement.toGson: GsonElement
    get() = JsonParser.parseString(this.toString())

/** Convert any [GsonElement] from gson into [JsonElement] from kotlinx.serialization.json */
val GsonElement.toKson: JsonElement
    get() = SerializationManager.json.parseToJsonElement(this.toString())

/**
 * Returns serializer for reference [Array] of type [E] with [descriptor][SerialDescriptor] of [StructureKind.LIST] kind.
 * Each element of the array is serialized with the given [elementSerializer].
 *
 * [KSerializer.descriptor] is deferred to resolve cyclic dependencies
 */
@ExperimentalSerializationApi
inline fun <reified T : Any, reified E : T> DeferredArraySerializer(elementSerializer: KSerializer<E>): KSerializer<Array<E>> =
    DeferredArraySerializer(T::class, elementSerializer)

/**
 * Returns serializer for reference [Array] of type [E] with [descriptor][SerialDescriptor] of [StructureKind.LIST] kind.
 * Each element of the array is serialized with the given [elementSerializer].
 *
 * [KSerializer.descriptor] is deferred to resolve cyclic dependencies
 */
@ExperimentalSerializationApi
fun <T : Any, E : T> DeferredArraySerializer(
    kClass: KClass<T>,
    elementSerializer: KSerializer<E>
): KSerializer<Array<E>> = object : KSerializer<Array<E>> {
    private val surrogate by lazy { ArraySerializer(kClass, elementSerializer) }

    override val descriptor: SerialDescriptor = defer { surrogate.descriptor }

    override fun deserialize(decoder: Decoder): Array<E> = surrogate.deserialize(decoder)

    override fun serialize(encoder: Encoder, value: Array<E>) = surrogate.serialize(encoder, value)
}

/**
 * Creates a serializer for [`List<T>`][List] for the given serializer of type [T].
 *
 * [KSerializer.descriptor] is deferred to resolve cyclic dependencies
 */
fun <T> DeferredListSerializer(elementSerializer: KSerializer<T>): KSerializer<List<T>> = object : KSerializer<List<T>> {
    private val surrogate by lazy { ListSerializer(elementSerializer) }

    override val descriptor: SerialDescriptor = defer { surrogate.descriptor }

    override fun deserialize(decoder: Decoder): List<T> = surrogate.deserialize(decoder)

    override fun serialize(encoder: Encoder, value: List<T>) = surrogate.serialize(encoder, value)
}

/**
 * Creates a serializer for [`Set<T>`][Set] for the given serializer of type [T].
 *
 * [KSerializer.descriptor] is deferred to resolve cyclic dependencies
 */
fun <T> DeferredSetSerializer(elementSerializer: KSerializer<T>): KSerializer<Set<T>> = object : KSerializer<Set<T>> {
    private val surrogate by lazy { SetSerializer(elementSerializer) }

    override val descriptor: SerialDescriptor = defer { surrogate.descriptor }

    override fun deserialize(decoder: Decoder): Set<T> = surrogate.deserialize(decoder)

    override fun serialize(encoder: Encoder, value: Set<T>) = surrogate.serialize(encoder, value)
}

/**
 * Creates a serializer for [`Map<K, V>`][Map] for the given serializers for
 * its ket type [K] and value type [V].
 *
 * [KSerializer.descriptor] is deferred to resolve cyclic dependencies
 */
fun <K, V> DeferredMapSerializer(
    keySerializer: KSerializer<K>,
    valueSerializer: KSerializer<V>
): KSerializer<Map<K, V>> = object : KSerializer<Map<K, V>> {
    private val surrogate by lazy { MapSerializer(keySerializer, valueSerializer) }
    override val descriptor: SerialDescriptor = defer { surrogate.descriptor }

    override fun deserialize(decoder: Decoder): Map<K, V> = surrogate.deserialize(decoder)

    override fun serialize(encoder: Encoder, value: Map<K, V>) = surrogate.serialize(encoder, value)
}
