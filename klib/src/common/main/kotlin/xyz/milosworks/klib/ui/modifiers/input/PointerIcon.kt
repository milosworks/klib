package xyz.milosworks.klib.ui.modifiers.input

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/** A shape for the cursor. See [pointerHoverIcon]. */
@JvmInline
value class PointerIcon(internal val cursor: CursorType) {
    companion object {
        /** The normal arrow. */
        val Default = PointerIcon(CursorType.DEFAULT)

        /** The crosshair, for precise positioning. */
        val Crosshair = PointerIcon(CursorTypes.CROSSHAIR)

        /** The I-beam, for editable text. */
        val Text = PointerIcon(CursorTypes.IBEAM)

        /** The pointing hand, for anything clickable. */
        val Hand = PointerIcon(CursorTypes.POINTING_HAND)
    }
}

/** The cursor of a node. The node asks for it on each frame while it is hovered. */
internal data class PointerHoverIconModifier(
    val icon: PointerIcon,
) : Modifier.Element<PointerHoverIconModifier> {
    override fun mergeWith(other: PointerHoverIconModifier): PointerHoverIconModifier = other
}

/**
 * Shows [icon] while the cursor is over this composable.
 *
 * ### Example
 * ```kotlin
 * Text(
 *     Component.literal("Open"),
 *     modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable { open() },
 * )
 * ```
 */
@Stable
fun Modifier.pointerHoverIcon(icon: PointerIcon): Modifier = then(PointerHoverIconModifier(icon))
