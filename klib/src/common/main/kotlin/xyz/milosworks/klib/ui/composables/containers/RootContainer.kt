package xyz.milosworks.klib.ui.composables.containers

import androidx.compose.runtime.Composable
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.BoxMeasurePolicy
import xyz.milosworks.klib.ui.layout.EmptyRenderer
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.fillMaxSize

/**
 * Centers [content] on the screen.
 * [ComposeContainerScreen][xyz.milosworks.klib.ui.base.ComposeContainerScreen] takes its size and position
 * from it. Screens with slots and modals already have one, so you don't need to add it.
 */
@Composable
fun RootContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Layout(
            name = "RootContainer",
            measurePolicy = BoxMeasurePolicy(Alignment.TopStart),
            renderer = EmptyRenderer,
            modifier = modifier,
            content = content
        )
    }
}
