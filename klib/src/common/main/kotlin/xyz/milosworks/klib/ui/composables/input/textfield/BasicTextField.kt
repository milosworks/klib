package xyz.milosworks.klib.ui.composables.input.textfield

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.screens.Screen
import net.minecraft.util.Mth
import net.minecraft.util.StringUtil
import org.lwjgl.glfw.GLFW
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.layout.primitive.Size
import xyz.milosworks.klib.ui.focus.LocalFocusManager
import xyz.milosworks.klib.ui.focus.focusable
import xyz.milosworks.klib.ui.focus.onFocusChanged
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.modifiers.core.Constraints
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.input.KeyEvent
import xyz.milosworks.klib.ui.modifiers.input.PointerEventType
import xyz.milosworks.klib.ui.modifiers.input.onCharTyped
import xyz.milosworks.klib.ui.modifiers.input.onDrag
import xyz.milosworks.klib.ui.modifiers.input.onKeyEvent
import xyz.milosworks.klib.ui.modifiers.input.onPointerEvent
import xyz.milosworks.klib.ui.modifiers.input.onScroll
import xyz.milosworks.klib.ui.modifiers.position.padding.PaddingValues
import xyz.milosworks.klib.util.minecraftClient
import kotlin.math.max

private const val CURSOR_BLINK_INTERVAL_MS = 300L

/**
 * The focus, the scroll and the cursor of a text field. [BasicTextField] creates it and passes it to its
 * `content` to draw the field.
 */
@Stable
class TextFieldState {
    /** The first character that is visible, in fields with a single line. */
    var displayPos by mutableStateOf(0)

    /** How far it is scrolled in pixels, in fields with several lines. */
    var scrollY by mutableStateOf(0.0)

    /**
     * Whether the field has the focus. Changing it does not move the focus, use a
     * [xyz.milosworks.klib.ui.focus.FocusRequester] for that.
     */
    var isFocused by mutableStateOf(false)

    /** Whether the cursor is visible right now. It blinks while the field has the focus. */
    var showCursor by mutableStateOf(false)

    internal var lastBlink by mutableStateOf(0L)

    internal var edits by mutableStateOf(0)

    internal var lastEdit = TextFieldValue()

    /** Whether the scrollbar is being dragged. */
    var isDraggingScrollbar by mutableStateOf(false)

    internal var layoutInfo by mutableStateOf(Size(0, 0))

    /** Changes [isFocused], and shows or hides the cursor. */
    fun onFocusChange(focused: Boolean) {
        if (isFocused != focused) {
            isFocused = focused
            if (focused) {
                lastBlink = System.currentTimeMillis()
                showCursor = true
            } else {
                showCursor = false
            }
        }
    }
}

/** Defaults used by [TextField] and [BasicTextField]. */
object TextFieldDefaults {
    /** Space between a field's edge and its text. */
    val ContentPadding = PaddingValues(left = 4, right = 4, top = 4, bottom = 4)
}

/** Creates and remembers a [TextFieldState] instance. */
@Composable
fun rememberTextFieldState(): TextFieldState = remember { TextFieldState() }

/**
 * A text field with no look of its own. [content] draws it with the [TextFieldState] it gets. [TextField]
 * is made with it, and draws it with the current theme.
 *
 * @param onValueChange Called when the text, the selection or the cursor changes. Pass it back as [value].
 * @param font The font [content] draws the text with. The field uses it to know which character was clicked.
 * @param readOnly Lets the text be selected and copied, but not changed.
 * @param singleLine Keeps the text in one line. When `false` the field also takes all the height it has.
 * @param maxLength The most characters it can have.
 * @param maxLines The most lines it can have when it is not [singleLine].
 * @param visualTransformation Changes how the text is drawn. The field only measures with it, so [content] has
 *   to apply it.
 * @param contentPadding Space between the border and the text, that [content] has to leave.
 * @param interactionSource Where changes of the focus are reported. Pass one to react to them from outside.
 */
