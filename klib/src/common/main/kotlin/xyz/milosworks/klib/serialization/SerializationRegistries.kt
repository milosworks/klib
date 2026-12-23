package xyz.milosworks.klib.serialization

import com.mojang.serialization.DynamicOps
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.NbtOps
import net.minecraft.resources.RegistryOps
import xyz.milosworks.klib.util.foldEnv
import xyz.milosworks.klib.util.minecraftClient
import xyz.milosworks.klib.util.minecraftServer

internal object SerializationRegistries {
    private val current = ThreadLocal<RegistryOps<*>?>()

    fun <R> with(registries: HolderLookup.Provider, block: () -> R): R =
        with(registries.createSerializationContext(NbtOps.INSTANCE), block)

    fun <R> with(ops: RegistryOps<*>, block: () -> R): R {
        val previous = current.get()
        current.set(ops)
        try {
            return block()
        } finally {
            current.set(previous)
        }
    }

    fun <T : Any> wrap(ops: DynamicOps<T>): DynamicOps<T> =
        current.get()?.withParent(ops) ?: loaded()?.createSerializationContext(ops) ?: ops

    private fun loaded(): HolderLookup.Provider? {
        val server = minecraftServer
        // in singleplayer both sides are loaded and each one has its own registries
        if (server?.isSameThread == true) return server.registryAccess()

        return foldEnv({ minecraftClient.connection?.registryAccess() }, { server?.registryAccess() })
    }
}
