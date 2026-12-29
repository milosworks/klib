package xyz.milosworks.klib.transfer

import earth.terrarium.common_storage_lib.resources.fluid.FluidResource
import earth.terrarium.common_storage_lib.storage.base.CommonStorage
import earth.terrarium.common_storage_lib.storage.base.UpdateManager
import earth.terrarium.common_storage_lib.storage.util.TransferUtil
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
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
 * A fixed number of tanks that can be saved to NBT and used through Common Storage Lib. Usually created with
 * [xyz.milosworks.klib.serialization.NBTHolder.fluidField]. To read or change the fluid of a tank use
 * [KFluidSlot.getFluid] and [KFluidSlot.set], and call [update] after a change so it gets saved.
 *
 * @param limit How much fits in each tank.
 * @param onUpdate Called by [update], this is where the storage is saved or synced.
 */
@Serializable(with = KFluidStorage.Serializer::class)
open class KFluidStorage private constructor(
    protected val limit: Long,
    protected val slots: NonNullList<KFluidSlot>,
    protected val onUpdate: () -> Unit = {}
) : CommonStorage<FluidResource>, UpdateManager<NbtTag> {
    /** Creates a storage with [size] empty tanks. [limit] is how much fits in each one. */
    constructor(limit: Long, size: Int, onUpdate: () -> Unit = {}) : this(
        limit,
        NonNullList.createWithCapacity<KFluidSlot>(size).apply {
            for (i in 0 until size) {
                add(KFluidSlot(limit))
            }
        }, onUpdate
    )

    override fun insert(unit: FluidResource, amount: Long, simulate: Boolean): Long {
        return TransferUtil.insertSlots(this, unit, amount, simulate)
    }

    override fun extract(unit: FluidResource, amount: Long, simulate: Boolean): Long {
        return TransferUtil.extractSlots(this, unit, amount, simulate)
    }

    /** How many tanks there are. */
    override fun size(): Int = slots.size

    /** The tank at [slot]. The first one is `0`. */
    override fun get(slot: Int): KFluidSlot {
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
            this.slots[i].set(slots[i].getFluid())
        }
    }

    /** Saves a [KFluidStorage] as its limit and the list of its tanks. */
    object Serializer : KSerializer<KFluidStorage> {
        @Serializable
        private class Data(val limit: Long, val slots: List<KFluidSlot>)

        override val descriptor: SerialDescriptor = SerialDescriptor("KFluidStorage", Data.serializer().descriptor)

        override fun deserialize(decoder: Decoder): KFluidStorage {
            val data = decoder.decodeSerializableValue(Data.serializer())
            return KFluidStorage(data.limit, NonNullList.of(KFluidSlot(data.limit), *data.slots.toTypedArray()))
        }

        override fun serialize(encoder: Encoder, value: KFluidStorage) =
            encoder.encodeSerializableValue(Data.serializer(), Data(value.limit, value.slots))
    }
}
