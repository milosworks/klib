package xyz.milosworks.klib.networking

import net.minecraft.client.Minecraft
import net.minecraft.core.RegistryAccess
import net.minecraft.world.entity.player.Player


/** What a [PacketHandler] can use besides the packet. */
interface IPacketContext {
    /**
     * On the server, the [ServerPlayer][net.minecraft.server.level.ServerPlayer] that sent the packet. On the client,
     * the [LocalPlayer][net.minecraft.client.player.LocalPlayer].
     */
    val player: Player

    /** The registries of the world, with the ones that come from data packs, like the enchantments. */
    val registryAccess: RegistryAccess

    /** The game. Only use it in a [NetworkChannel.clientbound] packet, because a dedicated server doesn't have it. */
    val minecraft: Minecraft get() = Minecraft.getInstance()
}