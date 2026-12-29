package xyz.milosworks.klib.transfer

import earth.terrarium.common_storage_lib.resources.item.ItemResource
import earth.terrarium.common_storage_lib.storage.base.CommonStorage
import earth.terrarium.common_storage_lib.storage.base.UpdateManager
import earth.terrarium.common_storage_lib.storage.util.TransferUtil
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import net.benwoodworth.knbt.NbtTag
import net.minecraft.core.NonNullList
import xyz.milosworks.klib.serialization.SerializationManager
import xyz.milosworks.klib.serialization.decodeFromNbtTagRootless
import xyz.milosworks.klib.serialization.encodeToNbtTagRootless
import kotlin.math.min

/**
 * A fixed number of item slots that can be saved to NBT and used through Common Storage Lib. Usually
 * created with [xyz.milosworks.klib.serialization.NBTHolder.itemField]. To read or change the item of a
 * slot use [KItemSlot.getItem] and [KItemSlot.set], and call [update] after a change so it gets saved.
 *
 * @param onUpdate Called by [update], this is where the storage is saved or synced.
 */
@Serializable(with = KItemStorage.Serializer::class)
open class KItemStorage private constructor(
    protected var slots: NonNullList<KItemSlot>,
    protected val onUpdate: () -> Unit = {}
) : CommonStorage<ItemResource>, UpdateManager<NbtTag> {
    /** Creates a storage with [size] empty slots. */
    constructor(size: Int, onUpdate: () -> Unit = {}) : this(
        NonNullList.createWithCapacity<KItemSlot>(size).apply {
            for (i in 0 until size) {
                add(KItemSlot())
            }
        }, onUpdate
    )

    override fun insert(unit: ItemResource, amount: Long, simulate: Boolean): Long {
        return TransferUtil.insertSlots(this, unit, amount, simulate)
    }

    override fun extract(unit: ItemResource, amount: Long, simulate: Boolean): Long {
        return TransferUtil.extractSlots(this, unit, amount, simulate)
    }

    /** How many slots there are. */
    override fun size(): Int = slots.size

    /** The slot at [slot]. The first one is `0`. */
    override fun get(slot: Int): KItemSlot {
        return slots[slot]
    }

    override fun createSnapshot(): NbtTag {
        return SerializationManager.nbt.encodeToNbtTagRootless(serializer(), this)
    }

    override fun update() {
        onUpdate()
    }

    override fun readSnapshot(snapshot: NbtTag) {
        val slots = SerializationManager.nbt.decodeFromNbtTagRootless(serializer(), snapshot).slots
        for (i in 0 until min(this.slots.size, slots.size)) {
            this.slots[i].set(slots[i].getItem())
        }
    }

    /** Saves a [KItemStorage] as the list of its slots. */
    object Serializer : KSerializer<KItemStorage> {
        private val surrogate = ListSerializer(KItemSlot.serializer())
        override val descriptor: SerialDescriptor = surrogate.descriptor

        override fun deserialize(decoder: Decoder): KItemStorage {
            return KItemStorage(NonNullList.of(KItemSlot(), *surrogate.deserialize(decoder).toTypedArray()))
        }

        override fun serialize(encoder: Encoder, value: KItemStorage) {
            surrogate.serialize(encoder, value.slots)
        }
    }
}
