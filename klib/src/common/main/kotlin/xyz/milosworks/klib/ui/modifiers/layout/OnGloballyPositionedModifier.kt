package xyz.milosworks.klib.ui.modifiers.layout

import xyz.milosworks.klib.ui.layout.primitive.IntCoordinates
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/**
 * Tells where the composable is on the screen. See `Modifier.onGloballyPositioned`.
 *
 * @property merged Only for [mergeWith], don't pass it.
 */
class OnGloballyPositionedModifier(
    val merged: Boolean = false,
    val onGloballyPositioned: (IntCoordinates) -> Unit
) : Modifier.Element<OnGloballyPositionedModifier> {
    override fun mergeWith(other: OnGloballyPositionedModifier): OnGloballyPositionedModifier =
        OnGloballyPositionedModifier(merged = true) { position ->
            if (!other.merged)
                onGloballyPositioned(position)
            other.onGloballyPositioned(position)
        }
}

/**
 * Calls [onGloballyPositioned] with the position of this composable on the screen. It is called every
 * frame, even if it did not move. When a parent moves, the new position arrives one frame later.
 */
fun Modifier.onGloballyPositioned(onGloballyPositioned: (IntCoordinates) -> Unit) =
    this then OnGloballyPositionedModifier(onGloballyPositioned = onGloballyPositioned)
