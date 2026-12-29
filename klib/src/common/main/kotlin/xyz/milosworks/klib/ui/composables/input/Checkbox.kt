package xyz.milosworks.klib.ui.composables.input

import androidx.compose.runtime.*
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.theme.TextureStates
import xyz.milosworks.klib.ui.composables.theme.WidgetState
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.collectIsHoveredAsState
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.BoxMeasurePolicy
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.debug
import xyz.milosworks.klib.ui.modifiers.input.PointerIcon
import xyz.milosworks.klib.ui.modifiers.input.clickable
import xyz.milosworks.klib.ui.modifiers.input.hoverable
import xyz.milosworks.klib.ui.modifiers.input.pointerHoverIcon
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.theme.minSize
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.util.GuiGraphicsExtractor

/**
 * A checkbox drawn with the current theme. It does not change on its own, so pass the value of
 * [onCheckedChange] back as [checked].
 *
 * @param texture Name of the theme to draw it with.
 * @param variant Variant of that theme. See [ThemeVariants].
 * @param interactionSource Where presses and hovers are reported. Pass one to react to them from outside.
 */
@Composable
fun Checkbox(
    checked: Boolean = false,
    modifier: Modifier = Modifier,
    texture: String = "checkbox",
    variant: String = ThemeVariants.DEFAULT,
    interactionSource: MutableInteractionSource? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    val theme = LocalTheme.current
    val composableTheme = theme.getComposableTheme(texture)
    val sizeModifier = composableTheme.getPainter(TextureStates.DEFAULT, variant).minSize()

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isHovered by source.collectIsHoveredAsState()

    Box(
        modifier = Modifier
            .debug("Hovered: $isHovered")
            .clickable(source) { onCheckedChange(!checked) }
            .hoverable(source)
            .pointerHoverIcon(PointerIcon.Hand)
            .then(sizeModifier)
            .then(modifier),
    ) {
        Layout(
            name = "Checkbox",
            measurePolicy = BoxMeasurePolicy(Alignment.Center),
            renderer = object : Renderer {
                override fun render(
                    node: UINode,
                    x: Int,
                    y: Int,
                    guiGraphics: GuiGraphicsExtractor,
                    mouseX: Int,
                    mouseY: Int,
                    partialTick: Float
                ) = guiGraphics {
                    val stateKey = WidgetState.resolve(
                        composableTheme, variant,
                        WidgetState.clicked(checked), WidgetState.hovered(isHovered),
                    )
                    node.renderState = stateKey
                    val painter = composableTheme.getPainter(stateKey, variant)

                    drawPainter(painter, x, y, node.width, node.height)
                }
            },
            modifier = sizeModifier
        )
    }
}
