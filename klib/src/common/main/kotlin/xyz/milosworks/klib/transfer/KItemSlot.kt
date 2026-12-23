package xyz.milosworks.klib.transfer

import earth.terrarium.common_storage_lib.resources.ResourceStack
import earth.terrarium.common_storage_lib.resources.item.ItemResource
import earth.terrarium.common_storage_lib.storage.base.StorageSlot
import earth.terrarium.common_storage_lib.storage.base.UpdateManager
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.nullable
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import net.benwoodworth.knbt.NbtTag
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import xyz.milosworks.klib.serialization.SerializationManager
import xyz.milosworks.klib.serialization.decodeFromNbtTagRootless
import xyz.milosworks.klib.serialization.encodeToNbtTagRootless
import xyz.milosworks.klib.serialization.kSerializer
import kotlin.math.min

/**
 * A slot for one stack of items. The ones in a [KItemStorage] don't save their changes, call
 * [KItemStorage.update] for that.
 *
 * @param onUpdate Called by [update], this is where the slot is saved or synced.
 */
@Serializable(with = KItemSlot.Serializer::class)
class KItemSlot(private val onUpdate: () -> Unit = {}) : StorageSlot<ItemResource>, UpdateManager<NbtTag> {
    private var resource: ItemResource = ItemResource.BLANK
    private var amount: Long = 0
    private var stack: ItemStack
        get() {
            if (resource.isBlank)
                return ItemStack.EMPTY
            return resource.toStack(amount.toInt())
        }
        set(value) {
            resource = ItemResource.of(value)
            amount = value.count.toLong()
        }

    private var resourceStack: ResourceStack<ItemResource>
        get() {
            return ResourceStack(resource, amount)
        }
        set(value) {
            resource = value.resource()
            amount = value.amount()
        }

    constructor(stack: ItemStack = ItemStack.EMPTY, onUpdate: () -> Unit = {}) : this(onUpdate) {
        this.stack = stack
    }

    constructor(resourceStack: ResourceStack<ItemResource>, onUpdate: () -> Unit = {}) : this(onUpdate) {
        this.resourceStack = resourceStack
    }

    /** The stack in the slot. It is a copy, to change the slot use [set]. */
    fun getItem(): ItemStack = stack

    /** Replaces the stack in the slot. */
    fun set(value: ItemStack) {
        stack = value
    }

    /** Takes up to [amount] items out of the slot and returns them. */
    fun remove(amount: Int): ItemStack {
        return if (!stack.isEmpty && amount > 0) stack.let {
            val ret = it.split(amount)
            stack = it
            ret
        } else ItemStack.EMPTY
    }

    /**
     * The most items that fit in the slot, which depends on the item it has. If it is empty, it is
     * [Item.ABSOLUTE_MAX_STACK_SIZE].
     */
    fun getMaxStackSize(): Int = getLimit(resource).toInt()

    override fun insert(unit: ItemResource, amount: Long, simulate: Boolean): Long {
        if (!isResourceValid(unit)) return 0
        if (this.resource.isBlank) {
            val inserted =
                min(amount.toDouble(), unit.cachedStack.maxStackSize.toDouble()).toLong()
            if (!simulate) {
                this.resource = unit
                this.amount = inserted
            }
            return inserted
        } else if (this.resource.test(unit.toStack())) {
            val inserted =
                min(amount, (getLimit(resource) - this.amount).coerceAtLeast(0))
            if (!simulate) {
                this.amount += inserted
            }
            return inserted
        }
        return 0
    }

    override fun extract(unit: ItemResource, amount: Long, simulate: Boolean): Long {
        if (this.resource.test(unit.toStack())) {
            val extracted = min(amount.toDouble(), this.amount.toDouble()).toLong()
            if (!simulate) {
                this.amount -= extracted
                if (this.amount == 0L) {
                    this.resource = ItemResource.BLANK
                }
            }
            return extracted
        }
        return 0
    }

    override fun getLimit(resource: ItemResource): Long =
        if (resource.isBlank) Item.ABSOLUTE_MAX_STACK_SIZE.toLong()
        else resource.cachedStack.maxStackSize.toLong()

    override fun isResourceValid(unit: ItemResource): Boolean = true

    override fun getResource(): ItemResource = resource

    override fun getAmount(): Long = amount

    override fun createSnapshot(): NbtTag {
        return SerializationManager.nbt.encodeToNbtTagRootless(serializer(), this)
    }

    override fun update() {
        onUpdate()
    }

    override fun readSnapshot(snapshot: NbtTag) {
        this.stack = SerializationManager.nbt.decodeFromNbtTagRootless(serializer(), snapshot).stack
    }

    /** Saves a [KItemSlot] as its item and how many there are. An empty one is saved as 0 of air. */
    object Serializer : KSerializer<KItemSlot> {
        private val surrogate = ResourceStack.ITEM_CODEC.kSerializer
        override val descriptor: SerialDescriptor = surrogate.descriptor.nullable
        override fun deserialize(decoder: Decoder): KItemSlot {
            return KItemSlot(surrogate.deserialize(decoder))
        }

        override fun serialize(encoder: Encoder, value: KItemSlot) {
            surrogate.serialize(encoder, value.resourceStack)
        }
    }
}
