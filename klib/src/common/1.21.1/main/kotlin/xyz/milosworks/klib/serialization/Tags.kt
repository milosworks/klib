package xyz.milosworks.klib.serialization

import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.NumericTag
import net.minecraft.nbt.StringTag
import net.minecraft.nbt.Tag

internal fun NumericTag.byteValue(): Byte = asByte
internal fun NumericTag.shortValue(): Short = asShort
internal fun NumericTag.intValue(): Int = asInt
internal fun NumericTag.longValue(): Long = asLong
internal fun NumericTag.floatValue(): Float = asFloat
internal fun NumericTag.doubleValue(): Double = asDouble
internal fun NumericTag.box(): Number = asNumber

internal fun StringTag.value(): String = asString

internal fun ListTag.addAndUnwrap(tag: Tag) {
    add(tag)
}

internal fun CompoundTag.keySet(): Set<String> = allKeys
