package xyz.milosworks.klib.serialization

import kotlinx.serialization.KSerializer

/**
 * Sends a property from the server to the players when it changes. It works on the fields a block entity
 * declares with [NBTHolder]. Players with its menu open get the changes, and can read them with
 * [xyz.milosworks.klib.ui.blockentity.observeProperty]. A player with the menu open can also change it, so
 * don't use it for something like the owner of a block.
 */
@Target(AnnotationTarget.PROPERTY)
annotation class Sync

internal interface SyncedField {
    val syncKey: String
    val syncSerializer: KSerializer<*>
}
