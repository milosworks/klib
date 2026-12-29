package xyz.milosworks.klib.ui.composables.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import xyz.milosworks.klib.ui.animation.AnimationSpec
import xyz.milosworks.klib.ui.animation.Easings
import xyz.milosworks.klib.ui.animation.animateIntAsState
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
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.util.GuiGraphicsExtractor
import kotlin.time.Duration.Companion.milliseconds

/** Used when the theme does not have a size of its own. */
private const val SWITCH_MIN_WIDTH = 34
private const val SWITCH_MIN_HEIGHT = 18
private const val SWITCH_PADDING = 2
private const val SWITCH_THUMB_SIZE = 14

/** Keeps the thumb inside the switch. */
internal fun resolveSwitchThumbOffset(thumbOffset: Int, trackWidth: Int, thumbSize: Int = SWITCH_THUMB_SIZE): Int {
    val minOffset = SWITCH_PADDING
    val maxOffset = (trackWidth - thumbSize - SWITCH_PADDING).coerceAtLeast(minOffset)
    return thumbOffset.coerceIn(minOffset, maxOffset)
}

/**
 * A switch to turn something on and off, drawn with the current theme. It does not change on its own, so
 * pass the value of [onCheckedChange] back as [checked].
 *
 * @param trackTexture Name of the theme for the background. The switch is at least as big as its texture.
 * @param thumbTexture Name of the theme for the part that moves. It is not drawn if its texture has no
 *   width, for themes that already have it in the background.
 * @param variant Variant of both themes. See [ThemeVariants].
 * @param interactionSource Where presses and hovers are reported. Pass one to react to them from outside.
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trackTexture: String = "switch_track",
    thumbTexture: String = "switch_thumb",
    variant: String = ThemeVariants.DEFAULT,
    interactionSource: MutableInteractionSource? = null,
) {
    val theme = LocalTheme.current
    val trackTheme = theme.getComposableTheme(trackTexture)
    val thumbTheme = theme.getComposableTheme(thumbTexture)
    val measurePolicy = remember { BoxMeasurePolicy(Alignment.CenterStart) }

    val trackSize = trackTheme.getPainter(TextureStates.DEFAULT, variant).intrinsicSize
    val trackWidth = trackSize?.width ?: SWITCH_MIN_WIDTH
    val thumbSize = thumbTheme.getPainter(TextureStates.DEFAULT, variant).intrinsicSize?.width
        ?: SWITCH_THUMB_SIZE

    val sizeModifier = Modifier.sizeIn(
        minWidth = trackWidth,
        minHeight = trackSize?.height ?: SWITCH_MIN_HEIGHT,
    )
    val thumbOffset by animateIntAsState(
        targetValue = if (checked) trackWidth - thumbSize - SWITCH_PADDING else SWITCH_PADDING,
        animationSpec = AnimationSpec(durationMillis = 140.milliseconds, easing = Easings.OutCubic),
    )

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()

    Box(
        modifier = Modifier
            .debug("Enabled: $enabled")
            .clickable(source, enabled) { onCheckedChange(!checked) }
            .hoverable(source, enabled)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .then(sizeModifier)
            .then(modifier),
        contentAlignment = Alignment.Center,
    ) {
        Layout(
            name = "Switch",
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
                    val trackStateKey = WidgetState.resolve(
                        trackTheme, variant,
                        WidgetState.clicked(checked), WidgetState.hovered(hovered),
                        enabled = enabled,
                    )
                    node.renderState = trackStateKey
                    val trackPainter = trackTheme.getPainter(trackStateKey, variant)
                    val thumbPainter = thumbTheme.getPainter(
                        WidgetState.resolve(thumbTheme, variant, enabled = enabled),
                        variant
                    )

                    drawPainter(trackPainter, x, y, node.width, node.height)

                    if (thumbSize <= 0) return@guiGraphics

                    val thumbX = x + resolveSwitchThumbOffset(thumbOffset, node.width, thumbSize)
                    val thumbY = y + ((node.height - thumbSize) / 2)
                    drawPainter(thumbPainter, thumbX, thumbY, thumbSize, thumbSize)
                }
            },
        )
    }
}
