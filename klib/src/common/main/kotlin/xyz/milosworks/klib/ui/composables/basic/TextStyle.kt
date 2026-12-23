package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import xyz.milosworks.klib.ui.util.KColor

/**
 * Default values for every [Text] inside a [ProvideTextStyle]. A `null` value sets nothing, so the default
 * stays as it was.
 *
 * @property fontScale Size of the text, `1f` is the normal one.
 * @property dropShadow Whether the text has a shadow. Text fields use it too.
 */
@Immutable
data class TextStyle(
    val color: KColor? = null,
    val fontScale: Float? = null,
    val dropShadow: Boolean? = null,
) {
    /** Returns this style with every value [other] sets on top of it. */
    fun merge(other: TextStyle): TextStyle =
        TextStyle(other.color ?: color, other.fontScale ?: fontScale, other.dropShadow ?: dropShadow)
}

/** Provides the current [TextStyle] to composables in the tree. Change it with [ProvideTextStyle]. */
val LocalTextStyle = compositionLocalOf { TextStyle() }

/**
 * Changes the defaults of every [Text] in [content] to the ones [value] sets. What [value] leaves `null` is
 * inherited, and an argument passed to a [Text] wins over both.
 *
 * ### Example
 * ```kotlin
 * ProvideTextStyle(TextStyle(dropShadow = false)) {
 *     Text(Component.literal("No shadow"))
 *     Text(Component.literal("Shadow"), dropShadow = true)
 * }
 * ```
 */
@Composable
fun ProvideTextStyle(value: TextStyle, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.merge(value), content = content)

/** What a [Text] does with text that does not fit. */
enum class TextOverflow {
    /** Draws an unwrapped line past its bounds, and leaves out the lines that do not fit. */
    Visible,

    /** Ends the last line that fits with `...`. */
    Ellipsis
}
