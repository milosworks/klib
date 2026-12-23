package xyz.milosworks.ktest.ui.sections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.composables.basic.Spacer
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.input.Button
import xyz.milosworks.klib.ui.composables.input.Checkbox
import xyz.milosworks.klib.ui.composables.input.ColorPicker
import xyz.milosworks.klib.ui.composables.input.RadioGroup
import xyz.milosworks.klib.ui.composables.input.RadioOption
import xyz.milosworks.klib.ui.composables.input.Slider
import xyz.milosworks.klib.ui.composables.input.Switch
import xyz.milosworks.klib.ui.composables.input.textfield.TextField
import xyz.milosworks.klib.ui.composables.input.textfield.TextField
import xyz.milosworks.klib.ui.composables.input.textfield.TextFieldValue
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.appearance.background
import xyz.milosworks.klib.ui.modifiers.appearance.border
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.size
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.util.HsvColor
import xyz.milosworks.klib.ui.util.KColor

/**
 * All the controls of klib. There are two text fields, because one uses a [String] and the other one a
 * [TextFieldValue], which also has the selected text.
 */
@Composable
internal fun InputsSection(text: String, onTextChanged: (String) -> Unit) {
    var checked by remember { mutableStateOf(false) }
    var switched by remember { mutableStateOf(true) }
    var slider by remember { mutableStateOf(0.35f) }
    var radio by remember { mutableStateOf("alpha") }
    var input by remember(text) { mutableStateOf(text) }
    var rich by remember { mutableStateOf(TextFieldValue("select me")) }
    var color by remember { mutableStateOf(HsvColor.from(KColor.CYAN)) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = { checked = it })
            Text(Component.literal(if (checked) "Checkbox: ON" else "Checkbox: OFF"), dropShadow = false)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = switched, onCheckedChange = { switched = it })
            Text(Component.literal(if (switched) "Switch: ON" else "Switch: OFF"), dropShadow = false)
        }

        Slider(
            value = slider,
            onValueChange = { slider = it },
            steps = 10,
            modifier = Modifier.width(140),
        )
        Text(Component.literal("Slider: ${(slider * 100f).toInt()}%"), dropShadow = false)

        RadioGroup(
            options = listOf(
                RadioOption("alpha", Component.literal("Alpha")),
                RadioOption("beta", Component.literal("Beta")),
                RadioOption("gamma", Component.literal("Gamma"), enabled = false),
            ),
            selected = radio,
            onSelected = { radio = it },
        )
        Text(Component.literal("Radio: $radio"), dropShadow = false)

        TextField(
            input,
            onValueChange = { input = it },
            modifier = Modifier.sizeIn(minWidth = 120, maxWidth = 160),
            maxLength = 32,
        )
        Button(onClick = { onTextChanged(input) }) {
            Text(Component.literal("Write to synced value"), dropShadow = false)
        }

        TextField(
            rich,
            onValueChange = { rich = it },
            modifier = Modifier.size(150, 30),
            singleLine = false,
            maxLines = 2,
            maxLength = 48,
        )
        Text(
            Component.literal("Selected: '${rich.selectedText}'"),
            dropShadow = false,
            fontScale = 0.85f,
        )

        ColorPicker(
            color = color,
            onColorChanged = { color = it },
            modifier = Modifier.sizeIn(minWidth = 150, minHeight = 90, maxWidth = 160, maxHeight = 100),
        )
        Spacer(
            Modifier.size(100, 12).background(color.toKColor()).border(color = KColor.BLACK)
        )
    }
}
