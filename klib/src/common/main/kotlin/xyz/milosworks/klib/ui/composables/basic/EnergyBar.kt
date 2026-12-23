package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.Composable
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.transfer.KEnergyStorage

/**
 * A bar that shows how much energy there is.
 *
 * @param capacity The most energy there can be. With 0 the bar is empty.
 * @param direction Which way it fills up.
 * @param fillColor Color of the energy, in ARGB.
 * @param variant Variant of the `"energy_bar"` theme to draw it with.
 */
@Composable
fun EnergyBar(
    energy: Long,
    capacity: Long,
    modifier: Modifier = Modifier,
    direction: ProgressDirection = ProgressDirection.BOTTOM_TO_TOP,
    fillColor: Int = 0xFFFF5C33.toInt(),
    variant: String = ThemeVariants.DEFAULT,
) {
    val fraction = if (capacity <= 0L) 0f else (energy.toDouble() / capacity.toDouble()).toFloat().coerceIn(0f, 1f)
    ThemedFillBar("energy_bar", fraction, modifier, direction, fillColor, variant)
}

/**
 * Shows the energy of [storage]. The storage is not Compose state, so the bar only changes when something
 * else recomposes it.
 */
@Composable
fun EnergyBar(
    storage: KEnergyStorage,
    modifier: Modifier = Modifier,
    direction: ProgressDirection = ProgressDirection.BOTTOM_TO_TOP,
    fillColor: Int = 0xFFFF5C33.toInt(),
    variant: String = ThemeVariants.DEFAULT,
) = EnergyBar(storage.getStoredAmount(), storage.getCapacity(), modifier, direction, fillColor, variant)
