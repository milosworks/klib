package xyz.milosworks.klib.ui.theme

import net.minecraft.resources.ResourceLocation

/**
 * A theme for a composable that is drawn with code. [paint] can run several times per frame, so create the
 * [Painter]s once and outside of it, like in the example.
 *
 * ### Example
 * ```kotlin
 * val klibTheme = ThemeData(ThemeVariants.DEFAULT, "java", KColor.DARK_GRAY, KColor.WHITE)
 * val idle = CustomPainter { guiGraphics { fill(x, y, x + width, y + height, KColor.DARK_GRAY.argb) } }
 * val held = CustomPainter { guiGraphics { fill(x, y, x + width, y + height, KColor.BLACK.argb) } }
 *
 * DrawableComposableTheme(fallback = { klibTheme.getComposableTheme("button") }) { stateName, _ ->
 *     when (stateName) {
 *         TextureStates.DEFAULT -> idle
 *         TextureStates.CLICKED -> held
 *         else -> null // the rest uses the fallback
 *     }
 * }
 * ```
 *
 * @param fallback Theme for the states where [paint] returns `null`. It is a lambda because themes are
 *   registered before the ones from resource packs are loaded.
 * @param paint Returns how to draw a state and variant, or `null` to use [fallback].
 */
class DrawableComposableTheme(
    private val fallback: (() -> ComposableThemeSource)? = null,
    private val paint: (stateName: String, variantName: String) -> Painter?,
) : ComposableThemeSource {

    override fun getPainter(stateName: String, variantName: String): Painter =
        paint(stateName, variantName)
            ?: fallback?.invoke()?.getPainter(stateName, variantName)
            ?: throw IllegalStateException(
                "No painter for state \"$stateName\" (variant \"$variantName\") and no fallback theme was set."
            )

    override fun hasState(stateName: String, variantName: String?): Boolean =
        paint(stateName, variantName ?: ThemeVariants.DEFAULT) != null
            || fallback?.invoke()?.hasState(stateName, variantName) == true
}

/**
 * The themes that are drawn with code. Register them on client init. They go before the ones from resource
 * packs, and stay when resources are reloaded.
 *
 * ### Example
 * ```kotlin
 * DrawableThemeRegistry.register(MyMod.ID, type = "java", composable = "button", theme = myButtonTheme)
 * ```
 */
object DrawableThemeRegistry {
    private val entries = mutableMapOf<ResourceLocation, DrawableComposableTheme>()

    /** Registers [theme] for one mode, for example [ThemeVariants.DARK]. */
    fun register(namespace: String, type: String, mode: String, composable: String, theme: DrawableComposableTheme) {
        entries[composableThemeLocation(namespace, type, mode, composable)] = theme
    }

    /** Registers [theme] for every mode, except the ones that have their own. */
    fun register(namespace: String, type: String, composable: String, theme: DrawableComposableTheme) {
        entries[composableThemeLocation(namespace, type, composable)] = theme
    }

    internal fun get(location: ResourceLocation): DrawableComposableTheme? = entries[location]
}
