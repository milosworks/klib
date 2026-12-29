package xyz.milosworks.klib.neoforge

import net.minecraft.resources.ResourceLocation
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent
import net.neoforged.neoforge.client.gui.VanillaGuiLayers
import xyz.milosworks.klib.KLib
import xyz.milosworks.klib.ui.hud.HudHost
import xyz.milosworks.klib.ui.hud.VanillaHudLayer
import xyz.milosworks.klib.ui.hud.VanillaHudPart
import xyz.milosworks.klib.util.get
import xyz.milosworks.klib.util.minecraftClient

private val VanillaHudLayer.location: ResourceLocation
    get() = when (this) {
        VanillaHudLayer.CameraOverlays -> VanillaGuiLayers.CAMERA_OVERLAYS
        VanillaHudLayer.Crosshair -> VanillaGuiLayers.CROSSHAIR
        VanillaHudLayer.Hotbar -> VanillaGuiLayers.HOTBAR
        VanillaHudLayer.ExperienceLevel -> VanillaGuiLayers.EXPERIENCE_LEVEL
        VanillaHudLayer.Effects -> VanillaGuiLayers.EFFECTS
        VanillaHudLayer.BossOverlay -> VanillaGuiLayers.BOSS_OVERLAY
        VanillaHudLayer.SleepOverlay -> VanillaGuiLayers.SLEEP_OVERLAY
        VanillaHudLayer.DemoOverlay -> VanillaGuiLayers.DEMO_OVERLAY
        VanillaHudLayer.DebugOverlay -> VanillaGuiLayers.DEBUG_OVERLAY
        VanillaHudLayer.ScoreboardSidebar -> VanillaGuiLayers.SCOREBOARD_SIDEBAR
        VanillaHudLayer.OverlayMessage -> VanillaGuiLayers.OVERLAY_MESSAGE
        VanillaHudLayer.Title -> VanillaGuiLayers.TITLE
        VanillaHudLayer.Chat -> VanillaGuiLayers.CHAT
        VanillaHudLayer.TabList -> VanillaGuiLayers.TAB_LIST
        VanillaHudLayer.SubtitleOverlay -> VanillaGuiLayers.SUBTITLE_OVERLAY
    }

// one layer per slot bc this runs before any HUD is registered
internal fun registerHudLayers(event: RegisterGuiLayersEvent) {
    for (layer in VanillaHudLayer.entries) {
        val slot = layer.ordinal
        event.registerBelow(layer.location, KLib["hud/$slot"]) { guiGraphics, deltaTracker ->
            HudHost.render(slot, guiGraphics, deltaTracker)
        }
    }

    val last = VanillaHudLayer.entries.size
    event.registerAbove(VanillaHudLayer.entries.last().location, KLib["hud/$last"]) { guiGraphics, deltaTracker ->
        HudHost.render(last, guiGraphics, deltaTracker)
    }
}

internal fun hideVanillaHud(event: RenderGuiLayerEvent.Pre) {
    val part = when (event.name) {
        // a spectator has their menu there, and that one stays
        VanillaGuiLayers.HOTBAR if minecraftClient.player?.isSpectator == false -> VanillaHudPart.Hotbar
        VanillaGuiLayers.EXPERIENCE_BAR, VanillaGuiLayers.EXPERIENCE_LEVEL, VanillaGuiLayers.JUMP_METER ->
            VanillaHudPart.Experience

        else -> return
    }
    if (HudHost.isHidden(part)) event.isCanceled = true
}
