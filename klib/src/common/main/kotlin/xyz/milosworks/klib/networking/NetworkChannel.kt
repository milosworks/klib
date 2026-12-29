@file:OptIn(InternalSerializationApi::class)

package xyz.milosworks.klib.networking

import dev.architectury.networking.NetworkManager
import dev.architectury.utils.Env
import dev.architectury.utils.EnvExecutor
import dev.architectury.utils.GameInstance
import kotlinx.serialization.*
import net.minecraft.core.RegistryAccess
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBundlePacket
import net.minecraft.server.level.ServerChunkCache
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.ChunkPos
import xyz.milosworks.klib.serialization.SerializationManager
import xyz.milosworks.klib.serialization.serializers.SIdentifier
import xyz.milosworks.klib.serialization.streamCodec
import xyz.milosworks.klib.util.*
import kotlin.reflect.KClass

/** What to do with a packet when it arrives. It runs on the main thread, so it can use the world. */
typealias PacketHandler<T> = (T, IPacketContext) -> Unit

/**
 * What a channel really sends. [index] is the place of the packet in the list of registered ones, and [data] is
 * the packet in CBOR. With this, each channel only needs one payload type for each side, and not one for each
 * packet.
 */
@Serializable
internal data class Payload(
    val id: SIdentifier,
    val index: Int,
    val data: ByteArray,
) : CustomPacketPayload {
    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> =
        CustomPacketPayload.Type(id)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as Payload
        if (index != other.index) return false
        if (!data.contentEquals(other.data)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = index
        result = 31 * result + data.contentHashCode()
        return result
    }
}

internal val PayloadCodec = Payload.serializer().streamCodec

/**
 * Sends packets between the server and the clients. A packet is a `data class` with `@Serializable`, or a
 * `data object` if it has nothing inside.
 *
 * Register the packets on mod init, in the same order on the server and on the client. If the order is not the
 * same, a packet is read as if it was another one.
 *
 * ### Example
 * ```kotlin
 * val CHANNEL = NetworkChannel(MyMod.MOD["main"])
 *
 * @Serializable
 * data class SyncDataPacket(val value: Int)
 *
 * // on mod init
 * CHANNEL.clientbound<SyncDataPacket> { packet, ctx ->
 *     // handle on client
 * }
 * CHANNEL.register()
 *
 * CHANNEL.toPlayer(player, SyncDataPacket(42))
 * ```
 *
 * @param id The id of the channel. Each channel needs a different one.
 */
@Suppress("unused")
@OptIn(ExperimentalSerializationApi::class)
open class NetworkChannel(private val id: Identifier) {
    private val clientPacketId = CustomPacketPayload.Type<Payload>(id.withSuffix("_client"))
    private val serverPacketId = CustomPacketPayload.Type<Payload>(id.withSuffix("_server"))

    private val serverClasses = mutableListOf<KClass<*>>()
    private val clientClasses = mutableListOf<KClass<*>>()

    private val serverboundHandlers = mutableListOf<PacketHandler<*>>()
    private val clientboundHandlers = mutableListOf<PacketHandler<*>>()

    /**
     * Registers a packet that clients send to the server.
     *
     * @param handler Runs on the server when the packet arrives.
     * @throws IllegalArgumentException If [klass] is not a data class, is not `@Serializable`, or is already registered.
     */
    fun <T : Any> serverbound(klass: KClass<T>, handler: PacketHandler<T>) {
        require(klass.isData) { "Only data classes can be used as packets" }
        require(klass.serializerOrNull() != null) { "Data class doesn't have a serializer. Did you forget to add @Serializable?" }
        require(serverClasses.find { it == klass } == null) { "Packet is already registered" }
        serverboundHandlers.add(handler)
        serverClasses.add(klass)
    }

    /**
     * Registers a packet that clients send to the server. Short version of
     * `serverbound(T::class, handler)`.
     *
     * @param handler Runs on the server when the packet arrives.
     * @throws IllegalArgumentException If [T] is not a data class, is not `@Serializable`, or is already registered.
     */
    inline fun <reified T : Any> serverbound(noinline handler: PacketHandler<T>) = serverbound(T::class, handler)

