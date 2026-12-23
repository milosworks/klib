package xyz.milosworks.ktest.ui.sections

import androidx.compose.runtime.Composable
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.composables.basic.HorizontalDivider
import xyz.milosworks.klib.ui.composables.basic.Spacer
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.basic.VerticalDivider
import xyz.milosworks.klib.ui.composables.containers.Collapsible
import xyz.milosworks.klib.ui.composables.containers.Panel
import xyz.milosworks.klib.ui.composables.containers.Surface
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.appearance.background
import xyz.milosworks.klib.ui.modifiers.appearance.border
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.fillMaxWidth
import xyz.milosworks.klib.ui.modifiers.layout.height
import xyz.milosworks.klib.ui.modifiers.layout.size
import xyz.milosworks.klib.ui.util.KColor

/** Rows, columns, dividers, borders, panels and a [Collapsible]. */
@Composable
internal fun LayoutSection(text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(Component.literal("Start"), dropShadow = false)
            Text(Component.literal("End"), dropShadow = false)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(16).background(KColor.RED))
            VerticalDivider(modifier = Modifier.height(16))
            Spacer(Modifier.size(16).background(KColor.GREEN).border(color = KColor.BLACK))
            VerticalDivider(modifier = Modifier.height(16))
            Spacer(Modifier.size(16).background(KColor.BLUE))
        }

        HorizontalDivider()

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(texture = "slot", modifier = Modifier.size(18)) {}
            Panel(variant = "inset", contentPadding = 10) {
                Text(Component.literal("Inset panel"), dropShadow = false, fontScale = 0.9f)
            }
        }

        Collapsible(title = Component.literal("Synced value"), initiallyExpanded = true) {
            Text(Component.literal(text.ifEmpty { "<empty>" }), dropShadow = false)
        }
    }
}
