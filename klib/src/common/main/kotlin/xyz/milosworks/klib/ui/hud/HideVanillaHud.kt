package xyz.milosworks.klib.ui.hud

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/** The parts of the vanilla HUD that [HideVanillaHud] can hide. */
enum class VanillaHudPart {
    /** The slots with the items, also the one of the offhand. */
    Hotbar,

    /** The experience bar with its level, and what takes its place: the jump bar of a horse and the locator bar. */
    Experience,
}

/**
 * Hides a [part] of the vanilla HUD while it is in the composition. Only works inside a HUD. Use it when yours goes in
 * the same place.
 *
 * ### Example
 * ```kotlin
 * HudRegistry.register(MyMod.MOD["spells"], HudPlacement.above(VanillaHudLayer.Hotbar)) {
 *     val open by rememberTickState { MySpells.open }
 *
 *     if (open) {
 *         HideVanillaHud(VanillaHudPart.Hotbar)
 *         SpellBar()
 *     }
 * }
 * ```
 */
@Composable
fun HideVanillaHud(part: VanillaHudPart) {
    DisposableEffect(part) {
        HudHost.hide(part)
        onDispose { HudHost.show(part) }
    }
}
