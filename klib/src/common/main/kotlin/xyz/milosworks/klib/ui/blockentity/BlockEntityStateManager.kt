package xyz.milosworks.klib.ui.blockentity

import dev.architectury.event.events.common.TickEvent
import xyz.milosworks.klib.networking.KNetworkChannel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.level.block.entity.BlockEntity
import java.util.concurrent.ConcurrentHashMap

/**
 * Sends the changes of the properties with [Sync][xyz.milosworks.klib.serialization.Sync] to the players
 * that have the menu of the block entity open. A
 * [ComposeContainerMenu][xyz.milosworks.klib.ui.base.ComposeContainerMenu] adds its block entity and its
 * player when it opens, and removes them when it closes.
 */
object BlockEntityStateManager {
    /** The changes of each block entity. */
    private val trackedEntities = ConcurrentHashMap<BlockEntity, BlockEntityStateContainer>()

    /** The players that have each block entity open. */
    private val trackedPlayers = ConcurrentHashMap<BlockEntity, MutableSet<ServerPlayer>>()

    /** Sends the changes every tick from here on. klib already calls it. */
    fun init() {
        TickEvent.SERVER_POST.register {
            syncDirtyEntities(it.tickCount.toLong())
        }
    }

    /** Starts keeping the changes of [blockEntity]. If it was already added, it returns the same container. */
    fun registerBlockEntity(blockEntity: BlockEntity): BlockEntityStateContainer {
        return trackedEntities.computeIfAbsent(blockEntity) { BlockEntityStateContainer(it) }
    }

    /** Forgets the changes of [blockEntity] and removes all of its players. */
    fun unregisterBlockEntity(blockEntity: BlockEntity) {
        trackedEntities.remove(blockEntity)?.reset()
        trackedPlayers.remove(blockEntity)
    }

    /**
     * Sends every property of [blockEntity] to [player], and after that only the ones that change. It adds the
     * block entity if it was not added.
     */
    fun addTrackedPlayer(blockEntity: BlockEntity, player: ServerPlayer) {
        registerBlockEntity(blockEntity).readProperties()
        trackedPlayers.computeIfAbsent(blockEntity) { mutableSetOf() }.add(player)
    }

    /** Stops sending the changes of [blockEntity] to [player]. When no players are left, it is removed too. */
    fun removeTrackedPlayer(blockEntity: BlockEntity, player: ServerPlayer) {
        val players = trackedPlayers[blockEntity] ?: return
        players.remove(player)
        if (players.isEmpty()) unregisterBlockEntity(blockEntity)
    }

    /** Returns the container of [blockEntity], or `null` if it was not added. */
    fun getContainer(blockEntity: BlockEntity): BlockEntityStateContainer? {
        return trackedEntities[blockEntity]
    }

    /**
     * Sends the changes of every block entity to its players. klib does it every tick.
     *
     * @param networkChannel Sends each packet to its players. By default, through [KNetworkChannel].
     */
    fun syncDirtyEntities(
        currentTick: Long,
        networkChannel: (BlockEntityStatePacket, List<ServerPlayer>) -> Unit = DEFAULT_NETWORK_SENDER,
    ) {
        trackedEntities.forEach { (blockEntity, container) ->
            val players = trackedPlayers[blockEntity] ?: return@forEach
            val packet = container.generatePacket(currentTick) ?: return@forEach

            networkChannel(packet, players.toList())
            container.clearDirty(currentTick)
        }
    }

    internal fun applyEdits(
        packet: BlockEntityUpdatePacket,
        player: ServerPlayer,
        currentTick: Long,
        networkChannel: (BlockEntityStatePacket, List<ServerPlayer>) -> Unit = DEFAULT_NETWORK_SENDER,
    ) {
        val (blockEntity, players) = trackedPlayers.entries
            .firstOrNull { (blockEntity, players) -> blockEntity.blockPos == packet.pos && player in players } ?: return
        val container = getContainer(blockEntity) ?: return

        val accepted = packet.updates.filter { (propertyName, value) -> container.acceptEdit(propertyName, value) }
        if (accepted.isEmpty()) return

        blockEntity.setChanged()
        val others = players - player
        if (others.isNotEmpty()) networkChannel(BlockEntityStatePacket(packet.pos, accepted, currentTick), others.toList())
    }

    /** Removes every block entity and its players. */
    fun clear() {
        trackedEntities.values.forEach { it.reset() }
        trackedEntities.clear()
        trackedPlayers.clear()
    }

    /** Sends the packet through [KNetworkChannel]. */
    private val DEFAULT_NETWORK_SENDER: (BlockEntityStatePacket, List<ServerPlayer>) -> Unit = { packet, players ->
        KNetworkChannel.toPlayers(players, packet)
    }
}

/** Returns the container of this block entity. If it has none, it is added to [BlockEntityStateManager]. */
fun BlockEntity.getStateContainer(): BlockEntityStateContainer =
    BlockEntityStateManager.getContainer(this) ?: BlockEntityStateManager.registerBlockEntity(this)
