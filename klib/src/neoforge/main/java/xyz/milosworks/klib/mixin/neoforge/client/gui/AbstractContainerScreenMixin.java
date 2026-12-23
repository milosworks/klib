package xyz.milosworks.klib.mixin.neoforge.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import xyz.milosworks.klib.KLib;
import xyz.milosworks.klib.ui.access.SlotHighlightClipProvider;
import xyz.milosworks.klib.ui.access.SlotLayerDepthContext;
import xyz.milosworks.klib.ui.access.SlotLayerDepthProvider;
import xyz.milosworks.klib.ui.layout.primitive.IntRect;

/**
 * The NeoForge version of the mixin in Fabric.
 *
 * <p>NeoForge draws the item in {@code renderSlotContents}, and the highlight in a
 * {@code renderSlotHighlight} that also takes a color.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin<T extends AbstractContainerMenu> extends Screen implements MenuAccess<T> {
    @Unique
    private Float klib$slotDepthOverride;

    protected AbstractContainerScreenMixin(Component title) {
        super(title);
    }

    @ModifyArgs(method = "renderSlot", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
    private void klib$adjustSlotLayer(Args args, GuiGraphics guiGraphics, Slot slot) {
        float originalZ = args.<Float>get(2);
        float adjustedZ = originalZ;
        klib$slotDepthOverride = null;
        if (this instanceof SlotLayerDepthProvider provider) {
            Float custom = provider.slotRenderLayerOffset(slot);
            klib$slotDepthOverride = custom;
            if (custom != null) {
                adjustedZ = custom;
                KLib.LOGGER.debug("Adjusting slot layer depth for {} to {}", slot, custom);
            }
        }
        args.set(2, adjustedZ);
    }

    @Redirect(
        method = "renderSlotContents(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/inventory/Slot;Ljava/lang/String;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderItem(Lnet/minecraft/world/item/ItemStack;III)V")
    )
    private void klib$wrapSlotItemRender(GuiGraphics guiGraphics, ItemStack stack, int x, int y, int seed) {
        boolean pushed = false;
        if (klib$slotDepthOverride != null) {
            SlotLayerDepthContext.push(klib$slotDepthOverride);
            pushed = true;
        }
        try {
            guiGraphics.renderItem(stack, x, y, seed);
        } finally {
            if (pushed) {
                SlotLayerDepthContext.pop();
            }
            klib$slotDepthOverride = null;
        }
    }

    /** Clips the highlight of a slot to its visible part. */
    @Redirect(
        method = "renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;IIF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;IIII)V")
    )
    private void klib$clipSlotHighlight(GuiGraphics guiGraphics, int x, int y, int blitOffset, int color) {
        IntRect clip = null;
        if (this instanceof SlotHighlightClipProvider provider) {
            clip = provider.slotHighlightClipRect(x, y);
            if (clip == null) {
                return;
            }
        }
        if (clip != null) {
            guiGraphics.enableScissor(clip.getMinX(), clip.getMinY(), clip.getMaxX(), clip.getMaxY());
        }
        try {
            AbstractContainerScreen.renderSlotHighlight(guiGraphics, x, y, blitOffset, color);
        } finally {
            if (clip != null) {
                guiGraphics.disableScissor();
            }
        }
    }
}
