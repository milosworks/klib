package xyz.milosworks.klib.ui.modifiers.appearance

import androidx.compose.runtime.Stable
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/**
 * Shows a tooltip while the pointer is over the composable. See [tooltip]. Several in the same composable
 * are joined into one tooltip.
 */
data class TooltipModifier(val lines: List<Component>) : Modifier.Element<TooltipModifier> {
    override fun mergeWith(other: TooltipModifier): TooltipModifier =
        TooltipModifier(lines + other.lines)
}

/**
 * Shows a tooltip while the pointer is over this composable, with a line for each one of [lines].
 *
 * ### Example
 * ```kotlin
 * Spacer(
 *     modifier = Modifier.size(16)
 *         .background(KColor.RED)
 *         .tooltip(Component.literal("Danger"), Component.literal("Do not press")),
 * )
 * ```
 */
@Stable
fun Modifier.tooltip(vararg lines: Component): Modifier =
    this then TooltipModifier(lines.toList())
