package xyz.milosworks.klib.ui.composables.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.theme.TextureStates
import xyz.milosworks.klib.ui.composables.theme.WidgetState
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.collectIsHoveredAsState
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.BoxMeasurePolicy
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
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
 * One of several options where only one can be selected. [RadioGroup] makes a list of them with labels.
 *
 * @param onSelect Called when it is clicked and it was not selected yet.
 * @param texture Name of the theme to draw it with.
 * @param variant Variant of that theme. See [ThemeVariants].
 * @param interactionSource Where presses and hovers are reported. Pass one to react to them from outside.
 */
@Composable
fun RadioButton(
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    texture: String = "radio",
    variant: String = ThemeVariants.DEFAULT,
    interactionSource: MutableInteractionSource? = null,
) {
    val theme = LocalTheme.current
    val composableTheme = theme.getComposableTheme(texture)
    val measurePolicy = remember { BoxMeasurePolicy(Alignment.Center) }
    val sizeModifier = composableTheme.getPainter(TextureStates.DEFAULT, variant).minSize()

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()

    Box(
        modifier = Modifier
            .debug("Enabled: $enabled")
            .clickable(source, enabled) { if (!selected) onSelect() }
            .hoverable(source, enabled)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .then(sizeModifier)
            .then(modifier),
        contentAlignment = Alignment.Center,
    ) {
        Layout(
            name = "RadioButton",
            measurePolicy = measurePolicy,
            modifier = sizeModifier,
            renderer = object : Renderer {
                override fun render(
                    node: UINode,
                    x: Int,
                    y: Int,
                    guiGraphics: GuiGraphicsExtractor,
                    mouseX: Int,
                    mouseY: Int,
                    partialTick: Float,
                ) = guiGraphics {
                    val stateKey = WidgetState.resolve(
                        composableTheme, variant,
                        WidgetState.clicked(selected), WidgetState.hovered(hovered),
                        enabled = enabled,
                    )
                    node.renderState = stateKey
                    val painter = composableTheme.getPainter(stateKey, variant)

                    drawPainter(painter, x, y, node.width, node.height)
                }
            },
        )
    }
}

/** An option of a [RadioGroup]. */
data class RadioOption<T>(
    val value: T,
    val label: Component,
    val enabled: Boolean = true,
)

/**
 * A list of options with labels, where only one can be selected.
 *
 * @param selected The value of the selected option, or `null` for none.
 * @param onSelected Called with the value of the option that was clicked. Pass it back as [selected].
 * @param optionSpacing Space between the options, in pixels.
 */
@Composable
fun <T> RadioGroup(
    options: List<RadioOption<T>>,
    selected: T?,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionSpacing: Int = 3,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(optionSpacing)) {
        options.forEach { option ->
            Row(horizontalArrangement = Arrangement.spacedBy(4), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = option.value == selected,
                    enabled = option.enabled,
                    onSelect = { onSelected(option.value) },
                )
                Text(option.label, dropShadow = false)
            }
        }
    }
}
