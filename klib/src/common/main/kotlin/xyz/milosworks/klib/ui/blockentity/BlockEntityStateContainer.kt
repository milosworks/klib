package xyz.milosworks.klib.ui.blockentity

import kotlinx.serialization.KSerializer
import earth.terrarium.common_storage_lib.storage.base.UpdateManager
import xyz.milosworks.klib.serialization.NBTHolder
import xyz.milosworks.klib.serialization.Sync
import xyz.milosworks.klib.serialization.SyncedField
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.entity.BlockEntity
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1
import kotlin.reflect.full.hasAnnotation
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.safeCast
import kotlin.reflect.jvm.isAccessible

/**
 * Remembers which properties of a block entity changed, to send only those to the players. The properties
 * with [Sync] use it by themselves.
 */
class BlockEntityStateContainer(
    val blockEntity: BlockEntity,
) {
    /** The position of the block entity. */
    val pos: BlockPos get() = blockEntity.blockPos

    /** The last value of each property, by its name. */
    private val propertyValues = mutableMapOf<String, Any?>()

    /** The serializer of each property, by its name. */
    internal val propertySerializers = mutableMapOf<String, KSerializer<out Any>>()

    @Suppress("UNCHECKED_CAST")
    private fun <T> anySerializer(serializer: KSerializer<T>): KSerializer<out Any> = serializer as KSerializer<out Any>

    @Suppress("UNCHECKED_CAST")
    private fun packetSerializer(propertyName: String): KSerializer<Any> =
        propertySerializers[propertyName] as KSerializer<Any>

    /** The properties that changed and have not been sent. */
    private val dirtyProperties = mutableSetOf<String>()

    /** The server tick in which the changes were last sent, or 0 if they never were. */
    var lastSyncTick: Long = 0

    /** Whether there are changes to send. */
    val isDirty: Boolean get() = dirtyProperties.isNotEmpty()

    init {
        readProperties()
    }

    @Suppress("UNCHECKED_CAST")
    internal fun readProperties() {
        blockEntity::class.memberProperties.filter { it.hasAnnotation<Sync>() }.forEach { property ->
            property.isAccessible = true
            val field = (property as KProperty1<BlockEntity, *>).getDelegate(blockEntity) as? SyncedField ?: return@forEach

            setPropertySerializer(field.syncKey, field.syncSerializer)
            markDirty(field.syncKey, property.get(blockEntity))
        }
    }

    internal fun markDirty(propertyName: String, value: Any?) {
        propertyValues[propertyName] = value
        dirtyProperties += propertyName
    }

    @Suppress("UNCHECKED_CAST")
    internal fun acceptEdit(propertyName: String, value: BlockEntityStatePacket.SerializedValue): Boolean {
        val holder = blockEntity as? NBTHolder ?: return false
        val serializer = propertySerializers[propertyName] ?: return false
        if (propertyValues[propertyName] is UpdateManager<*>) return false

        val newValue = value.deserialize(serializer)
        holder.updateProperty(propertyName, serializer as KSerializer<Any?>, newValue)
        propertyValues[propertyName] = newValue
        return true
    }

    /**
     * Keeps the new value of a property, and marks it to be sent if it is different from the last one.
     *
     * @return Whether it was different.
     */
    fun <T> updateProperty(propertyName: String, value: T): Boolean {
        val changed = propertyValues[propertyName] != value
        if (changed) markDirty(propertyName, value)

        return changed
    }

    /** Sets the serializer of a property. If it already has one, that one stays. */
    fun <T> setPropertySerializer(propertyName: String, serializer: KSerializer<T>) {
        propertySerializers.putIfAbsent(propertyName, anySerializer(serializer))
    }

    /** Returns the last value of a property, or `null` if it has none. */
    fun getProperty(propertyName: String): Any? = propertyValues[propertyName]

    /** Returns the last value of a property, or `null` if it has none or it is not a [type]. */
    fun <T : Any> getProperty(propertyName: String, type: KClass<T>): T? =
        type.safeCast(propertyValues[propertyName])

    /**
     * Returns a packet with the properties that changed, or `null` if there are none. They still count as
     * changed until [clearDirty] is called.
     */
    fun generatePacket(serverTick: Long): BlockEntityStatePacket? {
        if (dirtyProperties.isEmpty()) return null

        val updates = dirtyProperties.associateWith { propertyName ->
            propertyValues[propertyName].toSerializedValue(packetSerializer(propertyName))
        }

        return BlockEntityStatePacket(
            pos = pos,
            updates = updates,
            timestamp = serverTick,
        )
    }

    /** Marks every change as sent. Call it after sending the packet. */
    fun clearDirty(serverTick: Long) {
        dirtyProperties.clear()
        lastSyncTick = serverTick
    }

    /** Returns the names of the properties that changed and have not been sent. */
    fun getDirtyProperties(): Set<String> = dirtyProperties.toSet()

    /** Returns a copy of the last value of each property, by its name. */
    fun getAllProperties(): Map<String, Any?> = propertyValues.toMap()

    /** Forgets the values and the changes. The serializers stay. */
    fun reset() {
        propertyValues.clear()
        dirtyProperties.clear()
        lastSyncTick = 0
    }
}
