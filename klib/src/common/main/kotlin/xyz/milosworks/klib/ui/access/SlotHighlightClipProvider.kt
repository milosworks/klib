package xyz.milosworks.klib.ui.access

import xyz.milosworks.klib.ui.layout.primitive.IntRect

/**
 * A container screen that cuts the highlight of its slots, the one that vanilla draws on the slot under the mouse. It
 * is for slots that can be partly hidden, like the ones inside a
 * [Scrollable][xyz.milosworks.klib.ui.composables.containers.Scrollable].
 *
 * The `AbstractContainerScreenMixin` of each loader calls it before drawing the highlight.
 * [ComposeContainerScreen][xyz.milosworks.klib.ui.base.ComposeContainerScreen] already implements it.
 */
interface SlotHighlightClipProvider {
    /**
     * Returns the part of the slot that is visible, in pixels of the screen, or `null` to not draw the highlight.
     *
     * @param x The `x` of the slot, counted from the left side of the menu and not of the screen.
     * @param y The `y` of the slot, counted from the top of the menu and not of the screen.
     */
    fun slotHighlightClipRect(x: Int, y: Int): IntRect?
}
