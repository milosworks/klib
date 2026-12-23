package xyz.milosworks.klib.ui.modifiers.core

import xyz.milosworks.klib.ui.layout.primitive.IntOffset

/**
 * A modifier that changes where the composable goes or how big it can be, like
 * [offset][xyz.milosworks.klib.ui.modifiers.position.offset] and
 * [size][xyz.milosworks.klib.ui.modifiers.layout.size].
 */
interface LayoutChangingModifier {
    /**
     * Returns where the composable goes.
     *
     * @param offset Where its parent put it, with the changes of the modifiers before this one.
     */
    fun modifyPosition(offset: IntOffset): IntOffset = offset

    /**
     * Returns the limits for the size of the composable, with its padding.
     *
     * @param constraints The limits its parent gave it, with the changes of the modifiers before this one.
     */
    fun modifyLayoutConstraints(constraints: Constraints): Constraints = constraints

    /**
     * Returns the limits for the size of the content.
     *
     * @param constraints The limits of the composable, with the changes of the modifiers before this one.
     */
    fun modifyInnerConstraints(constraints: Constraints): Constraints = constraints
}
