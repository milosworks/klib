package xyz.milosworks.klib.ui.hud

import androidx.compose.runtime.Immutable

/**
 * The layers of the vanilla HUD, in the order they are drawn. Only the ones that exist on both loaders are here, so
 * [Hotbar] also has the health, the armor, the food, the air and the experience bar.
 */
enum class VanillaHudLayer {
    /** Full-screen effects: vignette, spyglass, pumpkin, powder snow and portal. */
    CameraOverlays,
    Crosshair,
    Hotbar,

    /** The number of the level. The experience bar is in [Hotbar]. */
    ExperienceLevel,

    /** The status effect icons in the top right corner. */
    Effects,
    BossOverlay,

    /** The fade to black while sleeping. */
    SleepOverlay,
    DemoOverlay,

    /** The F3 screen. */
    DebugOverlay,
    ScoreboardSidebar,

    /** The action bar message above the hotbar. */
    OverlayMessage,
    Title,
    Chat,
    TabList,
    SubtitleOverlay,
}

/**
 * When a HUD is drawn, before or after one of the vanilla layers. If several have the same placement, they are drawn in
 * the order they were registered, so the last one is on top.
 */
@Immutable
@JvmInline
value class HudPlacement private constructor(internal val slot: Int) {
    companion object {
        /** Over the hotbar and boss bars, under the debug screen, titles and chat. */
        val Default = below(VanillaHudLayer.SleepOverlay)

        /** Drawn right after [layer], so the HUD covers it. */
        fun above(layer: VanillaHudLayer) = HudPlacement(layer.ordinal + 1)

        /** Drawn right before [layer], so [layer] covers the HUD. */
        fun below(layer: VanillaHudLayer) = HudPlacement(layer.ordinal)
    }
}
