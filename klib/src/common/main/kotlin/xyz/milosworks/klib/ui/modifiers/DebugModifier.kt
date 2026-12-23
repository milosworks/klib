package xyz.milosworks.klib.ui.modifiers

import androidx.compose.runtime.Stable
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/**
 * Text for the debug overlay. See [debug]. Ctrl+Shift+D opens the overlay if debug mode is on in klib's
 * config. The text shows up next to the composable under the pointer while Shift is held.
 */
data class DebugModifier(
    val strs: List<String> = emptyList(),
    val comps: List<Component> = emptyList(),
) : Modifier.Element<DebugModifier> {

    override fun mergeWith(other: DebugModifier): DebugModifier =
        DebugModifier(strs = strs + other.strs, comps = comps + other.comps)

    override fun toString(): String = strs.joinToString(", ").ifEmpty { super.toString() }

    override fun toComponent(): Component = Component.empty().apply {
        strs.map { Component.literal(it) }.forEach { append(it) }
        comps.forEach { append(it) }
    }.takeIf { it != Component.empty() } ?: Component.literal(super.toString())

    /** Returns each text as a [Component]. */
    fun toComponents(): List<Component> =
        (strs.map { Component.literal(it) } + comps).ifEmpty { listOf(Component.literal(super.toString())) }
}

/** Shows [strs] in the debug overlay. See [DebugModifier]. */
@Stable
fun Modifier.debug(vararg strs: String): Modifier = this then DebugModifier(strs = strs.toList())

/** Shows [comps] in the debug overlay. See [DebugModifier]. */
@Stable
fun Modifier.debug(vararg comps: Component): Modifier = this then DebugModifier(comps = comps.toList())