    /**
     * Registers a packet that the server sends to clients.
     *
     * @param handler Runs on the client when the packet arrives.
     * @throws IllegalArgumentException If [klass] is not a data class, is not `@Serializable`, or is already registered.
     */
    fun <T : Any> clientbound(klass: KClass<T>, handler: PacketHandler<T>) {
        require(klass.isData) { "Only data classes can be used as packets." }
        require(klass.serializerOrNull() != null) { "Data class doesn't have a serializer. Did you forget to add @Serializable?" }
        require(clientClasses.find { it == klass } == null) { "Packet is already registered" }
        clientboundHandlers.add(handler)
        clientClasses.add(klass)
    }

    /**
     * Registers a packet that the server sends to clients. Short version of
     * `clientbound(T::class, handler)`.
     *
     * @param handler Runs on the client when the packet arrives.
     * @throws IllegalArgumentException If [T] is not a data class, is not `@Serializable`, or is already registered.
     */
    inline fun <reified T : Any> clientbound(noinline handler: PacketHandler<T>) = clientbound(T::class, handler)

    /**
     * Sends [packets] from the client to the server.
     *
     * @throws IllegalStateException If one of them was not registered with [serverbound].
     */
    fun <T : Any> toServer(vararg packets: T) {
        require(packets.isNotEmpty()) { "You need to specify one or more packets to send" }
        packets.map {
            createPayload(
                packet = it,
                classes = serverClasses,
                payloadId = id.withSuffix("_client"),
                missingMessage = "Trying to send a packet to server but it hasn't registered the packet and its handler",
            )
        }.forEach { NetworkManager.sendToServer(it) }
    }

    /**
     * Sends [packets] from the server to [player].
     *
     * @throws IllegalStateException If one of them was not registered with [clientbound].
     */
    fun <T : Any> toPlayer(player: ServerPlayer, vararg packets: T) {
        require(packets.isNotEmpty()) { "You need to specify one or more packets to send" }
        createPayloads(packets).forEach { NetworkManager.sendToPlayer(player, it) }
    }

    /** Sends [packets] from the server to each one of [players]. */
    fun <T : Any> toPlayers(players: List<ServerPlayer>, vararg packets: T) {
        require(packets.isNotEmpty()) { "You need to specify one or more packets to send" }
        createPayloads(packets).forEach { NetworkManager.sendToPlayers(players, it) }
    }

    /**
     * Sends [packets] to every player on the server.
     *
     * @throws IllegalStateException If there is no server, for example on a client that is connected to one.
     */
    fun <T : Any> toAllPlayers(vararg packets: T) {
        require(packets.isNotEmpty()) { "You need to specify one or more packets to send" }
        val server = GameInstance.getServer()
            ?: throw IllegalStateException("Cannot send clientbound payloads on the client")
        createPayloads(packets).forEach { NetworkManager.sendToPlayers(server.playerList.players, it) }
    }

    /** Sends [packets] from the server to the players that are in [level]. */
    fun <T : Any> toPlayersInDimension(level: ServerLevel, vararg packets: T) {
        require(packets.isNotEmpty()) { "You need to specify one or more packets to send" }
        createPayloads(packets).forEach { NetworkManager.sendToPlayers(level.players(), it) }
    }

    /**
     * Sends [packets] from the server to the players that are less than [radius] blocks away from a position.
     *
     * @param exclude A player that doesn't get them, even if it is near.
     */
    fun <T : Any> toNearPlayers(
        level: ServerLevel,
        exclude: ServerPlayer? = null,
        x: Double,
        y: Double,
        z: Double,
        radius: Double,
        vararg packets: T,
    ) {
        require(packets.isNotEmpty()) { "You need to specify one or more packets to send" }
        val payloads = createPayloads(packets)
        level.server.playerList.broadcast(
            exclude, x, y, z, radius, level.dimension(),
            makeClientboundPacket(payloads, level.registryAccess()),
        )
    }

    /**
     * Sends [packets] from the server to the players that have [entity] loaded.
     *
     * @param self Whether [entity] also gets them, if it is a player.
     * @throws IllegalStateException If it is called on the client.
     */
    fun <T : Any> toPlayersTrackingEntity(entity: Entity, self: Boolean = false, vararg packets: T) {
        require(packets.isNotEmpty()) { "You need to specify one or more packets to send" }
        val payloads = createPayloads(packets)
        val chunk = entity.level().chunkSource as? ServerChunkCache
            ?: throw IllegalStateException("Cannot send clientbound payloads on the client")
        val packet = makeClientboundPacket(payloads, entity.registryAccess())
        if (self) chunk.sendToTrackingPlayersAndSelf(entity, packet) else chunk.sendToTrackingPlayers(entity, packet)
    }

