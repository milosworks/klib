package xyz.milosworks.klib.ui.modifiers.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import xyz.milosworks.klib.ui.interaction.DragInteraction
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.OngoingInteraction
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.layout.primitive.Orientation
import xyz.milosworks.klib.ui.modifiers.core.Modifier

/** Receives the movement of a [draggable]. Create it with [rememberDraggableState]. */
@Stable
interface DraggableState {
    /** Called with how many pixels it was dragged. Negative is left or up. */
    fun dispatchRawDelta(delta: Float)
}

/** Creates a [DraggableState] that calls [onDelta] with how many pixels it was dragged. Negative is left or up. */
@Composable
fun rememberDraggableState(onDelta: (Float) -> Unit): DraggableState {
    val currentOnDelta by rememberUpdatedState(onDelta)
    return remember {
        object : DraggableState {
            override fun dispatchRawDelta(delta: Float) = currentOnDelta(delta)
        }
    }
}

/**
 * Tells [state] how much this composable is dragged. It does not move on its own. The drag goes on until
 * the button is released, even outside of this composable.
 *
 * ### Example
 * ```kotlin
 * var offset by remember { mutableStateOf(0f) }
 * val state = rememberDraggableState { offset += it }
 *
 * Spacer(Modifier.size(20).offset(x = offset.roundToInt())
 *     .draggable(state, Orientation.Horizontal))
 * ```
 *
 * @param orientation Which movement is reported, the horizontal or the vertical one.
 * @param interactionSource Where the start and the end of the drag are reported.
 * @param onDragStarted Called on the first movement, not when the button is pressed.
 * @param onDragStopped Called when the button is released after dragging.
 */
@Stable
fun Modifier.draggable(
    state: DraggableState,
    orientation: Orientation,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onDragStarted: (() -> Unit)? = null,
    onDragStopped: (() -> Unit)? = null,
): Modifier = this
    .onPointerEvent<LayoutNode>(PointerEventType.Press) { node, event ->
        if (!enabled || event.isConsumed) return@onPointerEvent
        node.interactionState().dragArmed = true
        // consume() also captures the pointer so the drag keeps going outside the node
        event.consume(true)
    }
    .onPointerEvent<LayoutNode>(PointerEventType.Drag) { node, event ->
        if (!enabled) return@onPointerEvent
        val nodeState = node.interactionState()
        if (!nodeState.dragArmed) return@onPointerEvent

        if (nodeState.drag == null) {
            nodeState.drag = OngoingInteraction(DragInteraction.Start(), interactionSource)
            onDragStarted?.invoke()
        }
        val drag = event as? DragEvent ?: return@onPointerEvent
        state.dispatchRawDelta(orientation.choose(drag.dragX, drag.dragY).toFloat())
        event.consume(true)
    }
    .onPointerEvent<LayoutNode>(PointerEventType.Release) { node, event ->
        val nodeState = node.interactionState()
        nodeState.dragArmed = false
        val drag = nodeState.drag ?: return@onPointerEvent
        nodeState.drag = null
        drag.end(DragInteraction.Stop(drag.start))
        onDragStopped?.invoke()
        event.consume()
    }
