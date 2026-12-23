package xyz.milosworks.klib.ui.modifiers.input

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.interaction.HoverInteraction
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.OngoingInteraction
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/**
 * Tells [interactionSource] when the pointer enters and leaves this composable.
 *
 * ### Example
 * ```kotlin
 * val source = remember { MutableInteractionSource() }
 * val hovered by source.collectIsHoveredAsState()
 *
 * Spacer(Modifier.size(20).hoverable(source)
 *     .background(if (hovered) KColor.LIGHT_GRAY else KColor.GRAY))
 * ```
 *
 * @param enabled With `false` it stops reporting when the pointer enters.
 */
@Stable
fun Modifier.hoverable(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
): Modifier = this
    .onPointerEvent<LayoutNode>(PointerEventType.Enter) { node, _ ->
        if (!enabled) return@onPointerEvent
        node.interactionState().hover = OngoingInteraction(HoverInteraction.Enter(), interactionSource)
    }
    .onPointerEvent<LayoutNode>(PointerEventType.Exit) { node, _ ->
        val state = node.interactionState()
        state.hover?.let { it.end(HoverInteraction.Exit(it.start)) }
        state.hover = null
    }
