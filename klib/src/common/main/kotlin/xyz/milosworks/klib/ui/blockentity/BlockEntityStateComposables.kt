package xyz.milosworks.klib.ui.blockentity

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import kotlinx.serialization.serializer
import xyz.milosworks.klib.serialization.SerializationManager

/**
 * The state of the block entity whose screen is open, or `null` outside a
 * [ComposeContainerScreen][xyz.milosworks.klib.ui.base.ComposeContainerScreen]. It is easier to read a
 * property with [observeProperty].
 */
val LocalBlockEntityState = compositionLocalOf<ComposeBlockEntityState?> { null }

/**
 * Reads a property of the block entity that has [Sync][xyz.milosworks.klib.serialization.Sync], and
 * recomposes when it changes. Assigning a value to it also changes it on the server, except for items,
 * fluids and energy, which can only be read. It throws outside a
 * [ComposeContainerScreen][xyz.milosworks.klib.ui.base.ComposeContainerScreen].
 *
 * ### Example
 * ```kotlin
 * @Composable
 * fun MachineContent() {
 *     val energy by observeProperty("energy", 0L)
 *     var label by observeProperty("label", "")
 *
 *     Column {
 *         Text(Component.literal("Energy: $energy"))
 *         TextField(value = label ?: "", onValueChange = { label = it })
 *     }
 * }
 * ```
 *
 * @param propertyName The name of the property in snake case, so `burnTime` is `"burn_time"`.
 * @param initialValue The value it has until the server sends one.
 */
@Composable
inline fun <reified T> observeProperty(
    propertyName: String,
    initialValue: T? = null,
): MutableState<T?> {
    val state = LocalBlockEntityState.current ?: throw RuntimeException("No block entity state available in composition")
    return state.observeProperty<T>(propertyName, SerializationManager.nbt.serializersModule.serializer(), initialValue)
}
