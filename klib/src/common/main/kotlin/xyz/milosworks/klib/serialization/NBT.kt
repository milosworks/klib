package xyz.milosworks.klib.serialization

import xyz.milosworks.klib.KLib
import xyz.milosworks.klib.util.toMutableEntry
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.internal.AbstractPolymorphicSerializer
import kotlinx.serialization.serializer
import net.benwoodworth.knbt.*
import net.minecraft.core.component.DataComponentPatch
import net.minecraft.nbt.*
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlin.experimental.ExperimentalTypeInference
import kotlin.jvm.optionals.getOrNull

/** Like [Nbt.encodeToNbtTag], but without the extra compound with the name of the class around the value. */
@OptIn(ExperimentalSerializationApi::class, InternalSerializationApi::class)
fun <T> Nbt.encodeToNbtTagRootless(serializer: SerializationStrategy<T>, value: T): NbtTag {
    return if (serializer.descriptor.kind == StructureKind.CLASS ||
        serializer is AbstractPolymorphicSerializer
    )
        encodeToNbtTag(serializer, value).nbtCompound[serializer.descriptor.serialName]!!
    else
        encodeToNbtTag(serializer, value)
}

/** The opposite of [encodeToNbtTagRootless]. */
@OptIn(ExperimentalSerializationApi::class, InternalSerializationApi::class)
fun <T> Nbt.decodeFromNbtTagRootless(deserializer: DeserializationStrategy<T>, tag: NbtTag): T {
    return if (deserializer.descriptor.kind == StructureKind.CLASS ||
        deserializer is AbstractPolymorphicSerializer
    )
        decodeFromNbtTag(deserializer, buildNbtCompound {
            put(deserializer.descriptor.serialName, tag)
        })
    else
        decodeFromNbtTag(deserializer, tag)
}

/** [encodeToNbtTagRootless] with the serializer of [T]. */
@OptIn(ExperimentalSerializationApi::class, InternalSerializationApi::class)
inline fun <reified T> Nbt.encodeToNbtTagRootless(value: T): NbtTag =
    encodeToNbtTagRootless(serializersModule.serializer(), value)

/** [decodeFromNbtTagRootless] with the serializer of [T]. */
@OptIn(ExperimentalSerializationApi::class, InternalSerializationApi::class)
inline fun <reified T> Nbt.decodeFromNbtTagRootless(tag: NbtTag): T =
    decodeFromNbtTagRootless(serializersModule.serializer(), tag)


/** Makes a [ListTag] with the builder of knbt. */
@OptIn(ExperimentalTypeInference::class, ExperimentalContracts::class)
inline fun <T : NbtTag> buildListTag(
    @BuilderInference builderAction: NbtListBuilder<T>.() -> Unit,
): ListTag {
    contract { callsInPlace(builderAction, InvocationKind.EXACTLY_ONCE) }
    return buildNbtList(builderAction).toMinecraft
}

/**
 * Makes a [CompoundTag] with the builder of knbt.
 *
 * ### Example
 * ```kotlin
 * val tag = buildCompoundTag {
 *     put("energy", 100)
 *     put("label", "Encoder")
 * }
 * ```
 */
@OptIn(ExperimentalContracts::class)
inline fun buildCompoundTag(builderAction: NbtCompoundBuilder.() -> Unit): CompoundTag {
    contract { callsInPlace(builderAction, InvocationKind.EXACTLY_ONCE) }
    return buildNbtCompound(builderAction).toMinecraft
}

/** Puts what [builderAction] adds into [compoundTag], replacing the keys it already has. */
@OptIn(ExperimentalContracts::class)
inline fun mergeToCompoundTag(compoundTag: CompoundTag, builderAction: NbtCompoundBuilder.() -> Unit) {
    contract { callsInPlace(builderAction, InvocationKind.EXACTLY_ONCE) }
    buildNbtCompound(builderAction).forEach { (key, value) ->
        compoundTag.put(key, value.toMinecraft)
    }
}

/** Calls [action] with each element of [listTag], as a knbt tag. */
@OptIn(ExperimentalContracts::class)
inline fun forEachTag(listTag: ListTag, action: (NbtTag) -> Unit) {
    contract { callsInPlace(action, InvocationKind.UNKNOWN) }
    listTag.fromMinecraft?.forEach { value ->
        action(value)
    }
}

/** Calls [action] with each key of [compoundTag] and its value, as a knbt tag. */
@OptIn(ExperimentalContracts::class)
inline fun forEachTag(compoundTag: CompoundTag, action: (Map.Entry<String, NbtTag>) -> Unit) {
    contract { callsInPlace(action, InvocationKind.UNKNOWN) }
    compoundTag.fromMinecraft.forEach { (key, value) ->
        action((key to value).toMutableEntry())
    }
}

/**
 * Saves [value] under [key]. If it can't be saved, it logs why and leaves the tag as it was. See
 * [KSerializer.codec] for what a class needs to be saved in NBT.
 */
fun <T : Any> CompoundTag.store(key: String, serializer: KSerializer<T>, value: T) {
    serializer.codec.encodeStart(NbtOps.INSTANCE, value)
        .resultOrPartial { KLib.LOGGER.error("Failed to save {} as {}: {}", key, serializer.descriptor.serialName, it) }
        .ifPresent { put(key, it) }
}

/**
 * Reads what [store] saved under [key], or returns `null` if there is nothing. If it can't be read, it logs
 * why and also returns `null`.
 */
