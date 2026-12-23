package xyz.milosworks.klib.ui.composables.theme

import xyz.milosworks.klib.ui.theme.ComposableThemeSource

/**
 * Picks which state of a theme a widget is drawn with, depending on whether it is hovered, pressed,
 * checked or disabled.
 *
 * ### Example
 * ```kotlin
 * val stateKey = WidgetState.resolve(
 *     composableTheme, variant,
 *     WidgetState.clicked(checked), WidgetState.hovered(hovered),
 *     enabled = enabled,
 * )
 * node.renderState = stateKey
 * guiGraphics.drawPainter(composableTheme.getPainter(stateKey, variant), x, y, node.width, node.height)
 * ```
 */
object WidgetState {
    /** One of the states of a widget, and whether it is [active] right now. */
    data class Axis(val name: String, val active: Boolean)

    /** For when the pointer is over the widget. See [TextureStates.HOVERED]. */
    fun hovered(active: Boolean) = Axis(TextureStates.HOVERED, active)

    /** For things like a pressed button, a checked box or a selected tab. See [TextureStates.CLICKED]. */
    fun clicked(active: Boolean) = Axis(TextureStates.CLICKED, active)

    /**
     * Returns the most specific state that [theme] has. With [clicked] and [hovered] active it tries
     * `clicked_and_hovered`, then `clicked`, then `hovered`. If the theme has none of them it returns
     * [TextureStates.DEFAULT].
     *
     * @param axes The states of the widget, the most important one first.
     * @param enabled When `false`, [TextureStates.DISABLED] is used if the theme has it.
     */
    fun resolve(theme: ComposableThemeSource, variant: String, vararg axes: Axis, enabled: Boolean = true): String {
        if (!enabled && theme.hasState(TextureStates.DISABLED, variant)) return TextureStates.DISABLED

        val active = axes.filter { it.active }
        if (active.isEmpty()) return TextureStates.DEFAULT

        val compositeKey = active.joinToString("_and_") { it.name }
        if (theme.hasState(compositeKey, variant)) return compositeKey

        active.forEach { axis ->
            if (theme.hasState(axis.name, variant)) return axis.name
        }

        return TextureStates.DEFAULT
    }
}
