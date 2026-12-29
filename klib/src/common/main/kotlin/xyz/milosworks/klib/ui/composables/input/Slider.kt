package xyz.milosworks.klib.ui.composables.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.theme.WidgetState
import xyz.milosworks.klib.ui.interaction.DragInteraction
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.OngoingInteraction
import xyz.milosworks.klib.ui.interaction.collectIsDraggedAsState
import xyz.milosworks.klib.ui.interaction.collectIsHoveredAsState
import xyz.milosworks.klib.ui.layout.EmptyRenderer
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.layout.containers.BoxMeasurePolicy
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.input.PointerEventType
import xyz.milosworks.klib.ui.modifiers.input.hoverable
import xyz.milosworks.klib.ui.modifiers.input.onDrag
import xyz.milosworks.klib.ui.modifiers.input.onPointerEvent
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.theme.ComposableThemeSource
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.util.GuiGraphicsExtractor
import kotlin.math.roundToInt

private const val SLIDER_MIN_WIDTH = 96
private const val SLIDER_MIN_HEIGHT = 20
private const val SLIDER_THUMB_WIDTH = 8
private const val SLIDER_THUMB_HEIGHT = 20
private const val SLIDER_TRACK_HEIGHT = 2

/** Keeps a value between 0 and 1. */
internal fun normalizeSliderValue(value: Float): Float = value.coerceIn(0f, 1f)

/** Rounds [value] to the closest step. With 0 steps it only keeps it between 0 and 1. */
internal fun snapSliderValue(value: Float, steps: Int): Float {
    if (steps <= 0) return normalizeSliderValue(value)
    val clamped = normalizeSliderValue(value)
    val stepSize = 1f / steps.toFloat()
    return (clamped / stepSize).roundToInt() * stepSize
}

/** Keeps the thumb inside the slider. */
internal fun resolveSliderThumbX(rawThumbX: Int, sliderX: Int, sliderWidth: Int, thumbWidth: Int = SLIDER_THUMB_WIDTH): Int {
    val minThumbX = sliderX
    val maxThumbX = (sliderX + sliderWidth - thumbWidth).coerceAtLeast(minThumbX)
    return rawThumbX.coerceIn(minThumbX, maxThumbX)
}

/**
 * The value under the pointer, from 0 to 1. 0 and 1 are half a thumb inside the slider, where the middle of
 * the thumb is when it is at an end.
 */
internal fun sliderFractionAt(mouseX: Double, sliderX: Int, sliderWidth: Int, thumbWidth: Int = SLIDER_THUMB_WIDTH): Float {
    val trackWidth = (sliderWidth - thumbWidth).coerceAtLeast(1)
    val localX = mouseX - sliderX - thumbWidth / 2.0
    return normalizeSliderValue((localX / trackWidth).toFloat())
}

private fun resolveSliderStateName(theme: ComposableThemeSource, variant: String, enabled: Boolean, hovered: Boolean, dragging: Boolean): String =
    WidgetState.resolve(theme, variant, WidgetState.clicked(dragging), WidgetState.hovered(hovered), enabled = enabled)

/**
 * A slider with no look of its own, to make one that klib does not have.
 *
 * ### Example
 * ```kotlin
 * var value by remember { mutableStateOf(0.5f) }
 * BasicSlider(value = value, onValueChange = { value = it }) { hovered, dragging, normalized ->
 *     Spacer(Modifier.size(100, 4).background(if (dragging) KColor.WHITE else KColor.GRAY))
 * }
 * ```
 *
 * @param value From `0f` to `1f`.
 * @param onValueChange Called with the new value while the slider is clicked or dragged. Pass it back as
 *   [value].
 * @param steps How many steps there are from one end to the other. With `0` it can stop anywhere.
 * @param onValueChangeFinished Called when the click or the drag ends.
 * @param interactionSource Where hovers and drags are reported. Pass one to react to them from outside.
 * @param renderer Draws the slider. If it is drawn from [content] and that has another width, the thumb
 *   won't follow the pointer.
 * @param content Composables inside the slider. It gets whether it is hovered, whether it is being dragged,
 *   and the value.
 */
