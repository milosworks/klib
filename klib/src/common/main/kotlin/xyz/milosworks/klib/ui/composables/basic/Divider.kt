package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.appearance.BackgroundModifier
import xyz.milosworks.klib.ui.modifiers.layout.fillMaxHeight
import xyz.milosworks.klib.ui.modifiers.layout.fillMaxWidth
import xyz.milosworks.klib.ui.modifiers.layout.height
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.util.KColor

/**
 * A line to separate things, as long as the space it is in.
 *
 * @param color Color of the line, in ARGB.
 * @param vertical Draws it from top to bottom. By default it goes from left to right.
 */
@Composable
fun Divider(
    modifier: Modifier = Modifier,
    color: Int = KColor.GRAY.argb,
    thickness: Int = 1,
    vertical: Boolean = false,
) {
    // the modifier of the caller goes first, a size added after the fill would not change it
    val sized = if (vertical) {
        modifier.width(thickness).fillMaxHeight()
    } else {
        modifier.height(thickness).fillMaxWidth()
    }

    Spacer(modifier = sized.then(BackgroundModifier(color, color)))
}

/** A horizontal [Divider]. */
@Stable
@Composable
fun HorizontalDivider(
    modifier: Modifier = Modifier,
    color: Int = KColor.GRAY.argb,
    thickness: Int = 1,
) = Divider(modifier = modifier, color = color, thickness = thickness)

/** A vertical [Divider]. */
@Stable
@Composable
fun VerticalDivider(
    modifier: Modifier = Modifier,
    color: Int = KColor.GRAY.argb,
    thickness: Int = 1,
) = Divider(modifier = modifier, color = color, thickness = thickness, vertical = true)
