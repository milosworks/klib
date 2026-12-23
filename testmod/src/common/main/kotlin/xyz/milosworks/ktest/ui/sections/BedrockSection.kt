package xyz.milosworks.ktest.ui.sections

import androidx.compose.runtime.*
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.KLib
import xyz.milosworks.klib.ui.composables.basic.HorizontalDivider
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.containers.Scrollable
import xyz.milosworks.klib.ui.composables.input.Button
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.size
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.theme.Theme
import xyz.milosworks.klib.ui.theme.ThemeData
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.ktest.KTest
import xyz.milosworks.ktest.ui.bedrock.*

private val entries = listOf("One", "Two", "Three")

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            Component.literal(title),
            color = KColor.ofRgb(0x8C8D90),
            dropShadow = false,
            fontScale = 0.85f,
        )
        content()
        HorizontalDivider()
    }
}

/**
 * OreUI's widgets in dark mode, drawn with code. The themed button and the scrollbar are the ones of klib,
 * with a [xyz.milosworks.klib.ui.theme.DrawableComposableTheme].
 */
@Composable
internal fun BedrockSection() {
    var checked by remember { mutableStateOf(false) }
    var toggled by remember { mutableStateOf(true) }
    var clicks by remember { mutableStateOf(0) }
    var tab by remember { mutableStateOf(0) }
    var entry by remember { mutableStateOf(0) }

    val klibTheme = ThemeData(ThemeVariants.DEFAULT, "java", KColor.DARK_GRAY, KColor.WHITE, KLib.ID)

    Theme(namespace = KTest.ID, fallback = klibTheme) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Group("Tabs") {
                Row {
                    listOf("First tab", "Second", "Third").forEachIndexed { index, title ->
                        BedrockTab(title, selected = tab == index, onSelect = { tab = index })
                    }
                }
            }

            Group("Themed klib Button") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { clicks++ }) {
                        Text(Component.literal("Themed"), dropShadow = false)
                    }
                    Button(onClick = { }, enabled = false) {
                        Text(Component.literal("Disabled"), dropShadow = false)
                    }
                    Text(Component.literal("Clicks: $clicks"), dropShadow = false)
                }
            }

            Group("Bespoke buttons") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BedrockButton("Button", { clicks++ })
                    BedrockButton("Focused", { clicks++ }, focused = true)
                    BedrockButton("Disabled", { }, enabled = false)
                }
            }

            Group("Checkboxes") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    BedrockCheckbox(checked, { checked = it }, label = "Checkbox")
                    BedrockCheckbox(true, { }, label = "Focused", focused = true)
                    BedrockCheckbox(true, { }, label = "Disabled", enabled = false)
                }
            }

            Group("Toggles") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    BedrockToggle(toggled, { toggled = it })
                    Text(Component.literal(if (toggled) "ON" else "OFF"), dropShadow = false)
                    BedrockToggle(true, { }, focused = true)
                    BedrockToggle(false, { }, enabled = false)
                }
            }

            Group("Text field & dropdown") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BedrockTextField(
                        value = "",
                        label = "Label",
                        description = "Description",
                        placeholder = "Placeholder",
                        modifier = Modifier.width(130),
                    )
                    BedrockDropdown(
                        entries = entries,
                        selected = entry,
                        onSelected = { entry = it },
                        label = "Dropdown",
                        modifier = Modifier.width(100),
                    )
                }
            }

            Group("Scaling") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        BedrockButton("Wide", { }, modifier = Modifier.size(80, 20))
                        BedrockButton("Wider", { }, modifier = Modifier.size(120, 20))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(20, 26, 34).forEach { height ->
                            BedrockButton("$height", { }, modifier = Modifier.size(42, height))
                        }
                    }
                }
            }

            Group("Drawn scrollbar") {
                Scrollable(scrollbarTexture = "scrollbar", modifier = Modifier.size(220, 56)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(20) { index ->
                            Text(Component.literal("Row ${index + 1}"), dropShadow = false)
                        }
                    }
                }
            }
        }
    }
}
