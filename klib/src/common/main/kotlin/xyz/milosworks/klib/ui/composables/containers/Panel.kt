package xyz.milosworks.klib.ui.composables.containers

import androidx.compose.runtime.Composable
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.modifiers.position.padding.padding
import xyz.milosworks.klib.ui.theme.ThemeVariants

/**
 * A [Surface] with padding around [content].
 *
 * @param contentWidth Width inside the padding. With `null` it is as wide as [content].
 * @param texture Name of the theme to draw it with.
 * @param variant Variant of that theme. See [ThemeVariants].
 */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    contentWidth: Int? = null,
    texture: String = "surface",
    variant: String = ThemeVariants.DEFAULT,
    contentPadding: Int = 8,
    content: @Composable () -> Unit,
) {
    val resolvedModifier = if (contentWidth != null) modifier.width(contentWidth + contentPadding * 2) else modifier
    Surface(
        modifier = resolvedModifier,
        texture = texture,
        variant = variant,
        contentAlignment = contentAlignment,
    ) {
        Box(modifier = Modifier.padding(contentPadding), contentAlignment = contentAlignment) {
            content()
        }
    }
}
