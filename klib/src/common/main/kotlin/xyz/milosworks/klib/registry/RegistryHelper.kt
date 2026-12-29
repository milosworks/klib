package xyz.milosworks.klib.registry

import dev.architectury.event.events.common.LifecycleEvent
import dev.architectury.platform.Mod
import dev.architectury.registry.registries.DeferredRegister
import dev.architectury.registry.registries.RegistrySupplier
import net.minecraft.core.Registry
import net.minecraft.resources.ResourceKey
import xyz.milosworks.klib.util.Identifier
import xyz.milosworks.klib.util.get
import xyz.milosworks.klib.util.onClient
import kotlin.reflect.KProperty

/**
 * Registers the entries of one registry, like the items or the blocks of a mod. Make an object for each
 * registry, declare the entries with `by register(...)`, and call [init] when the mod starts. It is also a
 * [Map] with everything it registered, by id. With `by` an entry is read when it is used. Calling `get()`
 * right after `register` can fail, because the entry may not be registered yet.
 *
 * ### Example
 * ```kotlin
 * object MyItems : RegistryHelper<Item>(MyMod.MOD, Registries.ITEM) {
 *     val MY_ITEM by register("my_item") { key -> Item(Item.Properties().setId(key)) }
 * }
 * // on mod init
 * MyItems.init()
 * ```
 *
 * @param T The type of the entries, like `Item`.
 */
abstract class RegistryHelper<T : Any>(
    private val mod: Mod,
    private val registryKey: ResourceKey<Registry<T>>,
    private val map: MutableMap<Identifier, RegistrySupplier<out T>>
) :
    Map<Identifier, RegistrySupplier<out T>> by map {
    constructor(mod: Mod, registryKey: ResourceKey<Registry<T>>) : this(mod, registryKey, mutableMapOf())

    private val registry: DeferredRegister<T> = DeferredRegister.create(mod.modId, registryKey)

    /**
     * Registers all the entries, and on the client it also makes [initClient] run later. Call it only once, when the
     * mod starts. The second time it throws.
     */
    open fun init() {
        registry.register()
        onClient {
            LifecycleEvent.SETUP.register {
                initClient()
            }
        }
    }

    /**
     * Runs only on the client, when everything is already registered. Override it for what needs the entries, like
     * giving a menu its screen. It is called on [LifecycleEvent.SETUP].
     */
    open fun initClient() = Unit

    /** Returns the entry of this mod with that [id], or `null` if there isn't one. The [id] has no namespace. */
    operator fun get(id: String): RegistrySupplier<out T>? = map[mod[id]]

    /**
     * Makes `by register(...)` work. The property is the entry itself, like the [Item][net.minecraft.world.item.Item],
     * and not its [RegistrySupplier].
     */
    operator fun <R : T> RegistrySupplier<R>.getValue(any: Any?, property: KProperty<*>): R {
        return get()
    }

    /**
     * Registers an entry with the namespace of this mod. [supplier] creates it, and it is not called here, but when the
     * game registers the entries. It gets the key of the entry, because items, blocks and entities need it to be created.
     */
    fun <R : T> register(id: String, supplier: (ResourceKey<T>) -> R): RegistrySupplier<R> = register(mod[id], supplier)

    /** Like the other [register], but [id] can have any namespace. */
    fun <R : T> register(id: Identifier, supplier: (ResourceKey<T>) -> R): RegistrySupplier<R> {
        val key = ResourceKey.create(registryKey, id)
        val ret = registry.register(id) { supplier(key) }
        map[ret.id] = ret
        return ret
    }
}