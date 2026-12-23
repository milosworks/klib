package xyz.milosworks.ktest.ui.sections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.basic.Spacer
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.appearance.background
import xyz.milosworks.klib.ui.modifiers.appearance.border
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.input.PointerEventType
import xyz.milosworks.klib.ui.modifiers.input.combinedClickable
import xyz.milosworks.klib.ui.modifiers.input.onDrag
import xyz.milosworks.klib.ui.modifiers.input.onPointerEvent
import xyz.milosworks.klib.ui.modifiers.input.onScroll
import xyz.milosworks.klib.ui.modifiers.layout.size
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.modifiers.position.offset
import xyz.milosworks.klib.ui.modifiers.position.zIndex
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.ktest.ui.CONTENT_WIDTH

/**
 * Normal, long and double clicks, and moving, scrolling and dragging with the mouse. The yellow square is first in the
 * code, but it is drawn over the other one because of its [zIndex].
 */
@Composable
internal fun PointerSection() {
    var pointer by remember { mutableStateOf(0.0 to 0.0) }
    var scroll by remember { mutableStateOf(0.0 to 0.0) }
    var drag by remember { mutableStateOf(0.0 to 0.0) }
    var inside by remember { mutableStateOf(false) }
    var clicks by remember { mutableStateOf("none") }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Spacer(
            Modifier.size(40)
                .combinedClickable(
                    onLongClick = { clicks = "long" },
                    onDoubleClick = { clicks = "double" },
                    onClick = { clicks = "single" },
                )
                .background(KColor.BLUE)
                .border(KColor.RED, 2)
        )
        Text(Component.literal("Last click: $clicks"), dropShadow = false, fontScale = 0.85f)

        Box(
            modifier = Modifier
                .size(CONTENT_WIDTH, 46)
                .background(KColor.MAGENTA)
                .onPointerEvent<UINode>(PointerEventType.Move) { _, e -> pointer = e.mouseX to e.mouseY }
                .onScroll<UINode> { _, e -> scroll = e.scrollX to e.scrollY }
                .onDrag<UINode> { _, e -> drag = e.dragX to e.dragY }
                .onPointerEvent<UINode>(PointerEventType.Enter) { _, _ -> inside = true }
                .onPointerEvent<UINode>(PointerEventType.Exit) { _, _ -> inside = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    Component.literal("Pointer: %.1f, %.1f".format(pointer.first, pointer.second)),
                    dropShadow = false,
                    fontScale = 0.85f,
                )
                Text(
                    Component.literal("Scroll: %.1f, %.1f".format(scroll.first, scroll.second)),
                    dropShadow = false,
                    fontScale = 0.85f,
                )
                Text(
                    Component.literal("Drag: %.1f, %.1f".format(drag.first, drag.second)),
                    dropShadow = false,
                    fontScale = 0.85f,
                )
                Text(Component.literal("Inside: $inside"), dropShadow = false, fontScale = 0.85f)
            }
        }

        Box {
            Spacer(
                Modifier.size(24).offset(x = 8, y = 8).zIndex(2f)
                    .background(KColor.YELLOW).border(color = KColor.BLACK)
            )
            Spacer(Modifier.size(40).background(KColor.CYAN).border(color = KColor.BLACK))
        }
    }
}
