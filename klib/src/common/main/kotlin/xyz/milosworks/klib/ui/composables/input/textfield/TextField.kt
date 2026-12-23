package xyz.milosworks.klib.ui.composables.input.textfield

import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.renderer.RenderType
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.Mth
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.basic.LocalTextStyle
import xyz.milosworks.klib.ui.composables.basic.fit
import xyz.milosworks.klib.ui.composables.theme.WidgetState
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.position.padding.PaddingValues
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.ui.util.extensions.depthTested
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.ui.util.extensions.pose
import xyz.milosworks.klib.ui.util.extensions.scissor
import kotlin.math.max
import kotlin.math.min

private val SCROLLER_SPRITE = ResourceLocation.withDefaultNamespace("widget/scroller")
private const val SCROLL_BAR_W = 8

/**
 * A text field drawn with the current theme. It takes all the width it has, so give it one with
 * `Modifier.width`. To read or change what is selected, use the one that takes a [TextFieldValue].
 *
 * @param readOnly Lets the text be selected and copied, but not changed.
 * @param placeholder Text shown while the field is empty, in gray unless it has its own color.
 * @param visualTransformation Changes how the text is drawn, for example with [PasswordVisualTransformation].
 * @param singleLine Keeps the text in one line. When `false` the field also takes all the height it has.
 * @param maxLength The most characters it can have.
 * @param maxLines The most lines it can have when it is not [singleLine].
 * @param texture Name of the theme to draw it with.
 * @param variant Variant of that theme. See [ThemeVariants].
 */
@Composable
@NonRestartableComposable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textColor: KColor = KColor.ofRgb(0xE0E0E0),
    cursorColor: KColor = KColor.ofRgb(0xFFD0D0D0.toInt()),
    selectionColor: KColor = KColor.ofRgb(-16776961),
    font: Font = Minecraft.getInstance().font,
    dropShadow: Boolean = LocalTextStyle.current.dropShadow ?: true,
    placeholder: Component? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    maxLength: Int = Int.MAX_VALUE,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    texture: String = "text_field",
    variant: String = ThemeVariants.DEFAULT,
    contentPadding: PaddingValues = TextFieldDefaults.ContentPadding,
) {
    var edits by remember { mutableStateOf(0) }
    var lastEdit by remember { mutableStateOf(TextFieldValue(value)) }
    val seenEdits = edits

    TextField(
        value = if (lastEdit.text == value) lastEdit else lastEdit.withText(value),
        onValueChange = {
            val before = if (edits == seenEdits) value else lastEdit.text
            if (it.text != before) onValueChange(it.text)
            lastEdit = it
            edits++
        },
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textColor = textColor,
        cursorColor = cursorColor,
        selectionColor = selectionColor,
        font = font,
        dropShadow = dropShadow,
        placeholder = placeholder,
        visualTransformation = visualTransformation,
        singleLine = singleLine,
        maxLength = maxLength,
        maxLines = maxLines,
        texture = texture,
        variant = variant,
        contentPadding = contentPadding,
    )
}

/**
 * A text field drawn with the current theme, where you can also read and change what is selected. It takes
 * all the width it has, so give it one with `Modifier.width`. If you only need the text, use the one that
 * takes a `String`. To draw your own field, use [BasicTextField].
 *
 * @param onValueChange Called when the text, the selection or the cursor changes. Pass it back as [value].
 * @param readOnly Lets the text be selected and copied, but not changed.
 * @param placeholder Text shown while the field is empty, in gray unless it has its own color.
 * @param visualTransformation Changes how the text is drawn, for example with [PasswordVisualTransformation].
 * @param singleLine Keeps the text in one line. When `false` the field also takes all the height it has.
 * @param maxLength The most characters it can have.
 * @param maxLines The most lines it can have when it is not [singleLine].
 * @param texture Name of the theme to draw it with.
 * @param variant Variant of that theme. See [ThemeVariants].
 */
