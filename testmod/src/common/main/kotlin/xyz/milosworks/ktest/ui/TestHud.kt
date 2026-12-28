package xyz.milosworks.ktest.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import xyz.milosworks.klib.ui.animation.animateFloatAsState
import xyz.milosworks.klib.ui.composables.basic.Item
import xyz.milosworks.klib.ui.composables.basic.ProgressBar
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.hud.HideVanillaHud
import xyz.milosworks.klib.ui.hud.HudPlacement
import xyz.milosworks.klib.ui.hud.HudRegistry
import xyz.milosworks.klib.ui.hud.VanillaHudLayer
import xyz.milosworks.klib.ui.hud.VanillaHudPart
import xyz.milosworks.klib.ui.hud.rememberTickState
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.appearance.background
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.fillMaxSize
import xyz.milosworks.klib.ui.modifiers.layout.size
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.modifiers.position.offset
import xyz.milosworks.klib.ui.modifiers.position.padding.padding
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.util.minecraftClient
import xyz.milosworks.ktest.KTest

/**
 * Registers a HUD with the health and the item in the hand of the player, and four texts to test [HudPlacement]. Two
 * are next to the hotbar and two next to the chat, and in each pair one is drawn below it and the other one above.
 * While the player sneaks, there is no hotbar and no experience.
 */
internal fun registerTestHuds() {
    HudRegistry.register(KTest["status"]) { StatusHud() }

    HudRegistry.register(KTest["below_hotbar"], HudPlacement.below(VanillaHudLayer.Hotbar)) {
        Tag("below", Alignment.BottomCenter, x = -70, y = -14)
    }
    HudRegistry.register(KTest["above_hotbar"], HudPlacement.above(VanillaHudLayer.Hotbar)) {
        Tag("above", Alignment.BottomCenter, x = -30, y = -14)
    }
    HudRegistry.register(KTest["below_chat"], HudPlacement.below(VanillaHudLayer.Chat)) {
        Tag("below", Alignment.BottomStart, x = 30, y = -42)
    }
    HudRegistry.register(KTest["above_chat"], HudPlacement.above(VanillaHudLayer.Chat)) {
        Tag("above", Alignment.BottomStart, x = 70, y = -42)
    }

    HudRegistry.register(KTest["sneak"]) {
        val sneaking by rememberTickState { minecraftClient.player?.isShiftKeyDown == true }
        if (sneaking) {
            HideVanillaHud(VanillaHudPart.Hotbar)
            HideVanillaHud(VanillaHudPart.Experience)
        }
    }
}

@Composable
private fun StatusHud() {
    val health by rememberTickState { minecraftClient.player?.health ?: 0f }
    val maxHealth by rememberTickState { minecraftClient.player?.maxHealth ?: 1f }
    val held by rememberTickState { minecraftClient.player?.mainHandItem ?: ItemStack.EMPTY }

    Box(modifier = Modifier.fillMaxSize().padding(8)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Item(held, showTooltip = true, modifier = Modifier.size(16))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(Component.literal("HP ${health.toInt()} / ${maxHealth.toInt()}"))
                ProgressBar(progress = animateFloatAsState(health / maxHealth).value, modifier = Modifier.width(80))
            }
        }
    }
}

@Composable
private fun Tag(label: String, alignment: Alignment, x: Int, y: Int) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = alignment) {
        Text(
            Component.literal(label),
            modifier = Modifier.offset(x, y).background(KColor.RED).padding(2),
        )
    }
}
