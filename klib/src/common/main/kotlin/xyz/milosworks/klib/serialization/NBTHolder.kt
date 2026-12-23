package xyz.milosworks.klib.serialization

import dev.architectury.fluid.FluidStack
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.serializer
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import xyz.milosworks.klib.transfer.KEnergyStorage
import xyz.milosworks.klib.transfer.KFluidStorage
import xyz.milosworks.klib.transfer.KItemStorage
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty

/**
 * Properties that are saved in NBT, for block entities, items and fluids. A
 * [NBTBlockEntity][xyz.milosworks.klib.block.entity.NBTBlockEntity] already is one. For the rest, use
 * [item], [fluid] or [create]. They are saved with their name in snake case, so `burnTime` is saved as
 * `burn_time`. A property that is renamed starts over with its default.
 *
 * ### Example
 * ```kotlin
 * class MyBlockEntity(pos: BlockPos, state: BlockState) : NBTBlockEntity(MY_TYPE, pos, state) {
 *     var burnTime by intField()
 *     var label by stringField { "default" }
 *     val items by itemField(9) // 9 slots
 *     val tank by fluidField(FluidStack.bucketAmount() * 4) // 4 buckets
 *     val energy by energyField(10_000)
 * }
 * ```
 */
@Suppress("unused")
interface NBTHolder {
    /**
     * A property of any type. An enum needs an
     * [EnumNameSerializer][xyz.milosworks.klib.serialization.serializers.EnumNameSerializer]. An object
     * that is changed without assigning it again, like an [ItemStack], is not saved.
     *
     * @param default The value it has until another one is set or loaded.
     */
    fun <T> field(serializer: KSerializer<T>, default: () -> T): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, T>>

    /**
     * A list. What is added, removed or replaced in it is saved, but not what is changed with an iterator.
     * Each time the property is read it gives a new copy of the list. Don't keep it in a variable, because
     * its changes would replace the newer ones.
     */
    fun <T> listField(serializer: KSerializer<T>, default: () -> List<T>): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, MutableList<T>>>

    /**
     * A map with text keys. What is put or removed is saved, but not what is changed through `keys`,
     * `values` or `entries`. Like in [listField], each time the property is read it gives a new copy.
     */
    fun <T> mapField(
        serializer: KSerializer<T>,
        default: () -> Map<String, T>
    ): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, MutableMap<String, T>>>

    /**
     * Slots for items.
     *
     * @param size How many slots there are.
     */
    fun itemField(size: Int): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, KItemStorage>>

    /**
     * Tanks for fluids.
     *
     * @param limit How much fits in each tank. A bucket is `FluidStack.bucketAmount()`, which is not the same on
     *   every loader.
     * @param size How many tanks there are.
     */
    fun fluidField(limit: Long, size: Int = 1): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, KFluidStorage>>

    /**
     * Energy.
     *
     * @param capacity The most energy that fits.
     */
    fun energyField(capacity: Long): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, KEnergyStorage>>

    fun booleanField(default: () -> Boolean = { false }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, Boolean>> =
        field(Boolean.serializer(), default)

    fun byteField(default: () -> Byte = { 0 }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, Byte>> = field(Byte.serializer(), default)
    fun ubyteField(default: () -> UByte = { 0u }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, UByte>> = field(UByte.serializer(), default)
    fun shortField(default: () -> Short = { 0 }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, Short>> = field(Short.serializer(), default)
    fun ushortField(default: () -> UShort = { 0u }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, UShort>> =
        field(UShort.serializer(), default)

    fun intField(default: () -> Int = { 0 }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, Int>> = field(Int.serializer(), default)
    fun uintField(default: () -> UInt = { 0u }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, UInt>> = field(UInt.serializer(), default)
    fun longField(default: () -> Long = { 0 }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, Long>> = field(Long.serializer(), default)
    fun ulongField(default: () -> ULong = { 0u }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, ULong>> = field(ULong.serializer(), default)
    fun floatField(default: () -> Float = { 0.0f }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, Float>> =
        field(Float.serializer(), default)

    fun doubleField(default: () -> Double = { 0.0 }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, Double>> =
        field(Double.serializer(), default)

    fun stringField(default: () -> String = { "" }): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, String>> =
        field(String.serializer(), default)

    /** Loads the properties from [compoundTag]. The ones that are not in it keep their value. */
    fun loadFromTag(compoundTag: CompoundTag)

    /** Saves every property in [compoundTag]. */
    fun saveToTag(compoundTag: CompoundTag)

    /** Returns a tag with the properties that have [Sync], to send it to the players. */
    fun getSyncTag(): CompoundTag

    /**
     * Changes a property by its name. klib uses it on the server when a player changes a property with [Sync]
     * from a screen.
     *
     * @param propertyName The name it is saved with, in snake case.
     */
    fun <T> updateProperty(propertyName: String, serializer: KSerializer<T>, value: T)

    companion object {
        /** Returns an [NBTHolder] that is only in memory. Use [saveToTag] and [loadFromTag] to keep it somewhere. */
        fun create(): NBTHolder = NBTHolderImpl()

        /** Returns an [NBTHolder] that saves its properties in the custom data of [stack]. */
        fun item(stack: ItemStack): NBTHolder = ItemStackNBTHolderImpl(stack)

        /**
         * Reads or changes the properties of [stack] inside [block], and returns the result of [block].
         *
         * ### Example
         * ```kotlin
         * NBTHolder.item(stack) {
         *     var uses by intField()
         *     uses++
         * }
         * ```
         */
        fun <R> item(stack: ItemStack, block: NBTHolder.() -> R): R {
            return item(stack).block()
        }

        /** Returns an [NBTHolder] that saves its properties in the custom data of [stack]. */
        fun fluid(stack: FluidStack): NBTHolder = FluidStackNBTHolderImpl(stack)

        /** Reads or changes the properties of [stack] inside [block], and returns the result of [block]. */
        fun <R> fluid(stack: FluidStack, block: NBTHolder.() -> R): R {
            return fluid(stack).block()
        }
    }
}

/** [NBTHolder.field] with the serializer of [T]. */
inline fun <reified T> NBTHolder.field(noinline default: () -> T): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, T>> =
    field(SerializationManager.nbt.serializersModule.serializer<T>(), default)

/** [NBTHolder.listField] with the serializer of [T]. */
inline fun <reified T> NBTHolder.listField(noinline default: () -> List<T>): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, MutableList<T>>> =
    listField(SerializationManager.nbt.serializersModule.serializer<T>(), default)

/** [NBTHolder.mapField] with the serializer of [T]. */
inline fun <reified T> NBTHolder.mapField(noinline default: () -> Map<String, T>): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, MutableMap<String, T>>> =
    mapField(SerializationManager.nbt.serializersModule.serializer<T>(), default)
