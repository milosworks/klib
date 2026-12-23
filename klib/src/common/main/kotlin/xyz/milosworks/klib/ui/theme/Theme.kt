package xyz.milosworks.klib.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import xyz.milosworks.klib.KLib
import xyz.milosworks.klib.resourcepacks.SerializationReloadListener
import xyz.milosworks.klib.serialization.SerializationManager
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.util.div
import xyz.milosworks.klib.util.get
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.resources.PreparableReloadListener
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.util.profiling.ProfilerFiller

/** The modes klib has, for [Theme]. [DEFAULT] is also the variant of a widget that is not given one. */
object ThemeVariants {
    /** The light mode. */
    const val DEFAULT = ""

    /** The dark mode. */
    const val DARK = "dark"
}

/**
 * The modes that a theme has. It goes in `assets/<namespace>/klib_themes/<type>.theme.json`, and it is
 * optional. Without it, a widget that has no file for the mode uses the one of the light mode.
 *
 * ### Example
 * ```json
 * {
 *   "variants": ["", "dark"],
 *   "default_variant": "",
 *   "aliases": { "night": "dark" }
 * }
 * ```
 *
 * @property variants The names of the modes. The light one is `""`.
 * @property defaultVariant The mode that is used when the one that was asked for is not in [variants].
 * @property aliases Other names for the modes.
 */
@Serializable
data class ThemeManifest(
    val variants: Set<String> = setOf(ThemeVariants.DEFAULT),
    @SerialName("default_variant") val defaultVariant: String = ThemeVariants.DEFAULT,
    val aliases: Map<String, String> = emptyMap(),
)

/** Loads the [ThemeManifest] files. klib already registers it. */
class ThemeManifestResourceListener :
    SerializationReloadListener<ThemeManifest>(
        format = SerializationManager.json,
        serializer = ThemeManifest.serializer(),
        directory = "klib_themes",
        fileExtension = ".theme.json",
    ),
    PreparableReloadListener {

    companion object {
        internal val MANIFESTS = mutableMapOf<ResourceLocation, ThemeManifest>()

        /**
         * Returns the mode that is used when [requestedMode] is asked for, according to the [ThemeManifest] of the
         * theme. If it has none, it is the same one.
         */
        fun resolveMode(namespace: String, type: String, requestedMode: String): String {
            val key = namespace[type.ifEmpty { "default" }]
            val manifest = MANIFESTS[key] ?: return requestedMode
            val canonical = manifest.aliases[requestedMode] ?: requestedMode
            return if (canonical in manifest.variants) canonical else manifest.defaultVariant
        }
    }

    /** Replaces the manifests with the ones that were just loaded. */
    override fun apply(
        prepared: Map<ResourceLocation, ThemeManifest>,
        resourceManager: ResourceManager,
        profiler: ProfilerFiller,
    ) {
        MANIFESTS.clear()
        MANIFESTS.putAll(prepared)
    }
}

/**
 * The theme of the widgets. [Theme] sets it, and [LocalTheme] has the current one.
 *
 * @property mode The mode, for example [ThemeVariants.DARK].
 * @property type The style. klib has `"java"` and `"bedrock"`. The second one only has the surface, the button
 *   and the switch, so the rest of the widgets look like `"java"`.
 * @property darkTextColor The color of the text on light backgrounds.
 * @property lightTextColor The color of the text on dark backgrounds. A text that is not given a color uses it.
 * @property namespace The namespace where the theme files are.
 * @property fallback The theme for the widgets that this one doesn't have.
 * @property surfaceTextColor The color of the text on a panel or a dialog. In the dark mode, [Theme] uses
 *   [lightTextColor].
 */
@Immutable
data class ThemeData(
    val mode: String,
    val type: String,
    val darkTextColor: KColor,
    val lightTextColor: KColor,
    val namespace: String = KLib.ID,
    val fallback: ThemeData? = null,
    val surfaceTextColor: KColor = darkTextColor,
) {
    val resolvedMode: String
        get() = ThemeManifestResourceListener.resolveMode(namespace, type, mode)

    /**
     * Finds the theme of a composable. Themes registered from code go before the ones from resource packs.
     * In both, the one for the current mode goes before the default one. If there is none it looks in
     * [fallback], and without one, in the `"java"` style.
     *
     * @param composable The name of the composable, for example `"button"`.
     * @throws IllegalStateException If neither this theme nor [fallback] has it.
     */
    fun getComposableTheme(composable: String): ComposableThemeSource =
        findComposableTheme(composable)
            ?: fallback?.getComposableTheme(composable)
            ?: copy(type = "java").findComposableTheme(composable)
            ?: throw IllegalStateException(
                "No theme found for composable \"$composable\" (namespace=$namespace, type=$type, mode=$resolvedMode)"
            )

    private fun findComposableTheme(composable: String): ComposableThemeSource? {
        val mode = resolvedMode
        val modeLocation =
            if (mode.isNotEmpty()) composableThemeLocation(namespace, type, mode, composable) else null
        val baseLocation = composableThemeLocation(namespace, type, composable)

        modeLocation?.let(DrawableThemeRegistry::get)?.let { return it }
        DrawableThemeRegistry.get(baseLocation)?.let { return it }

        modeLocation?.let { ThemeResourceListener.COMPOSABLES[it] }?.let { return it }
        return ThemeResourceListener.COMPOSABLES[baseLocation]
    }
}

/** The current [ThemeData]. Outside of a [Theme], it is the `"java"` one of klib in light mode. */
val LocalTheme = compositionLocalOf { ThemeData(ThemeVariants.DEFAULT, "java", KColor.DARK_GRAY, KColor.WHITE, KLib.ID) }

/** Returns the location of the theme of a widget, for example `klib:java/button`. */
@Suppress("NOTHING_TO_INLINE")
inline fun composableThemeLocation(
    namespace: String,
    type: String,
    composable: String,
): ResourceLocation = if (type.isNotEmpty()) namespace[type] / composable else namespace[composable]

/** Returns the location of the theme of a widget for a mode, for example `klib:java/dark/button`. */
@Suppress("NOTHING_TO_INLINE")
inline fun composableThemeLocation(
    namespace: String,
    type: String,
    mode: String,
    composable: String,
): ResourceLocation {
    var ret = namespace[composable]
    if (mode.isNotEmpty()) ret = mode / ret
    if (type.isNotEmpty()) ret = type / ret
    return ret
}

/**
 * Changes the theme of the widgets inside [content]. The parameters are explained in [ThemeData].
 *
 * ### Example
 * ```kotlin
 * Theme(mode = ThemeVariants.DARK) {
 *     Panel {
 *         Text(Component.literal("A dark panel"))
 *     }
 * }
 * ```
 */
@Composable
fun Theme(
    mode: String = ThemeVariants.DEFAULT,
    type: String = "java",
    darkTextColor: KColor = KColor.DARK_GRAY,
    lightTextColor: KColor = KColor.WHITE,
    namespace: String = KLib.ID,
    fallback: ThemeData? = null,
    surfaceTextColor: KColor = if (mode == ThemeVariants.DARK) lightTextColor else darkTextColor,
    content: @Composable () -> Unit,
) = CompositionLocalProvider(
    LocalTheme provides ThemeData(mode, type, darkTextColor, lightTextColor, namespace, fallback, surfaceTextColor)
) { content() }

/** Changes the theme of the widgets inside [content] to [data]. */
@Composable
fun Theme(data: ThemeData, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalTheme provides data) { content() }
