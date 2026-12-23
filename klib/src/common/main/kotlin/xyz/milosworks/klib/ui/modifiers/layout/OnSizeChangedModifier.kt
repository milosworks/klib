package xyz.milosworks.klib.ui.modifiers.layout

import xyz.milosworks.klib.ui.layout.primitive.Size
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/**
 * Tells when the size of the composable changes. See `Modifier.onSizeChanged`.
 *
 * @property merged Only for [mergeWith], don't pass it.
 */
class OnSizeChangedModifier(
    val merged: Boolean = false,
    val onSizeChanged: (Size) -> Unit
) : Modifier.Element<OnSizeChangedModifier> {
    override fun mergeWith(other: OnSizeChangedModifier) = OnSizeChangedModifier(merged = true) { size ->
        if (!other.merged)
            onSizeChanged(size)
        other.onSizeChanged(size)
    }
}

/** Calls [onSizeChanged] when this composable gets its first size, and when it changes. */
fun Modifier.onSizeChanged(onSizeChanged: (Size) -> Unit) =
    this then OnSizeChangedModifier(onSizeChanged = onSizeChanged)
