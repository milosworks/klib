package xyz.milosworks.klib.config

import xyz.milosworks.klib.ui.util.KColor

/**
 * The colors of the text in the screen of a [ClientConfig].
 *
 * @property title The title.
 * @property label The name of each option.
 * @property description The descriptions of the mod and of each option.
 */
data class ConfigColors(val title: KColor, val label: KColor, val description: KColor)
