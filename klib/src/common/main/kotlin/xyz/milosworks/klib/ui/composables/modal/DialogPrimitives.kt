package xyz.milosworks.klib.ui.composables.modal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.containers.Surface
import xyz.milosworks.klib.ui.composables.input.Button
import xyz.milosworks.klib.ui.composables.input.textfield.TextField
import xyz.milosworks.klib.ui.layer.ModalScope
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.input.onKeyEvent
import xyz.milosworks.klib.ui.modifiers.position.margin.margin
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.theme.LocalTheme
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.network.chat.Component

/** An option of a [ChoiceDialog]. */
data class ModalChoice<T>(
    val value: T,
    val label: Component,
    val enabled: Boolean = true,
)

internal fun Modifier.onEscape(action: () -> Unit): Modifier = onKeyEvent { _, event ->
    if (event.keyCode != InputConstants.KEY_ESCAPE) return@onKeyEvent
    action()
    event.consume(true)
}

@Composable
private fun ModalScope.rememberClose(): (action: () -> Unit) -> Unit {
    var closed by remember { mutableStateOf(false) }
    return { action ->
        if (!closed) {
            closed = true
            action()
            dismiss()
        }
    }
}

/** The title, the body and the buttons of the dialogs in this file. */
@Composable
private fun ModalDialogScaffold(
    title: Component,
    onEscape: () -> Unit,
    modifier: Modifier = Modifier,
    body: @Composable () -> Unit,
    actions: @Composable () -> Unit,
) {
    Surface(modifier = modifier.onEscape(onEscape)) {
        Column(modifier = Modifier.margin(4), verticalArrangement = Arrangement.spacedBy(4)) {
            Text(
                text = title,
                color = LocalTheme.current.surfaceTextColor,
                dropShadow = false,
            )
            body()
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.margin(top = 4),
            ) { actions() }
        }
    }
}

/**
 * A dialog with a message and a button to close it. Escape also closes it, but it doesn't call [onConfirm].
 *
 * @param onConfirm Called when the button is pressed, before the dialog closes.
 */
@Composable
fun ModalScope.AlertDialog(
    title: Component,
    message: Component,
    confirmText: Component = Component.literal("OK"),
    onConfirm: () -> Unit = {},
) {
    val close = rememberClose()

    ModalDialogScaffold(
        title = title,
        onEscape = { close {} },
        modifier = Modifier.sizeIn(minWidth = 150, minHeight = 60),
        body = {
            Text(text = message, dropShadow = false, color = LocalTheme.current.surfaceTextColor)
        },
        actions = {
            Button(onClick = { close(onConfirm) }) {
                Text(confirmText, dropShadow = false)
            }
        },
    )
}

/**
 * A dialog that asks for a text.
 *
 * @param prompt Text above the field.
 * @param validator The confirm button only works while this returns `true` for the text.
 * @param onConfirm Called with the text when the button is pressed, before the dialog closes.
 * @param onCancel Called with its button or with Escape, before the dialog closes.
 */
@Composable
fun ModalScope.PromptDialog(
    title: Component,
    initialValue: String = "",
    prompt: Component = Component.literal("Enter a value:"),
    confirmText: Component = Component.literal("Confirm"),
    cancelText: Component = Component.literal("Cancel"),
    validator: (String) -> Boolean = { true },
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit = {},
) {
    val close = rememberClose()
    var value by remember(initialValue) { mutableStateOf(initialValue) }

    ModalDialogScaffold(
        title = title,
        onEscape = { close(onCancel) },
        modifier = Modifier.sizeIn(minWidth = 180, minHeight = 80),
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(3)) {
                Text(text = prompt, dropShadow = false, color = LocalTheme.current.surfaceTextColor)
                TextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.width(150),
                )
            }
        },
        actions = {
            Button(onClick = { close(onCancel) }) {
                Text(cancelText, dropShadow = false)
            }
            Button(
                enabled = validator(value),
                onClick = { close { onConfirm(value) } },
            ) {
                Text(confirmText, dropShadow = false)
            }
        },
    )
}

/**
 * A dialog with a button for each one of the [choices], and another one to cancel.
 *
 * @param message Text above the choices.
 * @param onSelected Called with the value of the choice when its button is pressed, before the dialog closes.
 * @param onCancel Called with its button or with Escape, before the dialog closes.
 */
@Composable
fun <T> ModalScope.ChoiceDialog(
    title: Component,
    message: Component? = null,
    choices: List<ModalChoice<T>>,
    cancelText: Component = Component.literal("Cancel"),
    onSelected: (T) -> Unit,
    onCancel: () -> Unit = {},
) {
    val close = rememberClose()

    ModalDialogScaffold(
        title = title,
        onEscape = { close(onCancel) },
        modifier = Modifier.sizeIn(minWidth = 170, minHeight = 70),
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(3)) {
                if (message != null) {
                    Text(text = message, dropShadow = false, color = LocalTheme.current.surfaceTextColor)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2)) {
                    choices.forEach { choice ->
                        Button(
                            enabled = choice.enabled,
                            modifier = Modifier.width(150),
                            onClick = { close { onSelected(choice.value) } },
                        ) {
                            Text(choice.label, dropShadow = false)
                        }
                    }
                }
            }
        },
        actions = {
            Button(onClick = { close(onCancel) }) {
                Text(cancelText, dropShadow = false)
            }
        },
    )
}
