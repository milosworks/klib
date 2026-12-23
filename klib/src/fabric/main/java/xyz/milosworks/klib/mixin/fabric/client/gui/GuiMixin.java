package xyz.milosworks.klib.mixin.fabric.client.gui;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.LayeredDraw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import xyz.milosworks.klib.ui.hud.HudHost;
import xyz.milosworks.klib.ui.hud.VanillaHudLayer;

/**
 * Makes room for klib's HUDs between the layers of the vanilla one.
 *
 * <p>NeoForge has an event for this; on 1.21.1 Fabric API only has a callback that fires after the
 * whole HUD, above the chat and the debug screen.
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Unique
    private int klib$addedLayers;

    /**
     * Every match has to apply: the position of a call is the only thing telling which layer it
     * adds, so a missing one would shift all those after it.
     */
    @ModifyArg(
        method = "<init>",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/LayeredDraw;add(Lnet/minecraft/client/gui/LayeredDraw$Layer;)Lnet/minecraft/client/gui/LayeredDraw;"),
        require = 15
    )
    private LayeredDraw.Layer klib$insertHudSlots(LayeredDraw.Layer layer) {
        int slot = klib$slotOf(klib$addedLayers++);
        int last = VanillaHudLayer.SubtitleOverlay.ordinal();
        return (guiGraphics, deltaTracker) -> {
            HudHost.INSTANCE.render(slot, guiGraphics, deltaTracker);
            layer.render(guiGraphics, deltaTracker);
            if (slot == last) HudHost.INSTANCE.render(last + 1, guiGraphics, deltaTracker);
        };
    }

    // the sleep overlay is added last even though it goes in the middle
    @Unique
    private static int klib$slotOf(int added) {
        int sleep = VanillaHudLayer.SleepOverlay.ordinal();
        if (added < sleep) return added;
        return added < VanillaHudLayer.SubtitleOverlay.ordinal() ? added + 1 : sleep;
    }
}
