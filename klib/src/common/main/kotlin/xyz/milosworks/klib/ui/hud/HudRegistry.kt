package xyz.milosworks.klib.ui.hud

import androidx.compose.runtime.Composable
import net.minecraft.resources.ResourceLocation
import java.util.concurrent.CopyOnWriteArrayList

internal class HudEntry(
    val id: ResourceLocation,
    val placement: HudPlacement,
    val content: @Composable () -> Unit,
)

/**
 * Your own HUDs, drawn over the game while the player is in a world. Add them with [register] on client init.
 *
 * A HUD has the whole screen, and starts in its top left corner. It is composed when the player joins a world and
 * removed when the player leaves, so what is in a `remember` is lost. F1 hides it with the rest of the HUD.
 *
 * It doesn't get the mouse or the keys, and it can't open modals. For that use a
 * [ComposeScreen][xyz.milosworks.klib.ui.base.ComposeScreen].
 *
 * ### Example
 * ```kotlin
 * HudRegistry.register(MyMod.MOD["health"]) {
 *     val health by rememberTickState { minecraftClient.player?.health ?: 0f }
 *
 *     Box(modifier = Modifier.fillMaxSize().padding(8), contentAlignment = Alignment.TopEnd) {
 *         Text(Component.literal("HP $health"))
 *     }
 * }
 * ```
 *
 * @see rememberTickState
 * @see HideVanillaHud
 */
object HudRegistry {
    // NeoForge runs client setup in several threads
    internal val entries = CopyOnWriteArrayList<HudEntry>()

    /**
     * Adds [content] as a HUD.
     *
     * @param id The id of the HUD. Each one needs a different id.
     * @param placement Which vanilla layers it covers, and which ones cover it.
     * @throws IllegalArgumentException If [id] is already registered.
     */
    @Synchronized
    fun register(
        id: ResourceLocation,
        placement: HudPlacement = HudPlacement.Default,
        content: @Composable () -> Unit,
    ) {
        require(entries.none { it.id == id }) { "HUD already registered: $id" }
        entries += HudEntry(id, placement, content)
    }
}
