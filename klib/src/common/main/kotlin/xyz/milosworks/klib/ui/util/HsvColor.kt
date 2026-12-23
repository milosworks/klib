package xyz.milosworks.klib.ui.util

import androidx.compose.runtime.Immutable

/**
 * A color by its hue, saturation, value and alpha, all of them from `0` to `1`. It is the one that
 * [ColorPicker][xyz.milosworks.klib.ui.composables.input.ColorPicker] uses. [from] makes one from a [KColor], and
 * [toKColor] turns it back.
 *
 * @param hue Which color it is. It starts at red, goes through all of them and ends at red again.
 * @param saturation How strong the color is, `0` is gray.
 * @param value How bright the color is, `0` is black.
 * @param alpha How solid the color is, `0` is invisible.
 */
@Immutable
data class HsvColor(
    val hue: Float,
    val saturation: Float,
    val value: Float,
    val alpha: Float,
) {
    /**
     * Converts this HSV color to a KColor (ARGB).
     */
    fun toKColor(): KColor {
        return KColor.ofHsv(hue, saturation, value, alpha)
    }

    companion object {
        /**
         * Creates an HsvColor from a KColor instance.
         */
        fun from(color: KColor): HsvColor {
            val hsb = java.awt.Color.RGBtoHSB(color.red, color.green, color.blue, null)
            return HsvColor(
                hue = hsb[0],
                saturation = hsb[1],
                value = hsb[2],
                alpha = color.alpha / 255f
            )
        }
    }
}