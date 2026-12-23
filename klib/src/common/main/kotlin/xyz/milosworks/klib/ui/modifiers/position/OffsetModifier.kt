package xyz.milosworks.klib.ui.modifiers.position

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.layout.primitive.IntOffset
import xyz.milosworks.klib.ui.modifiers.core.LayoutChangingModifier
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/**
 * Moves the composable without changing the space it takes. See `Modifier.offset`. If there are several,
 * they are added up.
 */
data class OffsetModifier(val offset: IntOffset) : Modifier.Element<OffsetModifier>, LayoutChangingModifier {
    override fun mergeWith(other: OffsetModifier): OffsetModifier = other

    override fun modifyPosition(offset: IntOffset): IntOffset = offset + this.offset
}

/**
 * Moves this composable without changing the space it takes, so the others stay where they were.
 *
 * @param x In pixels. Positive is right, negative is left.
 * @param y In pixels. Positive is down, negative is up.
 */
@Stable
fun Modifier.offset(x: Int = 0, y: Int = 0): Modifier = this then OffsetModifier(IntOffset(x, y))
