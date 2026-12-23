package xyz.milosworks.ktest.block

import dev.architectury.registry.menu.ExtendedMenuProvider
import earth.terrarium.common_storage_lib.item.util.ItemProvider
import earth.terrarium.common_storage_lib.resources.item.ItemResource
import earth.terrarium.common_storage_lib.storage.base.CommonStorage
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import xyz.milosworks.klib.block.entity.NBTBlockEntity
import xyz.milosworks.klib.serialization.Sync
import xyz.milosworks.ktest.init.TBlockEntities
import xyz.milosworks.ktest.ui.UIMenu

/**
 * What the block of the testmod saves, which is also what [UIScreen][xyz.milosworks.ktest.ui.UIScreen] shows. The
 * fields with [Sync] are sent to the screen, which reads them with
 * [observeProperty][xyz.milosworks.klib.ui.blockentity.observeProperty].
 */
class TestBlockEntity(pos: BlockPos, blockState: BlockState) :
    NBTBlockEntity(TBlockEntities.TEST, pos, blockState),
    ExtendedMenuProvider,
    ItemProvider.BlockEntity {

    /** A text that you can change in the screen, with the text field and with some of the dialogs. */
    @Sync
    var test by stringField()

    /** What the `ProgressBar` shows. [tick] changes it all the time, to see that it is sent. */
    @Sync
    var progress by floatField()

    /** What the `EnergyBar` shows. It is only a number, the block has no energy storage. */
    @Sync
    var energy by longField()

    /** What the `FluidTank` shows, in millibuckets. It is only a number, the block has no fluid storage. */
    @Sync
    var fluid by longField()

    /** The 27 items of the block. Every group of slots of the screen uses them. */
    val items by itemField(SLOT_COLUMNS * SLOT_ROWS)

    override fun getItems(direction: Direction?): CommonStorage<ItemResource> = items

    override fun createMenu(id: Int, inventory: Inventory, player: Player): AbstractContainerMenu =
        UIMenu(id, inventory, this)

    override fun getDisplayName(): Component = blockState.block.name

    override fun saveExtraData(buf: FriendlyByteBuf) {
        buf.writeBlockPos(blockPos)
    }

    private var ticks = 0

    /** Changes [progress], [energy] and [fluid] so the bars of the screen move. */
    fun tick(level: Level) {
        if (level.isClientSide) return
        if (ticks++ % TICK_INTERVAL != 0) return

        progress = (progress + 0.05f) % 1f
        energy = (energy + ENERGY_STEP) % ENERGY_CAPACITY
        fluid = (fluid + FLUID_STEP) % FLUID_CAPACITY
    }

    companion object {
        const val SLOT_COLUMNS = 9
        const val SLOT_ROWS = 3

        const val ENERGY_CAPACITY = 100_000L
        const val FLUID_CAPACITY = 16_000L

        private const val TICK_INTERVAL = 5
        private const val ENERGY_STEP = 2_500L
        private const val FLUID_STEP = 400L

        fun tick(level: Level, pos: BlockPos, state: BlockState, be: TestBlockEntity) = be.tick(level)
    }
}
