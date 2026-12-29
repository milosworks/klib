package xyz.milosworks.klib.ui.modifiers.input

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.OngoingInteraction
import xyz.milosworks.klib.ui.interaction.PressInteraction
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.layout.primitive.IntCoordinates
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.util.Util

/** Milliseconds a press must be held to qualify as a long-click. */
const val LONG_CLICK_THRESHOLD = 500

/** Milliseconds within which two successive clicks qualify as a double-click. */
const val DOUBLE_CLICK_THRESHOLD = 300

/**
 * Calls [onClick] when this composable is clicked, with any button of the mouse. It is called on release,
 * and only if the press and the release are both on this composable.
 *
 * ### Example
 * ```kotlin
 * Text(
 *     Component.literal("Reset"),
 *     modifier = Modifier.clickable { count = 0 },
 * )
 * ```
 */
@Stable
fun Modifier.clickable(enabled: Boolean = true, onClick: () -> Unit): Modifier =
    clickable(interactionSource = null, enabled = enabled, onClick = onClick)

/**
 * Calls [onClick] when this composable is clicked, with any button of the mouse.
 *
 * @param interactionSource Where presses are reported.
 */
@Stable
fun Modifier.clickable(
    interactionSource: MutableInteractionSource?,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = this
    .onPointerEvent<LayoutNode>(PointerEventType.Press) { node, event ->
        // a child or something on top already used this click
        if (!enabled || event.isConsumed) return@onPointerEvent
        node.beginPress(interactionSource, event)
        event.consume(true)
    }
    .onPointerEvent<LayoutNode>(PointerEventType.Release) { node, event ->
        if (!enabled) return@onPointerEvent
        if (node.endPress(event)) {
            onClick()
            // not consume(true) bc container screens still need mouseReleased
            event.consume()
        }
    }

/**
 * Calls [onClick], [onDoubleClick] or [onLongClick] depending on how this composable is clicked. They are
 * called on release, also [onLongClick]. The first click of a double click calls [onClick] too.
 *
 * ### Example
 * ```kotlin
 * Spacer(
 *     modifier = Modifier.size(40).background(KColor.MAGENTA).combinedClickable(
 *         onLongClick = { text = "Long click!" },
 *         onDoubleClick = { text = "Double click!" },
 *         onClick = { text = "Click!" },
 *     )
 * )
 * ```
 *
 * @param interactionSource Where presses are reported.
 * @param onLongClick Called when it was held for more than [LONG_CLICK_THRESHOLD] ms.
 * @param onDoubleClick Called when the last click was less than [DOUBLE_CLICK_THRESHOLD] ms ago.
 */
@Stable
fun Modifier.combinedClickable(
    interactionSource: MutableInteractionSource? = null,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = this
    .onPointerEvent<LayoutNode>(PointerEventType.Press) { node, event ->
        // a child or something on top already used this click
        if (!enabled || event.isConsumed) return@onPointerEvent
        node.beginPress(interactionSource, event)
        event.consume(true)
    }
    .onPointerEvent<LayoutNode>(PointerEventType.Release) { node, event ->
        if (!enabled) return@onPointerEvent
        val state = node.interactionState()
        val heldFor = Util.getMillis() - state.pressTime
        if (!node.endPress(event)) return@onPointerEvent

        val now = Util.getMillis()
        val doubled = now - state.lastClickTime < DOUBLE_CLICK_THRESHOLD
        state.lastClickTime = now

        when {
            onLongClick != null && heldFor > LONG_CLICK_THRESHOLD -> onLongClick()
            onDoubleClick != null && doubled -> {
                // so a third click doesn't count as another double click
                state.lastClickTime = 0L
                onDoubleClick()
            }

            else -> onClick()
        }
        event.consume()
    }

private fun LayoutNode.beginPress(interactionSource: MutableInteractionSource?, event: PointerEvent) {
    val state = interactionState()
    val press = PressInteraction.Press(IntCoordinates(event.mouseX.toInt(), event.mouseY.toInt()))
    state.cancelPress()
    state.press = OngoingInteraction(press, interactionSource)
    state.pressTime = Util.getMillis()
}

/** Ends the press that started on this node, and returns whether it was a click. */
private fun LayoutNode.endPress(event: PointerEvent): Boolean {
    val state = interactionState()
    val press = state.press ?: return false
    state.press = null

    val onNode = isBounded(event.mouseX.toInt(), event.mouseY.toInt())
    press.end(if (onNode) PressInteraction.Release(press.start) else PressInteraction.Cancel(press.start))
    return onNode
}
