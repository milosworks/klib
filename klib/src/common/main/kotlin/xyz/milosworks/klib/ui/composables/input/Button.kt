package xyz.milosworks.klib.ui.composables.input

import androidx.compose.runtime.*
import xyz.milosworks.klib.ui.animation.AnimationSpec
import xyz.milosworks.klib.ui.animation.Easings
import xyz.milosworks.klib.ui.animation.animateIntAsState
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.theme.TextureStates
import xyz.milosworks.klib.ui.composables.theme.WidgetState
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.collectIsHoveredAsState
import xyz.milosworks.klib.ui.interaction.collectIsPressedAsState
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
import xyz.milosworks.klib.ui.modifiers.position.offset
import xyz.milosworks.klib.ui.modifiers.position.padding.PaddingValues
import xyz.milosworks.klib.ui.modifiers.position.padding.padding
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.theme.minSize
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.util.GuiGraphicsExtractor
import kotlin.time.Duration.Companion.milliseconds

/** Defaults used by [Button]. */
object ButtonDefaults {
    /** Space between a button's edge and its content, sized to match vanilla's 20px-tall button. */
    val ContentPadding = PaddingValues(left = 8, right = 8, top = 5, bottom = 5)
}

/**
 * A button drawn with the current theme. It moves down a pixel while it is pressed. To make one with
 * another look, use [clickable] and [hoverable] on any composable.
 *
 * @param texture Name of the theme to draw it with.
 * @param variant Variant of that theme. See [ThemeVariants].
 * @param interactionSource Where presses and hovers are reported. Pass one to react to them from outside.
 */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    texture: String = "button",
    variant: String = ThemeVariants.DEFAULT,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit = {}
) {
    val theme = LocalTheme.current
    val composableTheme = theme.getComposableTheme(texture)
    val measurePolicy = remember { BoxMeasurePolicy(Alignment.Center) }

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isHovered by source.collectIsHoveredAsState()
    val isPressed by source.collectIsPressedAsState()

    Box(
        modifier = Modifier
            .debug("Enabled: $enabled")
            .clickable(source, enabled, onClick)
            .hoverable(source, enabled)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .then(modifier),
        contentAlignment = Alignment.Center,
    ) {
        val pressOffset by animateIntAsState(
            targetValue = if (isPressed) 1 else 0,
            animationSpec = AnimationSpec(durationMillis = 90.milliseconds, easing = Easings.OutCubic),
        )

        Layout(
            name = "Button",
            content = content,
            measurePolicy = measurePolicy,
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
                        WidgetState.clicked(isPressed), WidgetState.hovered(isHovered),
                        enabled = enabled,
                    )
                    node.renderState = stateKey
                    val painter = composableTheme.getPainter(stateKey, variant)

                    drawPainter(painter, x, y, node.width, node.height)
                }
            },
            // `modifier` already went to the outer Box
            modifier = composableTheme.getPainter(TextureStates.DEFAULT, variant).minSize()
                .padding(contentPadding)
                .offset(x = 0, y = pressOffset)
        )
    }
}
