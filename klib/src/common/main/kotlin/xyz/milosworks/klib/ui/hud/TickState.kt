package xyz.milosworks.klib.ui.hud

import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalHudTicks = staticCompositionLocalOf<IntState> {
    error("No tick source provided. Are you inside a HUD?")
}

/**
 * Reads a value from the game every tick and recomposes when it changes. Only works inside a HUD. Use it
 * for things that are not Compose state, like the health of the player.
 *
 * **Note:** Get the player and the level inside [calculation], because the game replaces them when the
 * player respawns or changes dimension.
 *
 * ### Example
 * ```kotlin
 * val health by rememberTickState { minecraftClient.player?.health ?: 0f }
 * ```
 */
@Composable
fun <T> rememberTickState(calculation: () -> T): State<T> {
    val ticks = LocalHudTicks.current
    val currentCalculation by rememberUpdatedState(calculation)
    return remember(ticks) {
        derivedStateOf {
            ticks.intValue
            currentCalculation()
        }
    }
}