@Composable
fun BasicSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    steps: Int = 0,
    onValueChangeFinished: () -> Unit = {},
    interactionSource: MutableInteractionSource? = null,
    renderer: Renderer = EmptyRenderer,
    content: @Composable (isHovered: Boolean, isDragging: Boolean, normalizedValue: Float) -> Unit = { _, _, _ -> },
) {
    val normalizedValue = snapSliderValue(value, steps)

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isHovered by source.collectIsHoveredAsState()
    val isDragging by source.collectIsDraggedAsState()

    fun updateFromPointer(node: UINode, mouseX: Double) {
        onValueChange(snapSliderValue(sliderFractionAt(mouseX, node.absoluteCoords.x, node.width), steps))
    }

    // draggable gives how much the cursor moved and this needs where it is
    Layout(
        name = "BasicSlider",
        measurePolicy = remember { BoxMeasurePolicy(Alignment.CenterStart) },
        renderer = renderer,
        modifier = Modifier
            .hoverable(source, enabled)
            .onPointerEvent<LayoutNode>(PointerEventType.Press) { node, event ->
                if (!enabled || event.isConsumed) return@onPointerEvent
                val state = node.interactionState()
                state.cancelPress()
                state.drag = OngoingInteraction(DragInteraction.Start(), source)
                updateFromPointer(node, event.mouseX)
                event.consume(true)
            }
            .onDrag<LayoutNode> { node, event ->
                if (!enabled || node.interactionState().drag == null) return@onDrag
                updateFromPointer(node, event.mouseX)
                event.consume()
            }
            .onPointerEvent<LayoutNode>(PointerEventType.Release) { node, _ ->
                val state = node.interactionState()
                val drag = state.drag ?: return@onPointerEvent
                state.drag = null
                drag.end(DragInteraction.Stop(drag.start))
                onValueChangeFinished()
            }
            .then(modifier),
    ) {
        content(isHovered, isDragging, normalizedValue)
    }
}

/**
 * A horizontal slider drawn with the current theme.
 *
 * @param value From `0f` to `1f`.
 * @param onValueChange Called with the new value while the slider is clicked or dragged. Pass it back as
 *   [value].
 * @param variant Variant of the `"slider"` and `"slider_handle"` themes to draw it with.
 * @param steps How many steps there are from one end to the other. With `0` it can stop anywhere.
 * @param onValueChangeFinished Called when the click or the drag ends.
 * @param interactionSource Where hovers and drags are reported. Pass one to react to them from outside.
 */
@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: String = ThemeVariants.DEFAULT,
    steps: Int = 0,
    onValueChangeFinished: () -> Unit = {},
    interactionSource: MutableInteractionSource? = null,
) {
    val theme = LocalTheme.current
    val trackTheme = theme.getComposableTheme("slider")
    val thumbTheme = theme.getComposableTheme("slider_handle")

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val dragging by source.collectIsDraggedAsState()
    val normalizedValue = snapSliderValue(value, steps)

    BasicSlider(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = source,
        modifier = Modifier.sizeIn(minWidth = SLIDER_MIN_WIDTH, minHeight = SLIDER_MIN_HEIGHT).then(modifier),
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
                val trackY = y + (node.height - SLIDER_TRACK_HEIGHT) / 2
                val trackStart = x + (SLIDER_THUMB_WIDTH / 2)
                val trackEnd = x + node.width - (SLIDER_THUMB_WIDTH / 2)
                val availableTrack = (trackEnd - trackStart).coerceAtLeast(1)
                val fillEnd = trackStart + (availableTrack * normalizedValue).roundToInt()
                val thumbX = resolveSliderThumbX(
                    rawThumbX = fillEnd - (SLIDER_THUMB_WIDTH / 2),
                    sliderX = x,
                    sliderWidth = node.width,
                    thumbWidth = SLIDER_THUMB_WIDTH,
                )
                val thumbY = y + (node.height - SLIDER_THUMB_HEIGHT) / 2

                val stateName = resolveSliderStateName(trackTheme, variant, enabled, hovered, dragging)
                node.renderState = stateName
                val trackPainter = trackTheme.getPainter(stateName, variant)
                val thumbPainter = thumbTheme.getPainter(stateName, variant)

                val fillColor = if (enabled) 0xFF6BA8FF.toInt() else 0xFF5A5A5A.toInt()

                drawPainter(trackPainter, x, y, node.width, node.height)
                fill(trackStart, trackY, fillEnd, trackY + SLIDER_TRACK_HEIGHT, fillColor)
                drawPainter(thumbPainter, thumbX, thumbY, SLIDER_THUMB_WIDTH, SLIDER_THUMB_HEIGHT)
            }
        },
    )
}
