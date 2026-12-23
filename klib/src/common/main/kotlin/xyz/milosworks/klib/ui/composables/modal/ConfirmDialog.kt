package xyz.milosworks.klib.ui.composables.modal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import xyz.milosworks.klib.ui.animation.AnimationSpec
import xyz.milosworks.klib.ui.animation.Easings
import xyz.milosworks.klib.ui.animation.animateIntAsState
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.containers.Surface
import xyz.milosworks.klib.ui.composables.input.Button
import xyz.milosworks.klib.ui.layer.ModalScope
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.position.margin.margin
import xyz.milosworks.klib.ui.modifiers.position.offset
import xyz.milosworks.klib.ui.modifiers.position.padding.padding
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.theme.LocalTheme
import net.minecraft.network.chat.Component
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val DIALOG_ANIMATION_MS = 180L

/**
 * A dialog with your own [content] and two buttons, to confirm or cancel. Both close it.
 *
 * @param onConfirm Called when the button is pressed, before the dialog finishes closing.
 * @param onCancel Called with its button or with Escape, before the dialog finishes closing.
 */
@Composable
fun ModalScope.ConfirmDialog(
    title: Component = Component.literal("Confirm Dialog"),
    confirmText: Component = Component.literal("Confirm"),
    cancelText: Component = Component.literal("Cancel"),
    onConfirm: () -> Unit = {},
    onCancel: () -> Unit = {},
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    fun closeWithAnimation(action: () -> Unit) {
        if (closing) return
        closing = true
        entered = false
        action()
        scope.launch {
            delay(DIALOG_ANIMATION_MS.milliseconds)
            dismiss()
        }
    }

    val offsetY by animateIntAsState(
        targetValue = if (entered) 0 else 8,
        animationSpec = AnimationSpec(durationMillis = DIALOG_ANIMATION_MS.milliseconds, easing = Easings.OutCubic),
    )

    Surface(
        modifier = Modifier.padding(4).offset(x = 0, y = offsetY).onEscape { closeWithAnimation(onCancel) },
    ) {
        Column(modifier = Modifier.margin(4)) {
            Text(
                text = title,
                modifier = Modifier.margin(bottom = 4),
                color = LocalTheme.current.surfaceTextColor,
                dropShadow = false
            )
            content()
            Row(
                modifier = Modifier.margin(top = 4),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { closeWithAnimation(onConfirm) },
                    enabled = !closing,
                    modifier = Modifier.sizeIn(minWidth = 50, minHeight = 20)
                ) { Text(confirmText) }
                Button(
                    onClick = { closeWithAnimation(onCancel) },
                    enabled = !closing,
                    modifier = Modifier.sizeIn(minWidth = 50, minHeight = 20)
                ) { Text(cancelText) }
            }
        }
    }
}
