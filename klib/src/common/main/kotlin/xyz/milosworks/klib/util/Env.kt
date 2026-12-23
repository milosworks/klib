package xyz.milosworks.klib.util

import dev.architectury.platform.Platform
import dev.architectury.utils.Env
import dev.architectury.utils.EnvExecutor
import dev.architectury.utils.GameInstance
import net.minecraft.client.Minecraft
import net.minecraft.server.MinecraftServer
import java.util.*
import java.util.function.Supplier

/**
 * Runs [client] on the physical client, which is the game of a player, or [server] on a dedicated server, and
 * returns the result. Only the one for the current [Env] loads its classes, so [client] can use client classes even
 * in common code. In singleplayer, the server thread also runs [client].
 */
inline fun <T> foldEnv(crossinline client: () -> T, crossinline server: () -> T): T = EnvExecutor.getEnvSpecific<T>({
    Supplier {
        client()
    }
}, {
    Supplier {
        server()
    }
})

/**
 * Runs [client] only on the physical client, and returns its result. On a dedicated server it returns
 * [Optional.empty], and never loads the classes that [client] uses. See [foldEnv].
 */
inline fun <T> onClient(crossinline client: () -> T): Optional<T> = EnvExecutor.getInEnv<T>(Env.CLIENT) { Supplier { client() } }

/**
 * Runs [server] only on a dedicated server, and returns its result. On the physical client, also in singleplayer,
 * it returns [Optional.empty], and never loads the classes that [server] uses. See [foldEnv].
 */
inline fun <T> onServer(crossinline server: () -> T): Optional<T> = EnvExecutor.getInEnv<T>(Env.SERVER) { Supplier { server() } }

inline val isClient: Boolean get() = Platform.getEnvironment() == Env.CLIENT
inline val isServer: Boolean get() = Platform.getEnvironment() == Env.SERVER

inline val minecraftClient: Minecraft get() = GameInstance.getClient()
inline val minecraftServer: MinecraftServer? get() = GameInstance.getServer()