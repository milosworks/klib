package xyz.milosworks.klib.ui.base

import earth.terrarium.common_storage_lib.item.impl.vanilla.AbstractVanillaContainer
import earth.terrarium.common_storage_lib.resources.item.ItemResource
import earth.terrarium.common_storage_lib.storage.base.CommonStorage
import xyz.milosworks.klib.ui.blockentity.BlockEntityStateManager
import xyz.milosworks.klib.ui.blockentity.ComposeBlockEntityState
import xyz.milosworks.klib.ui.layout.primitive.IntRect
import xyz.milosworks.klib.networking.KNetworkChannel
import xyz.milosworks.klib.transfer.KItemMenuSlot
import xyz.milosworks.klib.transfer.KItemStorage
import xyz.milosworks.klib.transfer.VanillaMenuSlot
import xyz.milosworks.klib.ui.composables.data.SlotData
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.Container
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ClickType
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import java.util.function.Predicate

/**
 * The menu of a [ComposeContainerScreen]. It has no slots until the screen is laid out and tells the client
 * and the server where they go. After that they only move, unless a new group appears.
 *
 * ### Example
 * ```kotlin
 * class MyMenu(id: Int, inventory: Inventory, tile: MyTile) :
 *     ComposeContainerMenu<MyTile, MyMenu>(MY_MENU_TYPE, id, inventory, tile) {
 *
 *     override fun registerSlotHandlers() {
 *         handler("inventory", tile.items)   // same id as in Slots()
 *     }
 * }
 * ```
 *
 * @param SELF The class that extends this one.
 * @param tile The block entity the menu belongs to.
 */