@Composable
fun BasicTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    font: Font,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLength: Int = Int.MAX_VALUE,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    contentPadding: PaddingValues = TextFieldDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable (state: TextFieldState) -> Unit,
) {
    val state = rememberTextFieldState()
    val focusManager = LocalFocusManager.current
    val shown = visualTransformation.filter(value.text)
    val masked = visualTransformation is PasswordVisualTransformation
    val seenEdits = state.edits

    SideEffect { if (state.displayPos >= shown.length) state.displayPos = 0 }

    LaunchedEffect(state.isFocused) {
        if (state.isFocused) {
            while (true) {
                val t = System.currentTimeMillis()
                if (t - state.lastBlink > CURSOR_BLINK_INTERVAL_MS) {
                    state.showCursor = !state.showCursor
                    state.lastBlink = t
                }
                delay(50)
            }
        } else {
            state.showCursor = false
        }
    }

    fun latest() = if (state.edits == seenEdits) value else state.lastEdit

    fun scrollToCursor(edited: TextFieldValue) {
        val text = visualTransformation.filter(edited.text)
        val cursor = edited.selection.end
        val (nodeWidth, nodeHeight) = state.layoutInfo
        if (nodeWidth <= 0 || nodeHeight <= 0) return

        if (singleLine) {
            val innerWidth = nodeWidth - contentPadding.left - contentPadding.right
            val visible = font.plainSubstrByWidth(text.drop(state.displayPos), innerWidth)
            val endPos = visible.length + state.displayPos
            if (cursor > endPos) state.displayPos = cursor - font.plainSubstrByWidth(text.take(cursor), innerWidth, true).length
            else if (cursor <= state.displayPos) state.displayPos = cursor
        } else {
            val innerHeight = nodeHeight - contentPadding.top - contentPadding.bottom
            val contentHeight = text.lines().size * font.lineHeight
            val maxScroll = max(0, contentHeight - innerHeight)
            val cursorY = text.take(cursor).count { it == '\n' } * font.lineHeight
            if (cursorY < state.scrollY) state.scrollY = cursorY.toDouble()
            if (cursorY + font.lineHeight > state.scrollY + innerHeight) {
                state.scrollY = (cursorY + font.lineHeight - innerHeight).toDouble()
            }
            state.scrollY = Mth.clamp(state.scrollY, 0.0, maxScroll.toDouble())
        }
    }

    val onValueChangeAndScroll: (TextFieldValue) -> Unit = { v ->
        onValueChange(v)
        state.lastEdit = v
        state.edits++
        scrollToCursor(v)
        state.showCursor = true
        state.lastBlink = System.currentTimeMillis()
    }

    Layout(
        name = "BasicTextField",
        measurePolicy = { _, measurables, constraints ->
            val w = constraints.maxWidth
            val h = if (singleLine) font.lineHeight + contentPadding.top + contentPadding.bottom
            else constraints.maxHeight
            state.layoutInfo = Size(w, h)

            val fixedConstraints = Constraints(minWidth = w, maxWidth = w, minHeight = h, maxHeight = h)
            val placeables = measurables.map { it.measure(fixedConstraints) }
            MeasureResult(w, h) {
                placeables.forEach { it.placeAt(0, 0) }
            }
        },
        modifier = modifier
            .focusable(enabled, interactionSource)
            .onFocusChanged { state.onFocusChange(it.isFocused) }
            .onKeyEvent { _, event ->
                if (!enabled || !state.isFocused) return@onKeyEvent
                // the first escape only leaves the field, the second one closes the screen
                if (event.keyCode == GLFW.GLFW_KEY_ESCAPE) {
                    focusManager.clearFocus()
                    event.consume(true)
                    return@onKeyEvent
                }
                val current = latest()
                var handled = true
                val result = when {
                    Screen.isSelectAll(event.keyCode) -> current.copy(selection = TextRange(0, current.text.length))
                    Screen.isCopy(event.keyCode) -> {
                        if (!masked) Minecraft.getInstance().keyboardHandler.clipboard = current.selectedText
                        current
                    }

                    Screen.isPaste(event.keyCode) && !readOnly -> handlePaste(current, maxLength, maxLines, singleLine)
                    Screen.isCut(event.keyCode) && !readOnly && !masked -> {
                        Minecraft.getInstance().keyboardHandler.clipboard = current.selectedText
                        deleteSelected(current)
                    }

                    !singleLine && !readOnly && event.keyCode in listOf(257, 335) ->
                        if (current.text.lines().size < maxLines) insert(current, "\n") else current

                    else -> {
                        val after = handleMovementKey(event, current, singleLine, readOnly)
                        if (after == current) handled = false
                        after
                    }
                }
                if (result != current) onValueChangeAndScroll(result)
                if (handled || minecraftClient.options.keyInventory.matches(event.keyCode, 0)) event.consume(true)
            }
            .onCharTyped { _, event ->
                if (enabled && !readOnly && state.isFocused && StringUtil.isAllowedChatCharacter(event.codePoint)) {
                    val current = latest()
                    if (current.text.length - current.selection.length < maxLength) {
                        onValueChangeAndScroll(insert(current, event.codePoint.toString()))
                        event.consume(true)
                    }
                }
            }
            .onPointerEvent<LayoutNode>(PointerEventType.Press) { node, event ->
                val (nX, _) = node.absoluteCoords
                val scrollBarX = nX + state.layoutInfo.width - 8
                if (!singleLine && event.mouseX >= scrollBarX && event.mouseX < nX + state.layoutInfo.width) {
                    state.isDraggingScrollbar = true
                } else if (enabled) {
                    val current = latest()
                    val lX = event.mouseX - node.absoluteCoords.x - contentPadding.left
                    val lY = event.mouseY - node.absoluteCoords.y - contentPadding.top
                    val cur = findCursorPos(font, visualTransformation.filter(current.text), lX, lY, state, singleLine)
                    val sel = if (Screen.hasShiftDown()) TextRange(current.selection.start, cur) else TextRange(cur)
                    onValueChangeAndScroll(current.copy(selection = sel))
                }
                event.consume()
            }
            .onPointerEvent<LayoutNode>(PointerEventType.Release) { _, _ -> state.isDraggingScrollbar = false }
            .onDrag<LayoutNode> { node, event ->
                if (state.isDraggingScrollbar) {
                    val contentH = shown.lines().size * font.lineHeight
                    val innerH = state.layoutInfo.height - contentPadding.top - contentPadding.bottom
                    val thumbH = Mth.clamp((innerH * innerH) / contentH, 32, innerH)
                    val maxScroll = (contentH - innerH).coerceAtLeast(1)
                    state.scrollY = Mth.clamp(
                        state.scrollY + event.dragY * maxScroll.toDouble() / (innerH - thumbH),
                        0.0,
                        maxScroll.toDouble()
                    )
                } else if (state.isFocused) {
                    val current = latest()
                    val lX = event.mouseX - node.absoluteCoords.x - contentPadding.left
                    val lY = event.mouseY - node.absoluteCoords.y - contentPadding.top
                    val cur = findCursorPos(font, visualTransformation.filter(current.text), lX, lY, state, singleLine)
                    onValueChangeAndScroll(current.copy(selection = TextRange(current.selection.start, cur)))
                }
                event.consume()
            }
            .onScroll<LayoutNode> { _, event ->
                if (singleLine && !state.isFocused) return@onScroll
                val contentH = shown.lines().size * font.lineHeight
                val innerH = state.layoutInfo.height - contentPadding.top - contentPadding.bottom
                val maxScroll = (contentH - innerH).coerceAtLeast(0)
                state.scrollY = Mth.clamp(state.scrollY - event.scrollY * font.lineHeight / 2.0, 0.0, maxScroll.toDouble())
                event.consume()
            },
    ) { content(state) }
}

