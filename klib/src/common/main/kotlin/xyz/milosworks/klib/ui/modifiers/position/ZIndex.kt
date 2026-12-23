package xyz.milosworks.klib.ui.modifiers.position

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/** A modifier that specifies the z-index of a composable relative to its siblings. See `Modifier.zIndex`. */
data class ZIndexModifier(val zIndex: Float) : Modifier.Element<ZIndexModifier> {
    /** If a composable has more than one `zIndex`, the last one is used. */
    override fun mergeWith(other: ZIndexModifier): ZIndexModifier = other

    override fun toString(): String = "ZIndexModifier(zIndex=$zIndex)"
}

/**
 * Applies a z-index to the composable, affecting drawing and input order relative to its siblings.
 *
 * An element with a higher z-index will appear in front of a sibling element with a lower z-index, and with
 * the same one the last sibling is in front. The z-index is added to the one of its parent.
 *
 * @param zIndex The z-index value to apply, `0` by default.
 */
@Stable
fun Modifier.zIndex(zIndex: Float): Modifier = this then ZIndexModifier(zIndex)