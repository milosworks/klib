package xyz.milosworks.klib.transfer

import earth.terrarium.common_storage_lib.storage.base.UpdateManager
import earth.terrarium.common_storage_lib.storage.base.ValueStorage
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import net.benwoodworth.knbt.NbtTag
import xyz.milosworks.klib.serialization.SerializationManager
import xyz.milosworks.klib.serialization.decodeFromNbtTagRootless
import xyz.milosworks.klib.serialization.encodeToNbtTagRootless
import kotlin.math.min

/**
 * Energy that can be saved to NBT and used through Common Storage Lib.
 *
 * Usually created with [xyz.milosworks.klib.serialization.NBTHolder.energyField]. klib does not
 * register it, so other mods can't use the energy until your mod registers its block, item or entity
 * in the `EnergyApi` of Common Storage Lib.
 *
 * @param onUpdate Called after the energy changes, this is where it is saved or synced.
 */
@Serializable(with = KEnergyStorage.Serializer::class)
class KEnergyStorage(
    private val limit: Long,
    private val onUpdate: () -> Unit = {},
) : ValueStorage, UpdateManager<NbtTag> {
    /** How much energy there is. */
    var amount: Long = 0
        private set

    /** How much energy there is. */
    override fun getStoredAmount(): Long = amount

    /** The most energy that fits. */
    override fun getCapacity(): Long = limit

    override fun allowsInsertion(): Boolean = true

    override fun allowsExtraction(): Boolean = true

    /**
     * Adds energy, up to what fits.
     *
     * @param simulate With `true` nothing changes, it only tells how much fits.
     * @return How much was added.
     */
    override fun insert(amount: Long, simulate: Boolean): Long {
        val inserted = min(amount, limit - this.amount)
        if (inserted <= 0) return 0
        if (!simulate) {
            this.amount += inserted
            update()
        }
        return inserted
    }

    /**
     * Takes energy out, up to what there is.
     *
     * @param simulate With `true` nothing changes, it only tells how much can be taken out.
     * @return How much was taken out.
     */
    override fun extract(amount: Long, simulate: Boolean): Long {
        val extracted = min(amount, this.amount)
        if (extracted <= 0) return 0
        if (!simulate) {
            this.amount -= extracted
            update()
        }
        return extracted
    }

    /** Changes the energy to [amount]. If it is more than what fits, it is full, and if it is negative, it is empty. */
    fun set(amount: Long) {
        this.amount = amount.coerceIn(0, limit)
        update()
    }

    /** Saves the capacity and the energy. [readSnapshot] only loads the energy. */
    override fun createSnapshot(): NbtTag = SerializationManager.nbt.encodeToNbtTagRootless(serializer(), this)

    /** Loads the energy saved by [createSnapshot]. What doesn't fit in the capacity is lost. */
    override fun readSnapshot(snapshot: NbtTag) {
        val decoded = SerializationManager.nbt.decodeFromNbtTagRootless(serializer(), snapshot)
        this.amount = decoded.amount.coerceIn(0, limit)
    }

    override fun update() = onUpdate()

    /** Saves a [KEnergyStorage] as its capacity and its energy. */
    object Serializer : KSerializer<KEnergyStorage> {
        @Serializable
        private class Data(val capacity: Long, val amount: Long)

        override val descriptor: SerialDescriptor = SerialDescriptor("KEnergyStorage", Data.serializer().descriptor)

        override fun deserialize(decoder: Decoder): KEnergyStorage {
            val data = decoder.decodeSerializableValue(Data.serializer())
            return KEnergyStorage(data.capacity.coerceAtLeast(0)).also { it.amount = data.amount.coerceIn(0, it.limit) }
        }

        override fun serialize(encoder: Encoder, value: KEnergyStorage) =
            encoder.encodeSerializableValue(Data.serializer(), Data(value.limit, value.amount))
    }
}
