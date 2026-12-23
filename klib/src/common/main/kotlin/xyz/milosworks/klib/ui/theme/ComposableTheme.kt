package xyz.milosworks.klib.ui.theme

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.resources.PreparableReloadListener
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.util.profiling.ProfilerFiller
import xyz.milosworks.klib.KLib
import xyz.milosworks.klib.resourcepacks.SerializationReloadListener
import xyz.milosworks.klib.serialization.SerializationManager
import xyz.milosworks.klib.serialization.serializers.SResourceLocation
import xyz.milosworks.klib.ui.composables.theme.TextureStates
import xyz.milosworks.klib.ui.layout.primitive.Size

/** How a widget looks in one of its states, for example with the mouse over it. */
@Serializable
sealed interface ThemeState {
    /**
     * The texture. It can be a sprite from `textures/gui/sprites`, like `klib:java/button`, or the path of an
     * image, like `mymod:textures/gui/widgets.png`. Only an image uses [textureSize], [u] and [v].
     */
    val texture: SResourceLocation

    /** The size of the whole image, in pixels. */
    @SerialName("texture_size")
    val textureSize: Size

    /** How many pixels there are from the left of the image to the part that is drawn. */
    val u: Int

    /** How many pixels there are from the top of the image to the part that is drawn. */
    val v: Int
}

/**
 * The texture of a state and its size. A sprite takes the size of the widget, and an image is always drawn
 * at [width] by [height]. Unless the sprite is nine-slice, it is also the minimum size of the widget.
 *
 * @property uWidth The width of the part of the image that is drawn.
 * @property vHeight The height of the part of the image that is drawn.
 */
@Serializable
data class SimpleThemeState(
    override val texture: SResourceLocation,
    @SerialName("texture_size") override val textureSize: Size,
    override val u: Int = 0,
    override val v: Int = 0,
    val width: Int,
    val height: Int,
    @SerialName("u_width") val uWidth: Int,
    @SerialName("v_height") val vHeight: Int,
) : ThemeState

/** The states of a variant of a widget, by their name. */
@Serializable
data class StatefulTheme(val states: Map<String, ThemeState>)

/**
 * What a theme file has, before filling in what its states leave out. [ThemeResourceListener] turns it into
 * a [ComposableTheme].
 */
@Serializable
data class RawComposableTheme(
    val states: Map<String, RawThemeState> = emptyMap(),
    val variants: Map<String, Map<String, RawThemeState>> = emptyMap(),
)

/** A state in a theme file. What it leaves out is taken from the `default` state of the widget. */
@Serializable
data class RawThemeState(
    val texture: String? = null,
    @SerialName("texture_size") val textureSize: Size? = null,
    val u: Int? = null,
    val v: Int? = null,
    val width: Int? = null,
    val height: Int? = null,
    @SerialName("u_width") val uWidthSnake: Int? = null,
    @SerialName("v_height") val vHeightSnake: Int? = null,
    val uWidth: Int? = null,
    val vHeight: Int? = null,
)

@Serializable
private data class GuiTextureMetadata(
    val gui: GuiMetadataSection? = null,
)

@Serializable
private data class GuiMetadataSection(
    val scaling: GuiScalingMetadata? = null,
)

@Serializable
private data class GuiScalingMetadata(
    val type: String? = null,
)

/**
 * The theme of a widget, like the button or the slot, loaded from a resource pack. [ThemeResourceListener]
 * explains how to write its file.
 *
 * @property isNineslice Whether the sprite of the `default` state is nine-slice, so it can have any size.
 * @property states How the widget looks in each state, by its name. It always has `default`.
 * @property variants Other looks of the same widget, by their name. For example, the surface has `inset`.
 */
@Serializable
data class ComposableTheme(
    val isNineslice: Boolean = false,
    val states: Map<String, ThemeState>,
    val variants: Map<String, StatefulTheme> = emptyMap(),
) : ComposableThemeSource {
    companion object {
        /**
         * Returns the theme at [loc], for example `klib:java/button`.
         *
         * @throws IllegalStateException If there is none.
         */
        operator fun get(loc: ResourceLocation): ComposableTheme =
            ThemeResourceListener.COMPOSABLES[loc]
                ?: throw IllegalStateException("No theme found for composable: $loc")
    }

    /**
     * Returns how the widget looks in a state. If the variant doesn't have it, it is the one from [states], and
     * if that doesn't have it either, it is `default`.
     */
    @Suppress("NOTHING_TO_INLINE")
    inline fun getState(stateName: String, variantName: String): ThemeState =
        variants[variantName]?.states?.get(stateName)
            ?: states[stateName]
            ?: states[TextureStates.DEFAULT]!!

    /** Returns what draws the state that [getState] finds. */
    override fun getPainter(stateName: String, variantName: String): Painter {
        val state = getState(stateName, variantName)
        val intrinsicSize = if (isNineslice) null
        else (state as? SimpleThemeState)?.let { Size(it.width, it.height) }
        return SpritePainter(state, intrinsicSize)
    }

    /** Whether the variant or [states] have that state. */
    override fun hasState(stateName: String, variantName: String?): Boolean =
        (variantName?.let { variants[it] }?.states?.get(stateName) ?: states[stateName]) != null
}

