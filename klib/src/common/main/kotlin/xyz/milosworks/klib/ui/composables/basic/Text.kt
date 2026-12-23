package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.layout.primitive.Size
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.ui.util.extensions.pose
import xyz.milosworks.klib.util.minecraftClient
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.locale.Language
import net.minecraft.network.chat.CommonComponents
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.FormattedText
import net.minecraft.network.chat.Style
import net.minecraft.util.FormattedCharSequence
import kotlin.math.roundToInt

/**
 * The size of [text] in a single line, in pixels.
 *
 * @param scale The `fontScale` it is drawn with.
 */
fun getTextSize(
    text: Component,
    scale: Float = 1f,
    font: Font = minecraftClient.font,
): Size = Size((font.width(text) * scale).toInt(), (font.lineHeight * scale).toInt())

/** Keeps the lines that were measured to draw them later. */
private class TextLayout {
    var lines: List<FormattedCharSequence> = emptyList()
}

/**
 * Draws a [Component] with the font of Minecraft. The text wraps when it is wider than the space it has,
 * and lines that don't fit in the height are not drawn. With `softWrap = false` it stays in one line and
 * can go out of its container. The size, the color and the shadow come from [LocalTextStyle] unless you
 * pass them.
 *
 * ### Example
 * ```kotlin
 * Text(
 *     text = Component.literal("Hello, klib!"),
 *     fontScale = 1.5f,
 *     color = KColor.YELLOW,
 * )
 * ```
 *
 * @param fontScale Size of the text, `1f` is the normal one.
 * @param overflow What to do with the text that does not fit. See [TextOverflow].
 * @param maxLines The most lines it can have, the rest are not drawn.
 */
@Composable
fun Text(
    text: Component,
    fontScale: Float = LocalTextStyle.current.fontScale ?: 1f,
    font: Font = minecraftClient.font,
    color: KColor = LocalTextStyle.current.color ?: LocalTheme.current.lightTextColor,
    dropShadow: Boolean = LocalTextStyle.current.dropShadow ?: true,
    overflow: TextOverflow = TextOverflow.Visible,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier,
) {
    val layout = remember { TextLayout() }
    val lineHeight = (font.lineHeight * fontScale).roundToInt().coerceAtLeast(1)

    Layout(
        name = "Text",
        measurePolicy = { _, _, constraints ->
            val linesThatFit = if (constraints.maxHeight == Int.MAX_VALUE) Int.MAX_VALUE
            else (constraints.maxHeight / lineHeight).coerceAtLeast(1)
            layout.lines = wrapText(
                text, font, fontScale, constraints.maxWidth, softWrap, minOf(maxLines, linesThatFit), overflow,
            )

            val widest = layout.lines.maxOfOrNull { (font.width(it) * fontScale).roundToInt() } ?: 0
            MeasureResult(
                widest.coerceIn(constraints.minWidth, constraints.maxWidth),
                (layout.lines.size * lineHeight).coerceIn(constraints.minHeight, constraints.maxHeight),
            ) {}
        },
        renderer = object : Renderer {
            override fun render(
                node: UINode,
                x: Int, y: Int,
                guiGraphics: GuiGraphics,
                mouseX: Int, mouseY: Int,
                partialTick: Float,
            ) = guiGraphics {
                if (fontScale != 1f) {
                    pose {
                        scale(fontScale, fontScale, fontScale)
                        translate(x / fontScale, y / fontScale, 0f)
                        layout.lines.forEachIndexed { index, line ->
                            drawString(font, line, 0, index * font.lineHeight, color.argb, dropShadow)
                        }
                    }
                } else {
                    layout.lines.forEachIndexed { index, line ->
                        drawString(font, line, x, y + index * font.lineHeight, color.argb, dropShadow)
                    }
                }
            }
        },
        modifier = modifier,
    )
}

/**
 * Splits [text] into the lines that fit in [maxWidth] screen pixels at [fontScale], capped at
 * [maxLines]. Returns one unwrapped line when [softWrap] is off, only one line is allowed or the
 * width is unbounded.
 */
private fun wrapText(
    text: Component,
    font: Font,
    fontScale: Float,
    maxWidth: Int,
    softWrap: Boolean,
    maxLines: Int,
    overflow: TextOverflow,
): List<FormattedCharSequence> {
    if (maxWidth == Int.MAX_VALUE) return listOf(text.visualOrderText)

    // Font.split doesn't know about the scale
    val fontWidth = (maxWidth / fontScale).toInt().coerceAtLeast(1)
    val ellipsis = overflow == TextOverflow.Ellipsis

    if (!softWrap || maxLines <= 1) {
        return listOf(if (ellipsis) font.fit(text, fontWidth) else text.visualOrderText)
    }

    val lines = font.split(text, fontWidth)
    if (!ellipsis || lines.size <= maxLines) return lines.take(maxLines)

    val last = font.splitter.splitLines(text, fontWidth, Style.EMPTY)[maxLines - 1]
    return lines.take(maxLines - 1) + font.cut(last, fontWidth)
}

internal fun Font.fit(text: Component, width: Int): FormattedCharSequence =
    if (width(text) <= width) text.visualOrderText else cut(text, width)

private fun Font.cut(text: FormattedText, width: Int): FormattedCharSequence {
    val head = substrByWidth(text, width - width(CommonComponents.ELLIPSIS))

    return Language.getInstance().getVisualOrder(FormattedText.composite(head, CommonComponents.ELLIPSIS))
}
