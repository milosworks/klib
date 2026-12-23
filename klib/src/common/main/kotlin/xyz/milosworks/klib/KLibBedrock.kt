package xyz.milosworks.klib

import xyz.milosworks.klib.ui.composables.theme.TextureStates
import xyz.milosworks.klib.ui.layout.primitive.Size
import xyz.milosworks.klib.ui.modifiers.core.DrawScope
import xyz.milosworks.klib.ui.theme.CustomPainter
import xyz.milosworks.klib.ui.theme.DrawableComposableTheme
import xyz.milosworks.klib.ui.theme.DrawableThemeRegistry
import xyz.milosworks.klib.ui.theme.Painter
import xyz.milosworks.klib.ui.theme.ThemeData
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.ui.util.extensions.BevelColors
import xyz.milosworks.klib.ui.util.extensions.bevel

private const val BEDROCK_TYPE = "bedrock"

private val BORDER = KColor.ofRgb(0x1E1E1F)
private val SCREEN = KColor.ofRgb(0x313233)
private val INNER_PRESSED = KColor.ofRgb(0x484A4A)
private val SUNKEN = KColor.ofRgb(0x1F2021)
private val ACCENT = KColor.ofRgb(0x3C8527)
private val TEXT = KColor.WHITE
private val TEXT_MUTED = KColor.ofRgb(0x8C8D90)

private val PANEL = BevelColors(SCREEN, INNER_PRESSED, SCREEN, BORDER)
private val BUTTON = BevelColors(KColor.ofRgb(0x48494A), KColor.ofRgb(0x6E6E6F), SCREEN, BORDER)
private val BUTTON_HOVERED = BevelColors(KColor.ofRgb(0x58585A), KColor.ofRgb(0x949294), SCREEN, BORDER)
private val BUTTON_PRESSED = BevelColors(KColor.ofRgb(0x38393A), INNER_PRESSED, SCREEN, BORDER)

private const val SWITCH_WIDTH = 26
private const val SWITCH_HEIGHT = 14
private const val SWITCH_MARK_INSET = 4

private val javaTheme = ThemeData(ThemeVariants.DEFAULT, "java", KColor.DARK_GRAY, KColor.WHITE, KLib.ID)

internal val bedrockTheme = ThemeData(
    ThemeVariants.DEFAULT,
    BEDROCK_TYPE,
    KColor.WHITE,
    KColor.WHITE,
    KLib.ID,
    javaTheme,
)

private val panel = CustomPainter { bevel(PANEL, shadowThickness = 0) }

private val buttonIdle = CustomPainter { bevel(BUTTON) }
private val buttonHovered = CustomPainter { bevel(BUTTON_HOVERED) }
private val buttonPressed = CustomPainter { bevel(BUTTON_PRESSED, press = 1) }

private fun DrawScope.toggle(on: Boolean, hovered: Boolean) {
    val top = y + 1
    val bottom = y + height
    val right = x + width
    val knobSize = height
    val track = width - knobSize

    guiGraphics.fill(x, top, x + track, bottom, BORDER.argb)
    guiGraphics.fill(x + 1, top + 1, x + track, bottom - 1, ACCENT.argb)

    val off = x + knobSize
    guiGraphics.fill(off, top, right, bottom, BORDER.argb)
    guiGraphics.fill(off, top + 1, right - 1, bottom - 1, SUNKEN.argb)

    val markTop = y + SWITCH_MARK_INSET
    val markBottom = bottom - SWITCH_MARK_INSET + 1
    val size = markBottom - markTop
    val onMark = x + track / 2
    val offMark = right - 1 - track / 2

    guiGraphics.fill(onMark, markTop, onMark + 1, markBottom, TEXT.argb)

    val left = offMark - size / 2
    guiGraphics.fill(left, markTop + 1, left + 1, markBottom - 1, TEXT_MUTED.argb)
    guiGraphics.fill(left + size - 1, markTop + 1, left + size, markBottom - 1, TEXT_MUTED.argb)
    guiGraphics.fill(left + 1, markTop, left + size - 1, markTop + 1, TEXT_MUTED.argb)
    guiGraphics.fill(left + 1, markBottom - 1, left + size - 1, markBottom, TEXT_MUTED.argb)

    val knobLeft = if (on) x + track else x
    guiGraphics.bevel(knobLeft, y, knobSize, height, if (hovered) BUTTON_HOVERED else BUTTON)
}

private val switchSize = Size(SWITCH_WIDTH, SWITCH_HEIGHT)
private val switchOff = CustomPainter(switchSize) { toggle(on = false, hovered = false) }
private val switchOffHovered = CustomPainter(switchSize) { toggle(on = false, hovered = true) }
private val switchOn = CustomPainter(switchSize) { toggle(on = true, hovered = false) }
private val switchOnHovered = CustomPainter(switchSize) { toggle(on = true, hovered = true) }
private val switchThumb = CustomPainter(Size(0, 0)) {}

private fun drawn(composable: String, paint: (String) -> Painter?) =
    DrawableThemeRegistry.register(
        KLib.ID, type = BEDROCK_TYPE, composable = composable,
        theme = DrawableComposableTheme(fallback = { javaTheme.getComposableTheme(composable) }) { state, _ -> paint(state) },
    )

internal fun registerBedrockTheme() {
    drawn("surface") { if (it == TextureStates.DEFAULT) panel else null }

    drawn("button") {
        when (it) {
            TextureStates.DEFAULT -> buttonIdle
            TextureStates.HOVERED -> buttonHovered
            TextureStates.CLICKED, TextureStates.CLICKED_AND_HOVERED -> buttonPressed
            else -> null
        }
    }

    drawn("switch_track") {
        when (it) {
            TextureStates.DEFAULT -> switchOff
            TextureStates.HOVERED -> switchOffHovered
            TextureStates.CLICKED -> switchOn
            TextureStates.CLICKED_AND_HOVERED -> switchOnHovered
            else -> null
        }
    }

    drawn("switch_thumb") { switchThumb }
}
