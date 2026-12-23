package xyz.milosworks.ktest.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.base.ComposeContainerScreen
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.containers.Panel
import xyz.milosworks.klib.ui.composables.containers.Popup
import xyz.milosworks.klib.ui.composables.input.Button
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.collectIsHoveredAsState
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.appearance.background
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.input.clickable
import xyz.milosworks.klib.ui.modifiers.input.hoverable
import xyz.milosworks.klib.ui.modifiers.layout.height
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.modifiers.position.offset
import xyz.milosworks.klib.ui.modifiers.position.padding.padding
import xyz.milosworks.klib.ui.modifiers.position.zIndex
import xyz.milosworks.klib.ui.util.KColor

private const val DROPDOWN_ROW_HEIGHT = 12

// over the slots and their counts
private val DROPDOWN_Z = ComposeContainerScreen.SLOT_CONTENT_OFFSET + 10f

/** The dropdown to choose which [UISection] is shown. */
@Composable
internal fun SectionPicker(selected: UISection, onSelected: (UISection) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Button(
            onClick = { expanded = !expanded },
            modifier = Modifier.width(CONTENT_WIDTH),
        ) {
            Row(
                modifier = Modifier.width(CONTENT_WIDTH - 8),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(selected.title, dropShadow = false)
                Text(Component.literal(if (expanded) "^" else "v"), dropShadow = false)
            }
        }

        if (expanded) {
            Popup(
                modifier = Modifier
                    .offset(y = DROPDOWN_ROW_HEIGHT + 8)
                    .zIndex(DROPDOWN_Z),
            ) {
                Panel(variant = "inset", contentPadding = 4, modifier = Modifier.width(CONTENT_WIDTH)) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        UISection.entries.forEach { option ->
                            val source = remember { MutableInteractionSource() }
                            val hovered by source.collectIsHoveredAsState()

                            Box(
                                modifier = Modifier
                                    .clickable(source) {
                                        onSelected(option)
                                        expanded = false
                                    }
                                    .hoverable(source)
                                    .width(CONTENT_WIDTH - 8)
                                    .height(DROPDOWN_ROW_HEIGHT)
                                    .background(
                                        if (hovered) KColor.DARK_GRAY
                                        else if (option == selected) KColor.GRAY
                                        else TRANSPARENT
                                    ),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(
                                    option.title,
                                    modifier = Modifier.padding(left = 2),
                                    dropShadow = false,
                                    fontScale = 0.9f,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
