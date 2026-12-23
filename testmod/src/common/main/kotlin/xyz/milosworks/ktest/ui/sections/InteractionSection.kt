package xyz.milosworks.ktest.ui.sections

import androidx.compose.runtime.*
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.composables.basic.Spacer
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.input.Button
import xyz.milosworks.klib.ui.composables.input.textfield.TextField
import xyz.milosworks.klib.ui.composables.input.textfield.TextFieldValue
import xyz.milosworks.klib.ui.focus.focusable
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.collectIsFocusedAsState
import xyz.milosworks.klib.ui.interaction.collectIsHoveredAsState
import xyz.milosworks.klib.ui.interaction.collectIsPressedAsState
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.Orientation
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.appearance.background
import xyz.milosworks.klib.ui.modifiers.appearance.border
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.input.draggable
import xyz.milosworks.klib.ui.modifiers.input.hoverable
import xyz.milosworks.klib.ui.modifiers.input.rememberDraggableState
import xyz.milosworks.klib.ui.modifiers.layout.size
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.modifiers.position.offset
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.ktest.ui.CONTENT_WIDTH
import kotlin.math.roundToInt

private const val DRAG_TRACK_WIDTH = 160
private const val DRAG_HANDLE_SIZE = 16

/** A shared [MutableInteractionSource], the focus with Tab, and dragging. */
@Composable
internal fun InteractionSection() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SharedSourceDemo()
        FocusDemo()
        DragCaptureDemo()
    }
}

/** The square and the text use the [MutableInteractionSource] of the button, so they change with it. */
@Composable
private fun SharedSourceDemo() {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(Component.literal("Shared interaction source"), dropShadow = false)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = {}, interactionSource = source) {
                Text(Component.literal("Hover me"), dropShadow = false)
            }
            Spacer(
                Modifier.size(20)
                    .background(if (pressed) KColor.RED else if (hovered) KColor.YELLOW else KColor.DARK_GRAY)
                    .border(color = KColor.BLACK),
            )
        }
        Text(
            Component.literal("hovered=$hovered pressed=$pressed"),
            dropShadow = false,
            fontScale = 0.85f,
        )
    }
}

/** Tab goes to the next one and Shift+Tab to the previous one, also in the text fields. */
@Composable
private fun FocusDemo() {
    var first by remember { mutableStateOf(TextFieldValue("")) }
    var second by remember { mutableStateOf(TextFieldValue("")) }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(Component.literal("Focus traversal (Tab / Shift+Tab)"), dropShadow = false)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { index -> FocusSwatch(index) }
        }
        TextField(
            value = first,
            onValueChange = { first = it },
            modifier = Modifier.width(CONTENT_WIDTH - 8),
        )
        TextField(
            value = second,
            onValueChange = { second = it },
            modifier = Modifier.width(CONTENT_WIDTH - 8),
        )
    }
}

@Composable
private fun FocusSwatch(index: Int) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val hovered by source.collectIsHoveredAsState()

    Box(
        modifier = Modifier.size(24)
            .focusable(interactionSource = source)
            .hoverable(source)
            .background(if (hovered) KColor.GRAY else KColor.DARK_GRAY)
            .border(color = if (focused) KColor.WHITE else KColor.BLACK, thickness = if (focused) 2 else 1),
        contentAlignment = Alignment.Center,
    ) {
        Text(Component.literal("$index"), dropShadow = false, fontScale = 0.85f)
    }
}

/** The square still follows the mouse if you leave the bar while you drag it. */
@Composable
private fun DragCaptureDemo() {
    val maxOffset = (DRAG_TRACK_WIDTH - DRAG_HANDLE_SIZE).toFloat()
    var travel by remember { mutableStateOf(0f) }
    val offset = travel.coerceIn(0f, maxOffset)
    val dragState = rememberDraggableState { delta -> travel += delta }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(Component.literal("Drag past the track"), dropShadow = false)
        Box(modifier = Modifier.width(DRAG_TRACK_WIDTH).background(KColor.DARK_GRAY)) {
            Spacer(
                Modifier.size(DRAG_HANDLE_SIZE)
                    .offset(x = offset.roundToInt())
                    .draggable(dragState, Orientation.Horizontal, onDragStopped = { travel = offset })
                    .background(KColor.CYAN)
                    .border(color = KColor.BLACK),
            )
        }
        Text(Component.literal("offset=${offset.roundToInt()}"), dropShadow = false, fontScale = 0.85f)
    }
}
