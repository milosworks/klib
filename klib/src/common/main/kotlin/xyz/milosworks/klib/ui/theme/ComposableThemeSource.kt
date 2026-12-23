package xyz.milosworks.klib.ui.theme

/**
 * The theme of a widget. It can be a [ComposableTheme], from a resource pack, or a [DrawableComposableTheme],
 * drawn with code. [ThemeData.getComposableTheme] finds it.
 */
interface ComposableThemeSource {
    /** Returns what draws the widget in a state, for example `hovered`. */
    fun getPainter(stateName: String, variantName: String): Painter

    /** Whether the theme has its own look for that state. Widgets use it to choose which one to draw. */
    fun hasState(stateName: String, variantName: String?): Boolean
}