@Composable
fun TextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textColor: KColor = KColor.ofRgb(0xE0E0E0),
    cursorColor: KColor = KColor.ofRgb(0xFFD0D0D0.toInt()),
    selectionColor: KColor = KColor.ofRgb(-16776961),
    font: Font = Minecraft.getInstance().font,
    dropShadow: Boolean = LocalTextStyle.current.dropShadow ?: true,
    placeholder: Component? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    maxLength: Int = Int.MAX_VALUE,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    texture: String = "text_field",
    variant: String = ThemeVariants.DEFAULT,
    contentPadding: PaddingValues = TextFieldDefaults.ContentPadding,
) {
    val composableTheme = LocalTheme.current.getComposableTheme(texture)
    val shown = value.copy(text = visualTransformation.filter(value.text))

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        font = font,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        singleLine = singleLine,
        maxLength = maxLength,
        maxLines = maxLines,
        visualTransformation = visualTransformation,
        contentPadding = contentPadding,
    ) { state ->
        Layout(
            name = "TextField",
            measurePolicy = { _, _, constraints -> MeasureResult(constraints.maxWidth, constraints.maxHeight) {} },
            renderer = object : Renderer {
                override fun render(
                    node: UINode,
                    x: Int,
                    y: Int,
                    guiGraphics: GuiGraphics,
                    mouseX: Int,
                    mouseY: Int,
                    partialTick: Float,
                ) = guiGraphics {
                    val (w, h) = state.layoutInfo
                    if (w <= 0 || h <= 0) return@guiGraphics

                    val stateKey = WidgetState.resolve(
                        composableTheme, variant,
                        WidgetState.clicked(enabled && state.isFocused),
                        enabled = enabled,
                    )
                    node.renderState = stateKey
                    drawPainter(composableTheme.getPainter(stateKey, variant), x, y, w, h)

                    val cw = w - contentPadding.left - contentPadding.right
                    val ch = h - contentPadding.top - contentPadding.bottom
                    val cx = x + contentPadding.left
                    val cy = y + contentPadding.top
                    val cursor = if (state.showCursor && state.isFocused) cursorColor.argb else 0

                    if (placeholder != null && value.text.isEmpty()) {
                        drawString(font, font.fit(placeholder, cw), cx, cy, KColor.GRAY.argb, dropShadow)
                    }

                    if (singleLine) {
                        pose {
                            translate(cx.toDouble(), cy.toDouble(), 0.0)
                            renderSingleLine(
                                shown, font, state, cw, textColor.argb, cursor, selectionColor.argb, dropShadow,
                            )
                        }
                        return@guiGraphics
                    }

                    val lines = shown.text.lines()
                    scissor(cx, cy, cx + cw, cy + ch) {
                        pose {
                            translate(cx.toDouble(), cy - state.scrollY, 0.0)
                            renderMultiLine(shown, font, lines, cursor, selectionColor.argb, textColor.argb, dropShadow)
                        }
                    }

                    val contentH = lines.size * font.lineHeight
                    if (contentH > ch) renderScrollBar(x + w - SCROLL_BAR_W, cy, ch, contentH, state.scrollY)
                }
            },
        )
    }
}

private fun TextFieldValue.withText(text: String): TextFieldValue {
    val rest = this.text.drop(selection.end)
    val cursor = if (text.endsWith(rest)) text.length - rest.length else selection.end.coerceAtMost(text.length)
    return TextFieldValue(text, TextRange(cursor))
}

private fun GuiGraphics.renderSingleLine(
    value: TextFieldValue,
    font: Font,
    state: TextFieldState,
    width: Int,
    tc: Int,
    cc: Int,
    sc: Int,
    dropShadow: Boolean,
) {
    val sel = value.selection
    val visible = font.plainSubstrByWidth(value.text.drop(state.displayPos), width)
    fun edge(index: Int) = font.width(visible.take((index - state.displayPos).coerceAtLeast(0)))

    drawString(font, visible, 0, 0, tc, dropShadow)
    if (sel.length > 0) fill(RenderType.guiTextHighlight(), edge(sel.min), 0, edge(sel.max), font.lineHeight, sc)
    if (cc != 0 && sel.isCollapsed && sel.start - state.displayPos in 0..visible.length) {
        val cx = edge(sel.start)
        fill(cx, 0, cx + 1, font.lineHeight, cc)
    }
}

private fun GuiGraphics.renderMultiLine(
    value: TextFieldValue,
    font: Font,
    lines: List<String>,
    cc: Int,
    sc: Int,
    tc: Int,
    dropShadow: Boolean,
) {
    val text = value.text
    val sel = value.selection
    var y = 0
    var charIdx = 0
    for (line in lines) {
        drawString(font, line, 0, y, tc, dropShadow)
        if (sel.length > 0) {
            val ls = charIdx
            val le = ls + line.length
            if (sel.min <= le && sel.max >= ls) {
                val sil = max(sel.min, ls) - ls
                val eil = min(sel.max, le) - ls
                val sx = font.width(line.take(sil))
                val ex = font.width(line.take(eil))
                fill(RenderType.guiTextHighlight(), sx, y, ex, y + font.lineHeight, sc)
            }
        }
        y += font.lineHeight
        charIdx += line.length + 1
    }
    if (cc != 0 && sel.isCollapsed) {
        val before = text.take(sel.start)
        val li = before.count { it == '\n' }
        val nl = before.lastIndexOf('\n')
        val col = sel.start - (if (nl == -1) 0 else nl + 1)
        if (li < lines.size) {
            val curX = font.width(lines[li].substring(0, col.coerceAtMost(lines[li].length)))
            val curY = li * font.lineHeight
            fill(curX, curY, curX + 1, curY + font.lineHeight, cc)
        }
    }
}

private fun GuiGraphics.renderScrollBar(x: Int, y: Int, innerH: Int, contentH: Int, scrollY: Double) {
    val thumbH = Mth.clamp((innerH * innerH) / contentH, 32, innerH)
    val maxScroll = (contentH - innerH).coerceAtLeast(1)
    val sby = y + Mth.clamp(
        (scrollY * (innerH - thumbH)) / maxScroll,
        0.0,
        (innerH - thumbH).toDouble()
    ).toInt()
    depthTested { blitSprite(SCROLLER_SPRITE, x, sby, SCROLL_BAR_W, thumbH) }
}
