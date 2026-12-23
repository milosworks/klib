package xyz.milosworks.ktest.ui.sections

import androidx.compose.runtime.Composable
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.containers.TabPanel
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.ktest.ui.CONTENT_WIDTH

/** A [TabPanel] with three tabs, and one of them is disabled. */
@Composable
internal fun TabsSection() {
    TabPanel(modifier = Modifier.width(CONTENT_WIDTH)) {
        tab("one", Component.literal("One")) {
            Text(Component.literal("First nested tab"), dropShadow = false)
        }
        tab("two", Component.literal("Two")) {
            Text(Component.literal("Second nested tab"), dropShadow = false)
        }
        tab("locked", Component.literal("Locked"), enabled = false) {
            Text(Component.literal("Unreachable"), dropShadow = false)
        }
    }
}