private fun findCursorPos(font: Font, text: String, x: Double, y: Double, state: TextFieldState, singleLine: Boolean): Int {
    return if (singleLine) {
        val before = font.plainSubstrByWidth(text.drop(state.displayPos), x.toInt().coerceAtLeast(0)).length
        (state.displayPos + before).coerceAtMost(text.length)
    } else {
        val scrolledY = y + state.scrollY
        val lineIdx = Mth.floor(scrolledY / font.lineHeight).coerceIn(0, text.lines().size - 1)
        val lineText = text.lines()[lineIdx]
        val charIdx = font.plainSubstrByWidth(lineText, x.toInt().coerceAtLeast(0)).length
        text.split('\n').take(lineIdx).sumOf { it.length + 1 } + charIdx
    }
}

private fun insert(value: TextFieldValue, text: String): TextFieldValue {
    val new = value.text.take(value.selection.min) + text + value.text.substring(value.selection.max)
    return TextFieldValue(new, TextRange(value.selection.min + text.length))
}

private fun deleteSelected(value: TextFieldValue): TextFieldValue {
    if (value.selection.length == 0) return value
    return TextFieldValue(
        value.text.take(value.selection.min) + value.text.substring(value.selection.max),
        TextRange(value.selection.min)
    )
}

private fun handlePaste(value: TextFieldValue, maxLength: Int, maxLines: Int, singleLine: Boolean): TextFieldValue {
    var clip = Minecraft.getInstance().keyboardHandler.clipboard
    val avail = maxLength - (value.text.length - value.selection.length)
    if (clip.length > avail) clip = clip.take(avail)
    if (!singleLine) {
        val currentLines = value.text.lines().size
        val linesInSel = value.selectedText.count { it == '\n' }
        val availLines = maxLines - (currentLines - linesInSel)
        var nl = 0
        clip = buildString {
            for (c in clip) {
                if (c == '\n') {
                    nl++
                    if (nl >= availLines) break
                }
                append(c)
            }
        }
    }
    return insert(value, clip)
}