    /** Sends [packets] from the server to the players that have the chunk at [pos] loaded. */
    fun <T : Any> toPlayersTrackingChunk(level: ServerLevel, pos: ChunkPos, vararg packets: T) =
        toPlayers(level.chunkSource.chunkMap.getPlayers(pos, false), *packets)

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> createPayloads(packets: Array<out T>): List<Payload> {
        return packets.map {
            createPayload(
                packet = it,
                classes = clientClasses,
                payloadId = id.withSuffix("_server"),
                missingMessage = "Trying to send a packet to clients but client hasn't registered the packet and its handler",
            )
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> createPayload(
        packet: T,
        classes: List<KClass<*>>,
        payloadId: Identifier,
        missingMessage: String,
    ): Payload {
        val klass = classes.find { it == packet::class } as? KClass<T>
            ?: throw IllegalStateException(missingMessage)
        val index = classes.indexOf(klass)
        val bytes = SerializationManager.cbor.encodeToByteArray(klass.serializer(), packet)
        return Payload(payloadId, index, bytes)
    }

    @Suppress("UNCHECKED_CAST")
    private fun decodeDispatchData(
        payload: Payload,
        classes: List<KClass<*>>,
        handlers: List<PacketHandler<*>>,
        missingClassMessage: String,
        missingHandlerMessage: String,
        ctx: NetworkManager.PacketContext
    ): Pair<Any, PacketHandler<Any>> {
        val klass = classes.getOrNull(payload.index)
            ?: throw NoSuchElementException(missingClassMessage)
        val handler = handlers.getOrNull(payload.index) as? PacketHandler<Any>
            ?: throw NoSuchElementException(missingHandlerMessage)
        val msg = SerializationManager.cbor.decodeFromByteArray(klass.serializer(), payload.data)
        return msg to handler
    }

    // Architectury registers the payload inside a type of its own, so only it can make the packet
    @Suppress("UNCHECKED_CAST")
    private fun makeClientboundPacket(payloads: List<Payload>, registryAccess: RegistryAccess): Packet<in ClientGamePacketListener> {
        val packets = payloads.map {
            NetworkManager.toPacket(NetworkManager.s2c(), it, registryAccess) as Packet<in ClientGamePacketListener>
        }
        return packets.singleOrNull() ?: ClientboundBundlePacket(packets)
    }

    /** Registers the channel in Minecraft. Call it once on mod init, after registering its packets. */
    @Suppress("UNCHECKED_CAST")
    fun register() {
        EnvExecutor.runInEnv(Env.SERVER) {
            Runnable {
                NetworkManager.registerS2CPayloadType(serverPacketId, PayloadCodec)
            }
        }
        EnvExecutor.runInEnv(Env.CLIENT) {
            Runnable {
                NetworkManager.registerReceiver(NetworkManager.Side.S2C, serverPacketId, PayloadCodec) { payload, ctx ->
                    val (msg, handler) = decodeDispatchData(
                        payload = payload,
                        classes = clientClasses,
                        handlers = clientboundHandlers,
                        missingClassMessage = "No class was found on the clientside. Did you forget to do clientbound?",
                        missingHandlerMessage = "No handler was found on the clientside. Did you forget to do clientbound?",
                        ctx = ctx
                    )
                    handler(msg, object : IPacketContext {
                        override val player: Player get() = ctx.player
                        override val registryAccess: RegistryAccess get() = ctx.registryAccess()
                    })
                }
            }
        }


        NetworkManager.registerReceiver(NetworkManager.Side.C2S, clientPacketId, PayloadCodec) { payload, ctx ->
            val (msg, handler) = decodeDispatchData(
                payload = payload,
                classes = serverClasses,
                handlers = serverboundHandlers,
                missingClassMessage = "No class was found on the serverside. Did you forget to do serverbound?",
                missingHandlerMessage = "No handler was found on the serverside. Did you forget to do serverbound?",
                ctx = ctx
            )
            handler(msg, object : IPacketContext {
                override val player: Player get() = ctx.player
                override val registryAccess: RegistryAccess get() = ctx.registryAccess()
            })
        }
    }
}