abstract class ComposeContainerMenu<T : BlockEntity, SELF : ComposeContainerMenu<T, SELF>>(
    type: MenuType<SELF>,
    id: Int,
    protected val playerInventory: Inventory,
    protected val tile: T,
) : AbstractContainerMenu(type, id) {

    /** Where the slot groups are and their size. The screen fills it in on the client and sends it to the server. */
    var slotData: SlotData = SlotData()
        private set

    /** Whether the slots already have a position. */
    var ready: Boolean = false
        private set

    /** The layer of each slot, by its index. */
    private var slotLayerDepthByIndex: IntArray = IntArray(0)
    private var slotClipBoundsByIndex: Array<IntRect?> = emptyArray()
    private var slotGroupEnabledByIndex: BooleanArray = BooleanArray(0)

    /** The groups that have been on the screen, in order. They are never removed. See [applySlotData]. */
    private var registeredGroupIds: List<String> = emptyList()

    val blockEntityState: ComposeBlockEntityState = ComposeBlockEntityState(tile.blockPos)

    /** The `leftPos` of the screen. Vanilla draws the slots relative to it. */
    var screenLeftPos: Int = 0

    /** The `topPos` of the screen. Vanilla draws the slots relative to it. */
    var screenTopPos: Int = 0

    /** The storage of each group, by its id. */
    private val slotHandlers: MutableMap<String, CommonStorage<ItemResource>> = mutableMapOf()
    private val slotFilters: MutableMap<String, Predicate<ItemStack>> = mutableMapOf()

    protected val player: Player = playerInventory.player
    protected val level: Level = player.level()

    init {
        if (!level.isClientSide) {
            BlockEntityStateManager.addTrackedPlayer(tile, player as ServerPlayer)
        }
    }

    /**
     * Call [handler] here for each slot group of the menu. It runs again every time a new group appears on
     * the screen.
     */
    protected abstract fun registerSlotHandlers()

    /**
     * Sets where the items of a group of slots are.
     *
     * @param group The id of the group, the same one passed to `Slots` in the screen.
     * @param storage A [KItemStorage] or an [AbstractVanillaContainer]. With any other one the group has no slots.
     * @param filter Which items can be put in the slots.
     */
    protected fun handler(group: String, storage: CommonStorage<ItemResource>, filter: Predicate<ItemStack> = Predicate { true }) {
        slotHandlers[group] = storage
        slotFilters[group] = filter
    }

    /** Puts the slots where [data] says, and tells the server. The screen already calls it. */
    fun updateSlotData(data: SlotData) {
        slotData = data
        applySlotData()
        broadcastFullState()
        KNetworkChannel.toServer(data)
    }

    fun slotLayerDepth(slotIndex: Int): Int = slotLayerDepthByIndex.getOrElse(slotIndex) { 0 }
    fun slotClipBounds(slotIndex: Int): IntRect? = slotClipBoundsByIndex.getOrNull(slotIndex)

    /**
     * Whether a slot can be seen. If not, it is not drawn and it can't be clicked. A slot is hidden when its group
     * is no longer on the screen, or when it is scrolled out of its
     * [Scrollable][xyz.milosworks.klib.ui.composables.containers.Scrollable].
     */
    fun isSlotVisible(slotIndex: Int): Boolean {
        if (!slotGroupEnabledByIndex.getOrElse(slotIndex) { true }) return false
        val clip = slotClipBoundsByIndex.getOrNull(slotIndex) ?: return true
        val slot = slots.getOrNull(slotIndex) ?: return true
        val absX = screenLeftPos + slot.x
        val absY = screenTopPos + slot.y
        return absX + 16 > clip.minX && absX < clip.maxX && absY + 16 > clip.minY && absY < clip.maxY
    }

    /** Moves the slots again. Call it after changing [screenLeftPos] or [screenTopPos]. */
    fun refreshSlotPositions() {
        if (slots.isEmpty()) return
        repositionSlots()
        rebuildSlotMetadataMaps()
    }

    /**
     * Rebuilds the slots when a new group appears, otherwise only moves them. Slots of a group that is gone
     * are hidden and not removed, or the client crashes when a packet with the old number of slots arrives.
     */
    private fun applySlotData() {
        val currentIds = slotData.groups.entries.filter { it.value.enabled }.map { it.key } +
            if (slotData.playerGroup.enabled) listOf(PLAYER_GROUP_ID) else emptyList()
        val newIds = currentIds.filter { it !in registeredGroupIds }
        if (slots.isEmpty() || newIds.isNotEmpty()) {
            registeredGroupIds = registeredGroupIds + newIds
            rebuildSlots()
        } else {
            repositionSlots()
        }
        rebuildSlotMetadataMaps()
    }

    /** Removes every slot and creates them again. */
    private fun rebuildSlots() {
        registerSlotHandlers()
        this.slots.clear()
        this.lastSlots.clear()
        this.remoteSlots.clear()
        addMenuSlots()
        addPlayerSlots()
        repositionSlots()
    }

    /**
     * Moves every slot to where the layout placed it. It goes over hidden groups too, or the slots after
     * them would get the position of another one.
     */
    private fun repositionSlots() {
        var slotIndex = 0

        registeredGroupIds.forEach { id ->
            if (id == PLAYER_GROUP_ID) return@forEach
            val group = slotData.groups[id] ?: return@forEach
            if (slotHandlers[id] == null) return@forEach
            for (row in 0 until group.size.height) {
                for (col in 0 until group.size.width) {
                    if (slotIndex < slots.size) {
                        val mcSlot = slots[slotIndex]
                        mcSlot.x = group.pos.x + 1 + col * 18 - screenLeftPos
                        mcSlot.y = group.pos.y + 1 + row * 18 - screenTopPos
                        slotIndex++
                    }
                }
            }
        }

        if (PLAYER_GROUP_ID in registeredGroupIds) {
            val pg = slotData.playerGroup
            for (row in 0 until 3) {
                for (col in 0 until 9) {
                    if (slotIndex < slots.size) {
                        slots[slotIndex].x = pg.pos.x + 1 + col * 18 - screenLeftPos
                        slots[slotIndex].y = pg.pos.y + 1 + row * 18 - screenTopPos
                        slotIndex++
                    }
                }
            }
            for (col in 0 until 9) {
                if (slotIndex < slots.size) {
                    slots[slotIndex].x = pg.pos.x + 1 + col * 18 - screenLeftPos
                    slots[slotIndex].y = pg.pos.y + 1 + 58 - screenTopPos
                    slotIndex++
                }
            }
        }
        ready = true
    }

    /** Saves the layer and the visible area of each slot, in the same order as [repositionSlots]. */
    private fun rebuildSlotMetadataMaps() {
        val depths = ArrayList<Int>(slots.size)
        val clips = ArrayList<IntRect?>(slots.size)
        val enabled = ArrayList<Boolean>(slots.size)

        registeredGroupIds.forEach { id ->
            if (id == PLAYER_GROUP_ID) return@forEach
            val group = slotData.groups[id] ?: return@forEach
            if (slotHandlers[id] == null) return@forEach
            repeat(group.size.width * group.size.height) {
                depths += group.layerDepth
                clips += group.clip
                enabled += group.enabled
            }
        }

        if (PLAYER_GROUP_ID in registeredGroupIds) {
            val pg = slotData.playerGroup
            repeat(PLAYER_SLOT_COUNT) {
                depths += pg.layerDepth
                clips += pg.clip
                enabled += pg.enabled
            }
        }

        while (depths.size < slots.size) {
            depths += 0
            clips += null
            enabled += true
        }
        slotLayerDepthByIndex = depths.toIntArray()
        slotClipBoundsByIndex = clips.toTypedArray()
        slotGroupEnabledByIndex = enabled.toBooleanArray()
    }

    /** Adds the slots of every group, except the player's. */
    private fun addMenuSlots() {
        registeredGroupIds.forEach { id ->
            if (id == PLAYER_GROUP_ID) return@forEach
            val group = slotData.groups[id] ?: return@forEach
            slotHandlers[id]?.let { handler ->
                // vanilla adds the screen position again so it is taken out here
                slotGrid(group.pos.x - screenLeftPos, group.pos.y - screenTopPos, group.size.width, group.size.height, handler, slotFilters[id] ?: Predicate { true })
            }
        }
    }

    private fun addPlayerSlots() {
        if (PLAYER_GROUP_ID !in registeredGroupIds) return
        val pg = slotData.playerGroup
        val relX = pg.pos.x - screenLeftPos
        val relY = pg.pos.y - screenTopPos
        for (row in 0 until 3) {
            for (col in 0 until 9) {
                slot(playerInventory, { true }, col + row * 9 + 9, relX + col * 18, relY + row * 18)
            }
        }
        for (col in 0 until 9) {
            slot(playerInventory, { true }, col, relX + col * 18, relY + 58)
        }
    }

    data class SlotGridLocation(val slot: Int, val x: Int, val y: Int)

    protected fun slotGrid(x: Int, y: Int, width: Int, height: Int, block: SlotGridLocation.() -> Unit) {
        for (row in 0 until height) {
            for (col in 0 until width) {
                SlotGridLocation(col + row * width, x + col * 18, y + row * 18).block()
            }
        }
    }

    protected fun slotGrid(x: Int, y: Int, width: Int, height: Int, container: Container, filter: Predicate<ItemStack> = Predicate { true }) {
        slotGrid(x, y, width, height) { slot(container, filter, slot, this.x, this.y) }
    }

    protected fun slotGrid(x: Int, y: Int, width: Int, height: Int, storage: CommonStorage<ItemResource>, filter: Predicate<ItemStack> = Predicate { true }) {
        slotGrid(x, y, width, height) { slot(storage, filter, slot, this.x, this.y) }
    }

    protected fun slot(mcSlot: Slot) {
        addSlot(mcSlot)
    }

    protected fun slot(storage: CommonStorage<ItemResource>, filter: Predicate<ItemStack> = Predicate { true }, slot: Int, x: Int, y: Int) {
        if (slot !in 0 until storage.size()) return
        when (storage) {
            is KItemStorage -> slot(storage, filter, slot, x, y)
            is AbstractVanillaContainer -> slot(storage, filter, slot, x, y)
        }
    }

    protected fun slot(container: Container, filter: Predicate<ItemStack> = Predicate { true }, slot: Int, x: Int, y: Int) {
        addSlot(object : Slot(container, slot, x, y) {
            override fun mayPlace(itemStack: ItemStack): Boolean = filter.test(itemStack)
            override fun isActive(): Boolean = isSlotVisible(index)
        })
    }

    protected fun slot(storage: KItemStorage, filter: Predicate<ItemStack> = Predicate { true }, slot: Int, x: Int, y: Int) {
        addSlot(KItemMenuSlot(storage, filter, slot, x, y, this))
    }

    protected fun slot(storage: AbstractVanillaContainer, filter: Predicate<ItemStack> = Predicate { true }, slot: Int, x: Int, y: Int) {
        addSlot(VanillaMenuSlot(storage, filter, slot, x, y, this))
    }

    /**
     * Moves a stack with shift click. Items of the menu go to the player. Items of the player go to the
     * menu and, if they don't fit, between the inventory and the hotbar.
     */
    override fun quickMoveStack(player: Player, index: Int): ItemStack {
        val slot = slots.getOrNull(index) ?: return ItemStack.EMPTY
        if (!slot.hasItem()) return ItemStack.EMPTY

        val stackInSlot = slot.item
        val copied = stackInSlot.copy()

        val totalSlots = slots.size
        val playerSlotCount = if (PLAYER_GROUP_ID in registeredGroupIds) PLAYER_SLOT_COUNT else 0
        val playerStart = (totalSlots - playerSlotCount).coerceAtLeast(0)
        val playerEndExclusive = totalSlots
        val menuStart = 0
        val menuEndExclusive = playerStart
        val hotbarSize = 9
        val hotbarStart = (playerEndExclusive - hotbarSize).coerceAtLeast(playerStart)
        val inventoryStart = playerStart
        val inventoryEndExclusive = hotbarStart

        val moved = when {
            index in menuStart until menuEndExclusive ->
                moveItemStackTo(stackInSlot, playerStart, playerEndExclusive, true)

            index in inventoryStart until inventoryEndExclusive -> {
                val movedToMenu = menuEndExclusive > menuStart && moveItemStackTo(stackInSlot, menuStart, menuEndExclusive, false)
                movedToMenu || moveItemStackTo(stackInSlot, hotbarStart, playerEndExclusive, false)
            }

            index in hotbarStart until playerEndExclusive -> {
                val movedToMenu = menuEndExclusive > menuStart && moveItemStackTo(stackInSlot, menuStart, menuEndExclusive, false)
                movedToMenu || moveItemStackTo(stackInSlot, inventoryStart, inventoryEndExclusive, false)
            }

            else -> false
        }

        if (!moved) return ItemStack.EMPTY

        if (stackInSlot.isEmpty) slot.set(ItemStack.EMPTY) else slot.setChanged()
        slot.onTake(player, stackInSlot)
        return copied
    }

    override fun clicked(slotId: Int, button: Int, clickType: ClickType, player: Player) {
        super.clicked(slotId, button, clickType, player)
        broadcastChanges()
    }

    override fun stillValid(player: Player): Boolean = true
    override fun removed(player: Player) {
        super.removed(player)
        if (!level.isClientSide) {
            BlockEntityStateManager.removeTrackedPlayer(tile, player as ServerPlayer)
        }
    }

    companion object {
        private const val PLAYER_SLOT_COUNT = 36

        /** The id of the player's inventory in [registeredGroupIds]. */
        private const val PLAYER_GROUP_ID = "\u0000player"

        /** Registers the packet that sends the slots to the server. klib already calls it. */
        fun register() {
            KNetworkChannel.serverbound(SlotData::class) { data, context ->
                val menu = context.player.containerMenu
                if (menu is ComposeContainerMenu<*, *>) {
                    menu.slotData = data
                    menu.applySlotData()
                    menu.broadcastFullState()
                }
            }
        }
    }
}