private fun handleMovementKey(event: KeyEvent, value: TextFieldValue, singleLine: Boolean, readOnly: Boolean): TextFieldValue {
    if (readOnly) return when (event.keyCode) {
        262, 263, 264, 265, 268, 269 -> moveKey(event, value, singleLine)
        else -> value
    }
    return moveKey(event, value, singleLine)
}

private fun moveKey(event: KeyEvent, value: TextFieldValue, singleLine: Boolean): TextFieldValue {
    val shift = Screen.hasShiftDown()
    val ctrl = Screen.hasControlDown()
    val text = value.text
    val sel = value.selection
    return when (event.keyCode) {
        GLFW.GLFW_KEY_BACKSPACE -> {
            if (sel.length > 0) deleteSelected(value)
            else if (sel.start == 0) value
            else {
                val p = if (ctrl) findLastWord(text, sel.start) else sel.start - 1
                TextFieldValue(text.take(p) + text.substring(sel.start), TextRange(p))
            }
        }

        GLFW.GLFW_KEY_DELETE -> {
            if (sel.length > 0) deleteSelected(value)
            else if (sel.start == text.length) value
            else {
                val p = if (ctrl) findNextWord(text, sel.start) else sel.start + 1
                TextFieldValue(text.take(sel.start) + text.substring(p), TextRange(sel.start))
            }
        }

        GLFW.GLFW_KEY_LEFT -> {
            val p = when {
                ctrl -> findLastWord(text, sel.end)
                shift || sel.isCollapsed -> (sel.end - 1).coerceAtLeast(0)
                else -> sel.min
            }
            value.copy(selection = if (shift) TextRange(sel.start, p) else TextRange(p))
        }

        GLFW.GLFW_KEY_RIGHT -> {
            val p = when {
                ctrl -> findNextWord(text, sel.end)
                shift || sel.isCollapsed -> (sel.end + 1).coerceAtMost(text.length)
                else -> sel.max
            }
            value.copy(selection = if (shift) TextRange(sel.start, p) else TextRange(p))
        }

        GLFW.GLFW_KEY_UP -> if (!singleLine) moveVertical(value, -1, shift) else value
        GLFW.GLFW_KEY_DOWN -> if (!singleLine) moveVertical(value, 1, shift) else value

        GLFW.GLFW_KEY_HOME -> {
            val nl = text.take(sel.end).lastIndexOf('\n')
            val ls = if (nl == -1) 0 else nl + 1
            value.copy(selection = if (shift) TextRange(sel.start, ls) else TextRange(ls))
        }

        GLFW.GLFW_KEY_END -> {
            val nl = text.indexOf('\n', sel.end)
            val le = if (nl == -1) text.length else nl
            value.copy(selection = if (shift) TextRange(sel.start, le) else TextRange(le))
        }

        else -> value
    }
}

private fun moveVertical(value: TextFieldValue, delta: Int, select: Boolean): TextFieldValue {
    val lines = value.text.lines()
    val cur = value.selection.end
    val curLine = value.text.take(cur).count { it == '\n' }
    val target = (curLine + delta).coerceIn(0, lines.lastIndex)
    if (curLine == target) return value
    val lastNl = value.text.take(cur).lastIndexOf('\n')
    val col = cur - (if (lastNl == -1) 0 else lastNl + 1)
    val tStart = value.text.split('\n').take(target).sumOf { it.length + 1 }
    val newPos = (tStart + col).coerceAtMost(tStart + lines[target].length)
    return value.copy(selection = if (select) TextRange(value.selection.start, newPos) else TextRange(newPos))
}

private fun findNextWord(text: String, from: Int): Int {
    var i = from
    while (i < text.length && text[i] == ' ') i++
    while (i < text.length && text[i] != ' ') i++
    return i
}

private fun findLastWord(text: String, from: Int): Int {
    var i = from - 1
    while (i >= 0 && text[i] == ' ') i--
    while (i >= 0 && text[i] != ' ') i--
    return i + 1
}