/**
 * Loads the themes of the widgets. klib already registers it, so a mod or a resource pack only needs the
 * files. The theme of a widget goes in `assets/<namespace>/klib_themes/<type>/<widget>.json`, and the one for
 * a mode in `<type>/<mode>/<widget>.json`. The `default` state needs everything in the example. The other
 * states and the variants only need what is different.
 *
 * ### Example
 * ```json
 * {
 *   "states": {
 *     "default": {
 *       "texture": "mymod:button",
 *       "texture_size": { "width": 64, "height": 64 },
 *       "width": 64,
 *       "height": 20
 *     },
 *     "hovered": { "texture": "mymod:button_hovered" }
 *   },
 *   "variants": {
 *     "red": {
 *       "default": { "texture": "mymod:red_button" },
 *       "hovered": { "texture": "mymod:red_button_hovered" }
 *     }
 *   }
 * }
 * ```
 */
class ThemeResourceListener :
    SerializationReloadListener<RawComposableTheme>(
        format = SerializationManager.json,
        serializer = RawComposableTheme.serializer(),
        directory = "klib_themes",
        fileExtension = ".json",
    ),
    PreparableReloadListener {

    companion object {
        /** The themes that are loaded, by their location. */
        internal val COMPOSABLES = mutableMapOf<ResourceLocation, ComposableTheme>()
    }

    /** Skips the [ThemeManifest] files. [ThemeManifestResourceListener] loads those. */
    override fun shouldLoadResource(fileLocation: ResourceLocation): Boolean =
        !fileLocation.path.endsWith(".theme.json")

    override fun apply(
        objs: Map<ResourceLocation, RawComposableTheme>,
        resourceManager: ResourceManager,
        profiler: ProfilerFiller,
    ) {
        COMPOSABLES.clear()
        for ((location, root) in objs) {
            if (location.path.endsWith(".theme")) continue
            try {
                val statesObj = root.states
                if (statesObj.isEmpty()) {
                    throw IllegalStateException("Theme must have a valid states object: $location")
                }
                val defaultObj = statesObj[TextureStates.DEFAULT]
                    ?: throw IllegalStateException("Theme must have a \"default\" state: $location")

                val defaultState = parseSimple(location, "default", defaultObj)

                val states = mutableMapOf<String, ThemeState>()
                for ((name, stateEl) in statesObj) {
                    states[name] = parseSimple(location, name, stateEl, defaultState)
                }

                val variants = mutableMapOf<String, StatefulTheme>()
                root.variants.forEach { (variantName, variantEl) ->
                    val vs = mutableMapOf<String, ThemeState>()
                    variantEl.forEach { (sName, sEl) ->
                        vs[sName] = parseSimple(location, sName, sEl, defaultState)
                    }
                    variants[variantName] = StatefulTheme(vs)
                }

                val isNineslice = resourceManager.isNineSliceTexture(defaultState.texture)
                COMPOSABLES[location] = ComposableTheme(isNineslice, states, variants)
                KLib.LOGGER.info(
                    "Theme \"{}\" loaded ({} states, {} variants, nineslice={})",
                    location, states.size, variants.size, isNineslice,
                )
            } catch (e: Exception) {
                KLib.LOGGER.warn("Error processing theme at {}: {}", location, e.message, e)
            }
        }
    }

    private data class BaseFields(
        val texture: ResourceLocation,
        val textureSize: Size,
        val u: Int,
        val v: Int,
    )

    private fun baseFields(loc: ResourceLocation, name: String, el: RawThemeState, default: ThemeState?): BaseFields {
        val texture = el.texture?.let { ResourceLocation.parse(it) }
            ?: default?.texture
            ?: throw IllegalStateException("Missing texture for state \"$name\" in: $loc")
        val textureSize = el.textureSize
            ?: default?.textureSize
            ?: throw IllegalStateException("Missing texture_size for state \"$name\" in: $loc")
        return BaseFields(
            texture = texture,
            textureSize = textureSize,
            u = el.u ?: default?.u ?: 0,
            v = el.v ?: default?.v ?: 0,
        )
    }

    private fun parseSimple(loc: ResourceLocation, name: String, el: RawThemeState, default: SimpleThemeState? = null): SimpleThemeState {
        val base = baseFields(loc, name, el, default)
        val width = el.width ?: default?.width ?: throw IllegalStateException("Missing width for state \"$name\" in: $loc")
        val height = el.height ?: default?.height ?: throw IllegalStateException("Missing height for state \"$name\" in: $loc")
        return SimpleThemeState(
            base.texture,
            base.textureSize,
            base.u,
            base.v,
            width, height,
            el.uWidthSnake ?: el.uWidth ?: default?.uWidth ?: width,
            el.vHeightSnake ?: el.vHeight ?: default?.vHeight ?: height,
        )
    }

    private fun ResourceManager.isNineSliceTexture(texture: ResourceLocation): Boolean {
        val candidates = if (texture.path.startsWith("textures/") && texture.path.endsWith(".png")) {
            listOf(ResourceLocation.fromNamespaceAndPath(texture.namespace, "${texture.path}.mcmeta"))
        } else {
            listOf(
                ResourceLocation.fromNamespaceAndPath(texture.namespace, "textures/gui/sprites/${texture.path}.png.mcmeta"),
                ResourceLocation.fromNamespaceAndPath(texture.namespace, "textures/${texture.path}.png.mcmeta"),
            )
        }

        for (candidate in candidates) {
            val resource = getResource(candidate).orElse(null) ?: continue
            try {
                resource.openAsReader().use { reader ->
                    val metadata = SerializationManager.json.decodeFromString<GuiTextureMetadata>(reader.readText())
                    val type = metadata.gui?.scaling?.type
                    if (type == "nine_slice") return true
                }
            } catch (_: Exception) {
                // broken file, try the next one
            }
        }
        return false
    }
}
