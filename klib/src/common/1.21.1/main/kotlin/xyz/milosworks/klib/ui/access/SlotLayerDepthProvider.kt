package xyz.milosworks.klib.ui.access

import net.minecraft.world.inventory.Slot

/**
 * A container screen that chooses the depth (`z`) of each slot. It is for screens with several layers, so that a dialog
 * covers the items of the slots that are below it. If [slotRenderLayerOffset] returns `null`, the slot is drawn at the
 * depth of vanilla.
 *
 * The `AbstractContainerScreenMixin` of each loader calls it before drawing each slot.
 * [ComposeContainerScreen][xyz.milosworks.klib.ui.base.ComposeContainerScreen] already implements it.
 */
interface SlotLayerDepthProvider {
    fun slotRenderLayerOffset(slot: Slot): Float? = null
}
