package xyz.milosworks.ktest.ui.bedrock

import kotlin.math.roundToInt
import xyz.milosworks.klib.ui.modifiers.core.DrawScope
import xyz.milosworks.klib.ui.util.KColor

/**
 * Multiplies the red, the green and the blue by [factor], so more than `1f` makes the color lighter and less makes it
 * darker. The alpha doesn't change.
 */
fun KColor.gain(factor: Float): KColor = KColor(
    (red * factor).roundToInt().coerceIn(0, 255),
    (green * factor).roundToInt().coerceIn(0, 255),
    (blue * factor).roundToInt().coerceIn(0, 255),
    alpha,
)

/**
 * The colors of a raised surface. [of] gets them from the color of the face: the inner border is lighter,
 * the shadow is darker, and the border is always the same.
 */
data class SurfaceRoles(
    val surface: KColor,
    val innerBorder: KColor,
    val shadow: KColor,
    val border: KColor = BedrockRoles.BORDER,
) {
    companion object {
        /**
         * How much lighter the inner border is than the face, and [SHADOW_GAIN] is how much darker the shadow is. With
         * these two, the face of the buttons of AE2 gives almost the same border and shadow that they have.
         */
        const val INNER_GAIN = 1.25f
        const val SHADOW_GAIN = 0.57f

        /** How dark the face gets when it is disabled. */
        const val DISABLED_GAIN = 0.83f

        fun of(
            surface: KColor,
            innerBorder: KColor = surface.gain(INNER_GAIN),
            shadow: KColor = surface.gain(SHADOW_GAIN),
            border: KColor = BedrockRoles.BORDER,
        ): SurfaceRoles = SurfaceRoles(surface, innerBorder, shadow, border)
    }

    /** The same surface when it is disabled, darker and without the inner border. */
    fun disabled(): SurfaceRoles {
        val face = surface.gain(DISABLED_GAIN)
        return copy(surface = face, innerBorder = face)
    }
}

/**
 * The colors of the buttons of Applied Energistics 2 (AE2). The ones of the pressed and the disabled button are made
 * from them with [gain].
 */
object BedrockRoles {
    val BORDER = KColor.ofRgb(0x0A090E)
    val SURFACE = KColor.ofRgb(0x242631)

    /** The blue AE2 uses for hovered buttons. */
    val HIGHLIGHT = KColor.ofRgb(0x9CD3FF)

    val BUTTON = SurfaceRoles.of(SURFACE)
    val BUTTON_HOVERED = SurfaceRoles.of(HIGHLIGHT, innerBorder = KColor.ofRgb(0xDAFFFF), shadow = KColor.ofRgb(0x708CBA))
    val BUTTON_PRESSED = SurfaceRoles.of(HIGHLIGHT.gain(SurfaceRoles.SHADOW_GAIN))
    val BUTTON_DISABLED = BUTTON.disabled()
}

/** How tall the shadow is, in pixels. */
const val SHADOW_THICKNESS = 2

/**
 * Draws a raised surface: a border, another one inside it, the face, and a shadow along the bottom.
 *
 * @param press Pixels the face sinks. The shadow loses the same amount, so the bottom stays still.
 */
fun DrawScope.bedrockSurface(
    roles: SurfaceRoles,
    shadowThickness: Int = SHADOW_THICKNESS,
    press: Int = 0,
) {
    val t = y + press
    val b = y + height
    val r = x + width
    val band = (shadowThickness - press).coerceIn(0, (b - t - 4).coerceAtLeast(0))

    guiGraphics.fill(x, t, r, b, roles.border.argb)
    guiGraphics.fill(x + 1, t + 1, r - 1, b - 1, roles.innerBorder.argb)
    guiGraphics.fill(x + 2, t + 2, r - 2, b - 2 - band, roles.surface.argb)
    if (band > 0) guiGraphics.fill(x + 1, b - 1 - band, r - 1, b - 1, roles.shadow.argb)
}
