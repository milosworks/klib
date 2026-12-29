package xyz.milosworks.klib.transfer

import dev.architectury.fluid.FluidStack
import earth.terrarium.common_storage_lib.resources.ResourceStack
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource
import earth.terrarium.common_storage_lib.storage.base.StorageSlot
import earth.terrarium.common_storage_lib.storage.base.UpdateManager
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import net.benwoodworth.knbt.NbtTag
import xyz.milosworks.klib.serialization.SerializationManager
import xyz.milosworks.klib.serialization.decodeFromNbtTagRootless
import xyz.milosworks.klib.serialization.encodeToNbtTagRootless
import xyz.milosworks.klib.serialization.kSerializer
import kotlin.math.min

/**
 * A tank for one fluid. The ones in a [KFluidStorage] don't save their changes, call [KFluidStorage.update] for
 * that.
 *
 * @param limit How much fits. A bucket is `FluidStack.bucketAmount()`, which is not the same on every loader.
 * @param onUpdate Called by [update], this is where the tank is saved or synced.
 */
@Serializable(with = KFluidSlot.Serializer::class)
class KFluidSlot(private val limit: Long, private val onUpdate: () -> Unit = {}) : StorageSlot<FluidResource>, UpdateManager<NbtTag> {
    private var resource: FluidResource = FluidResource.BLANK
    private var amount: Long = 0
    private var stack: FluidStack
        get() {
            if (resource.isBlank)
                return FluidStack.empty()
            return FluidStack.create(resource.type, amount, resource.dataPatch)
        }
        set(value) {
            resource = FluidResource.of(value.fluid, value.components.asPatch())
            amount = value.amount
        }

    private var resourceStack: ResourceStack<FluidResource>
        get() {
            return ResourceStack(resource, amount)
        }
        set(value) {
            resource = value.resource()
            amount = value.amount()
        }

    constructor(limit: Long, stack: FluidStack = FluidStack.empty(), onUpdate: () -> Unit = {}) : this(limit, onUpdate) {
        this.stack = stack
    }

    constructor(limit: Long, resourceStack: ResourceStack<FluidResource>, onUpdate: () -> Unit = {}) : this(limit, onUpdate) {
        this.resourceStack = resourceStack
    }

    /** The fluid in the tank and how much there is. It is a copy, to change the tank use [set]. */
    fun getFluid(): FluidStack = stack

    /** Replaces the fluid in the tank. */
    fun set(value: FluidStack) {
        stack = value
    }

    override fun insert(unit: FluidResource, amount: Long, simulate: Boolean): Long {
        if (!isResourceValid(unit)) return 0
        if (this.resource.isBlank()) {
            val inserted = min(amount, limit)
            if (!simulate) {
                this.resource = unit
                this.amount = inserted
            }
            return inserted
        } else if (this.resource == unit) {
            val inserted = min(amount, (limit - this.amount).coerceAtLeast(0))
            if (!simulate) {
                this.amount += inserted
            }
            return inserted
        }
        return 0
    }

    override fun extract(unit: FluidResource, amount: Long, simulate: Boolean): Long {
        if (this.resource == unit) {
            val extracted = min(amount, this.amount)
            if (!simulate) {
                this.amount -= extracted
                if (this.amount == 0L) {
                    this.resource = FluidResource.BLANK
                }
            }
            return extracted
        }
        return 0
    }

    override fun getLimit(resource: FluidResource): Long = limit

    override fun isResourceValid(unit: FluidResource): Boolean = true

    override fun getResource(): FluidResource = resource

    override fun getAmount(): Long = amount

    override fun createSnapshot(): NbtTag {
        return SerializationManager.nbt.encodeToNbtTagRootless(serializer(), this)
    }

    override fun update() {
        onUpdate()
    }

    override fun readSnapshot(snapshot: NbtTag) {
        this.resourceStack = SerializationManager.nbt.decodeFromNbtTagRootless(serializer(), snapshot).resourceStack
    }

    /** Saves a [KFluidSlot] as its limit, its fluid and how much there is. */
    object Serializer : KSerializer<KFluidSlot> {
        private object StackSerializer : KSerializer<ResourceStack<FluidResource>> by ResourceStack.FLUID_CODEC.kSerializer

        @Serializable
        private class Data(val limit: Long, @Serializable(with = StackSerializer::class) val stack: ResourceStack<FluidResource>)

        override val descriptor: SerialDescriptor = SerialDescriptor("KFluidSlot", Data.serializer().descriptor)

        override fun deserialize(decoder: Decoder): KFluidSlot {
            val data = decoder.decodeSerializableValue(Data.serializer())
            return KFluidSlot(data.limit, data.stack)
        }

        override fun serialize(encoder: Encoder, value: KFluidSlot) =
            encoder.encodeSerializableValue(Data.serializer(), Data(value.limit, value.resourceStack))
    }
}
