package xyz.milosworks.ktest.ui.sections

import androidx.compose.runtime.Composable
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.containers.Collapsible
import xyz.milosworks.klib.ui.composables.containers.Scrollable
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.height
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.ktest.ui.CONTENT_WIDTH

/** A [Scrollable] with 30 [Collapsible], so that they don't fit. */
@Composable
internal fun ScrollingSection() {
    Scrollable(modifier = Modifier.height(96).width(CONTENT_WIDTH)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(30) { index ->
                Collapsible(
                    title = Component.literal("Section ${index + 1}"),
                    initiallyExpanded = index == 0,
                ) {
                    Text(Component.literal("Detail row ${index + 1}"), dropShadow = false)
                }
            }
        }
    }
}
