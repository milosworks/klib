package xyz.milosworks.klib.serialization

import kotlinx.serialization.KSerializer
import kotlin.reflect.KProperty

/**
 * Sends a property from the server to the players when it changes. It works on the fields a block entity
 * declares with [NBTHolder]. Players with its menu open get the changes, and can read them with
 * [xyz.milosworks.klib.ui.blockentity.observeProperty]. A player with the menu open can also change it, so
 * don't use it for something like the owner of a block.
 */
@Target(AnnotationTarget.PROPERTY)
annotation class Sync

internal interface SyncedField {
    val synced: Boolean
    val syncKey: String
    val syncSerializer: KSerializer<*>

    fun syncValue(owner: Any?): Any?
}

/**
 * Whether [owner] declares this property with [Sync]. `hasAnnotation` can't tell on Fabric for 1.21.1, where the
 * jar has other names than the ones Kotlin kept for the types of Minecraft.
 */
internal fun KProperty<*>.isSynced(owner: Any?): Boolean {
    val getter = if (IS_PREFIX.containsMatchIn(name)) name else "get" + name.replaceFirstChar(Char::uppercaseChar)

    return owner != null && getter in syncedGetters.get(owner.javaClass)
}

private val IS_PREFIX = Regex("^is[^a-z]")

private val syncedGetters = object : ClassValue<Set<String>>() {
    override fun computeValue(type: Class<*>): Set<String> = generateSequence(type) { it.superclass }
        .flatMap { it.declaredMethods.asSequence() }
        .filter { it.name.endsWith("\$annotations") && it.isAnnotationPresent(Sync::class.java) }
        .mapTo(mutableSetOf()) { it.name.substringBefore('$') }
}
