package xyz.milosworks.klib.ui.util

import kotlinx.serialization.Serializable
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.TextColor
import net.minecraft.util.Mth
import net.minecraft.world.item.DyeColor
import xyz.milosworks.klib.util.*
import java.awt.Color
import kotlin.math.roundToInt
import kotlin.random.Random

operator fun Color.component1(): Int = red
operator fun Color.component2(): Int = green
operator fun Color.component3(): Int = blue
operator fun Color.component4(): Int = alpha

/**
 * Get the decimal representation of this color in rgb
 */
val Color.rgb: Int
    get() = (red shl 16) or (green shl 8) or blue

/**
 * Get the decimal representation of this color in argb
 */
val Color.argb: Int
    get() = (alpha shl 24) or (red shl 16) or (green shl 8) or blue

/**
 * Temporary kotlin version of [Color].
 * This data class will be removed when kotlin allows static extension functions and we will move to [Color] from java
 */
@Serializable
data class KColor(val red: Int = 0, val green: Int = 0, val blue: Int = 0, val alpha: Int = 255) {
    companion object {
        val WHITE = ofRgb(0xFFFFFF)
        val LIGHT_GRAY = ofRgb(0xC0C0C0)
        val GRAY = ofRgb(0x808080)
        val DARK_GRAY = ofRgb(0x404040)
        val BLACK = ofRgb(0x000000)
        val RED = ofRgb(0xFF0000)
        val PINK = ofRgb(0xFFAFAF)
        val ORANGE = ofRgb(0xFFA500)
        val YELLOW = ofRgb(0xFFFF00)
        val GREEN = ofRgb(0x4CAF50)
        val MAGENTA = ofRgb(0xFF00FF)
        val CYAN = ofRgb(0x00FFFF)
        val LIGHT_BLUE = ofRgb(0x2196F3)
        val BLUE = ofRgb(0x0000FF)

        /**
         * Create a Color from the decimal version of an argb color.
         */
        fun ofArgb(argb: Long): KColor {
            return KColor(
                (argb shr 16 and 255).toInt(),
                (argb shr 8 and 255).toInt(),
                (argb and 255).toInt(),
                (argb shr 24 and 255).toInt()
            )
        }

        /**
         * Create a Color from the decimal version of a rgb color.
         */
        fun ofRgb(rgb: Int): KColor {
            return KColor(
                rgb shr 16 and 255,
                rgb shr 8 and 255,
                rgb and 255
            )
        }

        /**
         * Create a Color based on the HSV values of a color.
         */
        fun ofHsv(hue: Float, saturation: Float, value: Float): KColor {
            // without the 0.5e-7f a hue of 1 turns yellow, taken from owo-lib
            return ofRgb(Mth.hsvToRgb(hue - 0.5e-7f, saturation, value))
        }

        /**
         * Create a Color based on the HSV values of a color.
         */
        fun ofHsv(hue: Float, saturation: Float, value: Float, alpha: Float): KColor {
            // same 0.5e-7f as above, and a Long bc an Int would overflow with the alpha
            return ofArgb(
                ((alpha * 255).toInt().toLong() shl 24) or Mth.hsvToRgb(
                    hue - 0.5e-7f,
                    saturation,
                    value
                ).toLong()
            )
        }

        /**
         * Create a Color based on the color in a [ChatFormatting]
         */
        fun ofFormatting(formatting: ChatFormatting): KColor {
            return ofRgb(TextColor.fromLegacyFormat(formatting)?.value ?: 0)
        }

        /**
         * Create a Color based on the Dye color.
         */
        fun ofDye(dye: DyeColor): KColor {
            return ofArgb(dye.textureDiffuseColor.toLong())
        }

        /**
         * Create a random Color
         *
         * @param alpha Whether the alpha is also random. If not, the color is opaque.
         */
        fun random(alpha: Boolean = false): KColor {
            return if (alpha) {
                ofArgb(Random.nextLong(0x100000000))
            } else {
                ofRgb(Random.nextInt(0x1000000))
            }
        }
    }

    /**
     * Get the decimal representation of this color in rgb
     */
    val rgb: Int
        get() = (red shl 16) or (green shl 8) or blue

    /**
     * Get the decimal representation of this color in argb
     */
    val argb: Int
        get() = (alpha shl 24) or (red shl 16) or (green shl 8) or blue

    /** Converts it to the color of a Minecraft text. The alpha is lost, because [TextColor] has none. */
    fun toTextColor(): TextColor = TextColor.fromRgb(rgb)
}

/** Multiplies the red, green and blue by [factor]. Above `1f` the color is lighter, and below it is darker. */
fun KColor.gain(factor: Float): KColor = KColor(
    (red * factor).roundToInt().coerceIn(0, 255),
    (green * factor).roundToInt().coerceIn(0, 255),
    (blue * factor).roundToInt().coerceIn(0, 255),
    alpha,
)

/**
 * Mixes this color with [other]. With an [amount] of `0f` it doesn't change, and with `1f` it is [other]. It
 * keeps its own alpha.
 */
fun KColor.mix(other: KColor, amount: Float): KColor = KColor(
    red + ((other.red - red) * amount).roundToInt(),
    green + ((other.green - green) * amount).roundToInt(),
    blue + ((other.blue - blue) * amount).roundToInt(),
    alpha,
)
