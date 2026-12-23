package xyz.milosworks.klib.ui.blockentity

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import xyz.milosworks.klib.networking.KNetworkChannel
import net.minecraft.core.BlockPos

/**
 * The properties of a block entity on the client. Each one is a [MutableState], so the composables that read
 * it recompose when it changes.
 */
class ComposeBlockEntityState(
    val pos: BlockPos,
) {
    /** The state of each property, by its name. */
    val propertyStates = mutableMapOf<String, PropertyState<Any?>>()

    /** The serializer of each property, by its name. [observeProperty] adds them. */
    val propertySerializers = mutableMapOf<String, KSerializer<out Any>>()

    private val unreadValues = mutableMapOf<String, BlockEntityStatePacket.SerializedValue>()

    @Suppress("UNCHECKED_CAST")
    private fun <T> anySerializer(serializer: KSerializer<T>): KSerializer<out Any> = serializer as KSerializer<out Any>

    @Suppress("UNCHECKED_CAST")
    private fun <T> typedSerializer(propertyName: String): KSerializer<T>? = propertySerializers[propertyName] as? KSerializer<T>

    @Suppress("UNCHECKED_CAST")
    private fun <T> getOrCreateState(propertyName: String, initialValue: T?): PropertyState<T?> {
        return propertyStates.computeIfAbsent(propertyName) {
            PropertyState(this, propertyName, mutableStateOf(initialValue))
        } as PropertyState<T?>
    }

    /**
     * Returns the state of a property, and creates it if there is none. Assigning a value to it also changes it
     * on the server. In a composable, use the
     * [observeProperty][xyz.milosworks.klib.ui.blockentity.observeProperty] that finds the serializer by itself.
     *
     * @param propertyName The name of the property in snake case, so `burnTime` is `"burn_time"`.
     * @param initialValue The value it has until the server sends one.
     */
    fun <T> observeProperty(
        propertyName: String,
        serializer: KSerializer<T>,
        initialValue: T? = null,
    ): MutableState<T?> {
        propertySerializers[propertyName] = anySerializer(serializer)
        val state = getOrCreateState(propertyName, initialValue)
        unreadValues.remove(propertyName)?.let { updateProperty(propertyName, it) }

        return state
    }

    /** The state of a property. Assigning [value] also sends it to the server. */
    class PropertyState<T>(private val state: ComposeBlockEntityState, private val propertyName: String, internal val mutableState: MutableState<T>) : MutableState<T> by mutableState {
        override var value: T
            get() = mutableState.value
            set(value) {
                mutableState.value = value
                state.sendUpdatedProperty(propertyName, value)
            }

        override fun component2(): (T) -> Unit = { value = it }
    }

    /** Changes a property to the value that came in a packet. */
    fun updateProperty(propertyName: String, value: BlockEntityStatePacket.SerializedValue) {
        val serializer = propertySerializers[propertyName]
        if (serializer == null && value is BlockEntityStatePacket.SerializedValue.CBORValue) {
            unreadValues[propertyName] = value
            return
        }

        getOrCreateState<Any>(propertyName, null).mutableState.value = value.deserialize(serializer)
    }

    /**
     * Sends the value of a property to the server, without changing it here. Nothing is sent if the property was
     * never read with [observeProperty], which is where its serializer comes from.
     */
    fun <T> sendUpdatedProperty(propertyName: String, value: T) {
        val serializer = typedSerializer<T>(propertyName) ?: run {
            println("No serializer found for property $propertyName. Cannot send update to server.")
            return
        }

        val serializedValue = value.toSerializedValue(serializer)
        val packet = BlockEntityUpdatePacket.singleUpdate(pos, propertyName, serializedValue)
        KNetworkChannel.toServer(packet)
    }

    /** Returns the value of a property, or `null` if it has none. */
    fun getProperty(propertyName: String): Any? {
        return propertyStates[propertyName]?.value
    }

    /**
     * Returns the value of a property as a [T], or `null` if it has none. The type is not checked, so it has to
     * be the one the property really has.
     */
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> getPropertyTyped(propertyName: String): T? {
        return propertyStates[propertyName]?.value as? T
    }

    /** Removes every property. The states that [observeProperty] already returned stop changing. */
    fun clear() {
        propertyStates.clear()
        unreadValues.clear()
    }

    /** Returns a copy of the value of each property, by its name. */
    fun getAllProperties(): Map<String, Any?> {
        return propertyStates.mapValues { (_, state) -> state.value }
    }
}
