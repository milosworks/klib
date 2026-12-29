package xyz.milosworks.klib.serialization

import xyz.milosworks.klib.util.toSnakeCase
import xyz.milosworks.klib.transfer.KEnergyStorage
import xyz.milosworks.klib.transfer.KFluidStorage
import xyz.milosworks.klib.transfer.KItemStorage
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import net.benwoodworth.knbt.NbtTag
import xyz.milosworks.klib.ui.blockentity.BlockEntityStateManager
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.level.block.entity.BlockEntity
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * The [NBTHolder] that [NBTHolder.create] returns. A
 * [NBTBlockEntity][xyz.milosworks.klib.block.entity.NBTBlockEntity] uses it too. In a [BlockEntity],
 * changing a property marks it to be saved, and sends it to the players if it has [Sync].
 */
class NBTHolderImpl : NBTHolder {
    private val data: MutableMap<String, NbtTag> = mutableMapOf()
    private val decoded: MutableMap<String, Any?> = mutableMapOf()
    private val itemStorage: MutableMap<String, KItemStorage> = mutableMapOf()
    private val fluidStorage: MutableMap<String, KFluidStorage> = mutableMapOf()
    private val energyStorage: MutableMap<String, KEnergyStorage> = mutableMapOf()
    private val sync: MutableSet<String> = mutableSetOf()

    override fun <T> field(
        serializer: KSerializer<T>,
        default: () -> T
    ): PropertyDelegateProvider<Any?, ReadWriteProperty<Any?, T>> = PropertyDelegateProvider { owner, property ->
        val key = declare(owner, property, serializer, default)

        object : ReadWriteProperty<Any?, T>, SyncedField {
            override val synced = key in sync
            override val syncKey = key
            override val syncSerializer = serializer

            override fun syncValue(owner: Any?) = read(key, serializer, default)

            override fun getValue(thisRef: Any?, property: KProperty<*>): T = read(key, serializer, default)

            override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) = write(thisRef, key, serializer, value)
        }
    }

    override fun <T> listField(
        serializer: KSerializer<T>,
        default: () -> List<T>
    ): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, MutableList<T>>> = PropertyDelegateProvider { owner, property ->
        val listSerializer = ListSerializer(serializer)
        val key = declare(owner, property, listSerializer, default)

        SyncedReadOnlyProperty(key in sync, key, listSerializer) { thisRef ->
            ObservableList(read(key, listSerializer, default).toMutableList()) {
                write(thisRef, key, listSerializer, it.toList())
            }
        }
    }

    override fun <T> mapField(
        serializer: KSerializer<T>,
        default: () -> Map<String, T>
    ): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, MutableMap<String, T>>> = PropertyDelegateProvider { owner, property ->
        val mapSerializer = MapSerializer(String.serializer(), serializer)
        val key = declare(owner, property, mapSerializer, default)

        SyncedReadOnlyProperty(key in sync, key, mapSerializer) { thisRef ->
            ObservableMap(read(key, mapSerializer, default).toMutableMap()) {
                write(thisRef, key, mapSerializer, it.toMap())
            }
        }
    }

    private fun <T> declare(owner: Any?, property: KProperty<*>, serializer: KSerializer<T>, default: () -> T): String {
        val key = property.name.toSnakeCase()

        if (property.isSynced(owner)) sync += key
        if (key !in data) write(owner, key, serializer, default())

        return key
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> read(key: String, serializer: KSerializer<T>, default: () -> T): T {
        if (key !in decoded) {
            decoded[key] = runCatching {
                SerializationManager.nbt.decodeFromNbtTagRootless(serializer, data.getValue(key))
            }.getOrElse {
                default().also { data[key] = SerializationManager.nbt.encodeToNbtTagRootless(serializer, it) }
            }
        }

        return decoded[key] as T
    }

    private fun <T> write(owner: Any?, key: String, serializer: KSerializer<T>, value: T) {
        val tag = SerializationManager.nbt.encodeToNbtTagRootless(serializer, value)
        val changed = data.put(key, tag) != tag
        decoded -= key

        onChanged(owner, key, value, changed)
    }

    private fun onChanged(owner: Any?, key: String, value: Any?, changed: Boolean = true) {
        if (owner !is BlockEntity) return
        if (changed && key in sync) BlockEntityStateManager.getContainer(owner)?.markDirty(key, value)
        owner.setChanged()
    }

    private fun <S : Any> storageField(
        storages: MutableMap<String, S>,
        serializer: KSerializer<S>,
        create: (onUpdate: () -> Unit) -> S
    ): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, S>> = PropertyDelegateProvider { owner, property ->
        val key = property.name.toSnakeCase()
        if (property.isSynced(owner)) sync += key

        val storage = create { onChanged(owner, key, storages[key]) }
        storages[key] = storage
        SyncedReadOnlyProperty(key in sync, key, serializer) { storage }
    }

    override fun itemField(size: Int): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, KItemStorage>> =
        storageField(itemStorage, KItemStorage.serializer()) { KItemStorage(size, it) }

    override fun fluidField(limit: Long, size: Int): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, KFluidStorage>> =
        storageField(fluidStorage, KFluidStorage.serializer()) { KFluidStorage(limit, size, it) }

    override fun energyField(capacity: Long): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, KEnergyStorage>> =
        storageField(energyStorage, KEnergyStorage.serializer()) { KEnergyStorage(capacity, it) }

    override fun loadFromTag(compoundTag: CompoundTag) {
        decoded.clear()
        forEachTag(compoundTag) { (key, value) ->
            data[key] = value
        }
        itemStorage.forEach { (key, value) ->
            value.readSnapshot(data.getOrPut(key) {
                value.createSnapshot()
            })
        }
        fluidStorage.forEach { (key, value) ->
            value.readSnapshot(data.getOrPut(key) {
                value.createSnapshot()
            })
        }
        energyStorage.forEach { (key, value) ->
            value.readSnapshot(data.getOrPut(key) {
                value.createSnapshot()
            })
        }
    }

    override fun saveToTag(compoundTag: CompoundTag) {
        snapshotStorages()
        mergeToCompoundTag(compoundTag) {
            data.forEach { (key, value) ->
                put(key, value)
            }
        }
    }

    override fun getSyncTag(): CompoundTag {
        snapshotStorages()
        return buildCompoundTag {
            data.filter { (key, _) -> key in sync }
                .forEach { (key, value) ->
                    put(key, value)
                }
        }
    }

    private fun snapshotStorages() {
        itemStorage.forEach { (key, value) ->
            data[key] = value.createSnapshot()
        }
        fluidStorage.forEach { (key, value) ->
            data[key] = value.createSnapshot()
        }
        energyStorage.forEach { (key, value) ->
            data[key] = value.createSnapshot()
        }
    }

    override fun <T> updateProperty(propertyName: String, serializer: KSerializer<T>, value: T) {
        this.data[propertyName] = SerializationManager.nbt.encodeToNbtTagRootless(serializer, value)
        decoded -= propertyName
    }
}

private class SyncedReadOnlyProperty<T>(
    override val synced: Boolean,
    override val syncKey: String,
    override val syncSerializer: KSerializer<*>,
    private val read: (thisRef: Any?) -> T
) : ReadOnlyProperty<Any?, T>, SyncedField {
    override fun getValue(thisRef: Any?, property: KProperty<*>): T = read(thisRef)

    override fun syncValue(owner: Any?): Any? = read(owner)
}