fun <T : Any> CompoundTag.read(key: String, serializer: KSerializer<T>): T? {
    val stored = get(key) ?: return null

    return serializer.codec.parse(NbtOps.INSTANCE, stored)
        .resultOrPartial { KLib.LOGGER.error("Failed to load {} as {}: {}", key, serializer.descriptor.serialName, it) }
        .getOrNull()
}

/** Makes a [DataComponentPatch] with its builder. */
@OptIn(ExperimentalContracts::class)
inline fun buildComponentPatch(builderAction: DataComponentPatch.Builder.() -> Unit): DataComponentPatch {
    contract { callsInPlace(builderAction, InvocationKind.EXACTLY_ONCE) }
    return DataComponentPatch.builder().apply(builderAction).build()
}

/** Converts a knbt tag to the equivalent Minecraft [Tag] (a `null` receiver becomes [EndTag]). */
val NbtTag?.toMinecraft: Tag
    get() = when (this) {
        null -> EndTag.INSTANCE
        is NbtByte -> ByteTag.valueOf(value)
        is NbtByteArray -> ByteArrayTag(toByteArray())
        is NbtCompound -> toMinecraft
        is NbtDouble -> DoubleTag.valueOf(value)
        is NbtFloat -> FloatTag.valueOf(value)
        is NbtInt -> IntTag.valueOf(value)
        is NbtIntArray -> IntArrayTag(toIntArray())
        is NbtList<*> -> toMinecraft
        is NbtLong -> LongTag.valueOf(value)
        is NbtLongArray -> LongArrayTag(toLongArray())
        is NbtShort -> ShortTag.valueOf(value)
        is NbtString -> StringTag.valueOf(value)
    }

/** Converts a knbt [NbtCompound] to the equivalent Minecraft [CompoundTag]. */
val NbtCompound.toMinecraft: CompoundTag
    get() = CompoundTag().apply {
        mapValues { it.value.toMinecraft }.forEach { (key, value) ->
            put(key, value)
        }
    }

/** Converts a knbt [NbtList] to the equivalent Minecraft [ListTag]. */
val NbtList<*>.toMinecraft: ListTag
    get() = ListTag().apply {
        this@toMinecraft.map {
            it.toMinecraft
        }.forEach {
            addAndUnwrap(it)
        }
    }

/** Converts a Minecraft [Tag] to the equivalent knbt tag, or `null` for an [EndTag]. */
val Tag.fromMinecraft: NbtTag?
    get() = when (id.toInt()) {
        0 -> null
        1 -> NbtByte((this as NumericTag).byteValue())
        2 -> NbtShort((this as NumericTag).shortValue())
        3 -> NbtInt((this as NumericTag).intValue())
        4 -> NbtLong((this as NumericTag).longValue())
        5 -> NbtFloat((this as NumericTag).floatValue())
        6 -> NbtDouble((this as NumericTag).doubleValue())
        7 -> NbtByteArray((this as ByteArrayTag).asByteArray)
        8 -> NbtString((this as StringTag).value())
        9 -> (this as ListTag).fromMinecraft
        10 -> (this as CompoundTag).fromMinecraft
        11 -> NbtIntArray((this as IntArrayTag).asIntArray)
        12 -> NbtLongArray((this as LongArrayTag).asLongArray)
        else -> throw IllegalStateException("Unknown tag type: $this")
    }

/** Converts a Minecraft [CompoundTag] to the equivalent knbt [NbtCompound]. */
val CompoundTag.fromMinecraft: NbtCompound
    get() = buildNbtCompound {
        this@fromMinecraft.keySet().associateWith {
            this@fromMinecraft[it]?.fromMinecraft
        }.forEach { (key, value) ->
            if (value != null)
                put(key, value)
        }
    }

/**
 * Converts a Minecraft [ListTag] to the equivalent knbt [NbtList]. A knbt list only has one type of tag, so if this one
 * has several, each one goes inside a compound, like the game does when it saves them.
 */
val ListTag.fromMinecraft: NbtList<*>
    get() = when (elementType()) {
        0 -> buildNbtList<NbtByte> {}
        1 -> buildNbtList { forEach { add(it.fromMinecraft as NbtByte) } }
        2 -> buildNbtList { forEach { add(it.fromMinecraft as NbtShort) } }
        3 -> buildNbtList { forEach { add(it.fromMinecraft as NbtInt) } }
        4 -> buildNbtList { forEach { add(it.fromMinecraft as NbtLong) } }
        5 -> buildNbtList { forEach { add(it.fromMinecraft as NbtFloat) } }
        6 -> buildNbtList { forEach { add(it.fromMinecraft as NbtDouble) } }
        7 -> buildNbtList { forEach { add(it.fromMinecraft as NbtByteArray) } }
        8 -> buildNbtList { forEach { add(it.fromMinecraft as NbtString) } }
        9 -> buildNbtList<NbtList<*>> { forEach { add(it.fromMinecraft as NbtList<*>) } }
        10 -> buildNbtList { forEach { add(it.asCompoundElement()) } }
        11 -> buildNbtList { forEach { add(it.fromMinecraft as NbtIntArray) } }
        12 -> buildNbtList { forEach { add(it.fromMinecraft as NbtLongArray) } }
        else -> throw IllegalStateException("Unknown tag type: $this")
    }

private fun ListTag.elementType(): Int {
    val types = mapTo(mutableSetOf()) { it.id.toInt() }
    return if (types.size > 1) 10 else types.firstOrNull() ?: 0
}

private fun Tag.asCompoundElement(): NbtCompound = when (val tag = fromMinecraft) {
    is NbtCompound -> tag
    else -> buildNbtCompound { put("", tag!!) }
}
