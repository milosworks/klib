package xyz.milosworks.klib.ui.composables.containers

import androidx.compose.runtime.*
import com.mojang.blaze3d.platform.InputConstants
import xyz.milosworks.klib.util.GuiGraphicsExtractor
import xyz.milosworks.klib.util.Util
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.data.LocalSlotClipBounds
import xyz.milosworks.klib.ui.composables.data.SlotClipSource
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.measure.*
import xyz.milosworks.klib.ui.modifiers.core.Constraints
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.input.*
import xyz.milosworks.klib.ui.modifiers.layout.ClipsPointerModifier
import xyz.milosworks.klib.ui.modifiers.layout.onGloballyPositioned
import xyz.milosworks.klib.ui.modifiers.layout.onSizeChanged
import xyz.milosworks.klib.ui.composables.theme.TextureStates
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.ui.util.extensions.invoke
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private const val SCROLLBAR_THICKNESS = 4
private const val SCROLL_SENSITIVITY = 15.0
private const val SCROLLBAR_FADE_DURATION_MS = 1000L
private const val MIN_SCROLLBAR_THUMB_SIZE = 10
private const val SCROLL_SNAP_EPSILON = 0.1

/** Which way a [Scrollable] moves. */
enum class ScrollDirection {
    VERTICAL, HORIZONTAL;

    /** Returns [horizontal] or [vertical] depending on the direction. */
    fun choose(horizontal: Double, vertical: Double): Double =
        if (this == VERTICAL) vertical else horizontal
}

/**
 * The position of a [Scrollable]. Create it with [rememberScrollableState] and pass it to read or change
 * the position from outside.
 */
@Stable
class ScrollableState {
    /** Where it is scrolling to, in pixels. [currentScrollPosition] gets there little by little. */
    var scrollOffset by mutableStateOf(0.0)
    /** The position that is drawn, in pixels. */
    var currentScrollPosition by mutableStateOf(0.0)
    /** How far it can scroll, in pixels. */
    var maxScroll by mutableStateOf(0)
    /** Height of the content in pixels, or its width if it scrolls horizontally. */
    var childSize by mutableStateOf(0)
    /** Height of the visible area in pixels, or its width if it scrolls horizontally. */
    var containerSize by mutableStateOf(0)
    /** Whether the scrollbar is being dragged. */
    var isDraggingScrollbar by mutableStateOf(false)
    /** When it was last scrolled. The scrollbar hides a second after it. */
    var lastInteractTime by mutableStateOf(0L)

    /** Shows the scrollbar for another second. */
    fun onInteraction() { lastInteractTime = Util.getMillis() }

    /**
     * Scrolls [delta] pixels, without going past the ends.
     *
     * @param delta Positive goes down or right, negative goes up or left.
     */
    fun scrollBy(delta: Double) {
        scrollOffset = (scrollOffset + delta).coerceIn(0.0, maxScroll.toDouble())
        onInteraction()
    }
}

/**
 * Creates and remembers a [ScrollableState] for use with [Scrollable].
 */
@Composable
fun rememberScrollableState(): ScrollableState = remember { ScrollableState() }

/**
 * Lets [content] scroll when it does not fit. It scrolls with the wheel, the arrow keys, page up and page
 * down, or by dragging the scrollbar. The scrollbar only shows for a second after scrolling. Put everything
 * in a single composable, like the column of the example. Only the first one is laid out.
 *
 * ### Example
 * ```kotlin
 * Scrollable(modifier = Modifier.size(200, 100)) {
 *     Column {
 *         repeat(20) { Text(Component.literal("Item $it")) }
 *     }
 * }
 * ```
 *
 * @param scrollbarColor Color of the scrollbar when it has no [scrollbarTexture].
 * @param scrollbarTexture Name of the theme to draw the scrollbar with, `null` for a plain color. The width
 *   of its texture, or the height if it scrolls horizontally, is how thick the scrollbar is.
 * @param state Pass one to read or change the position from outside.
 */
@Composable
fun Scrollable(
    direction: ScrollDirection = ScrollDirection.VERTICAL,
    scrollbarColor: KColor = KColor.DARK_GRAY,
    scrollbarTexture: String? = null,
    modifier: Modifier = Modifier,
    state: ScrollableState = rememberScrollableState(),
    content: @Composable () -> Unit,
) {
    val theme = LocalTheme.current
    val thumbPainter = scrollbarTexture?.let {
        theme.getComposableTheme(it).getPainter(TextureStates.DEFAULT, ThemeVariants.DEFAULT)
    }
    // a slot inside two Scrollables has to be clipped by both
    val parentClip = LocalSlotClipBounds.current
    val clipSource = remember(parentClip) { SlotClipSource(parentClip) }

    val measurePolicy = remember(direction) {
        object : MeasurePolicy {
            override fun measure(
                scope: MeasureScope,
                measurables: List<Measurable>,
                constraints: Constraints,
            ): MeasureResult {
                if (measurables.isEmpty()) return MeasureResult(constraints.minWidth, constraints.minHeight) {}

                val contentConstraints = if (direction == ScrollDirection.VERTICAL)
                    constraints.copy(minHeight = 0, maxHeight = Int.MAX_VALUE)
                else
                    constraints.copy(minWidth = 0, maxWidth = Int.MAX_VALUE)

                val placeable = measurables.first().measure(contentConstraints)

                val resolvedWidth = if (direction == ScrollDirection.HORIZONTAL) {
                    resolveScrollableViewportAxis(placeable.width, constraints.minWidth, constraints.maxWidth)
                } else {
                    resolveScrollableContentAxis(placeable.width, constraints.minWidth, constraints.maxWidth)
                }

                val resolvedHeight = if (direction == ScrollDirection.VERTICAL) {
                    resolveScrollableViewportAxis(placeable.height, constraints.minHeight, constraints.maxHeight)
                } else {
                    resolveScrollableContentAxis(placeable.height, constraints.minHeight, constraints.maxHeight)
                }

                state.childSize = direction.choose(placeable.width.toDouble(), placeable.height.toDouble()).toInt()
                state.containerSize = direction.choose(resolvedWidth.toDouble(), resolvedHeight.toDouble()).toInt()
                state.maxScroll = max(0, state.childSize - state.containerSize)
                state.scrollOffset = state.scrollOffset.coerceIn(0.0, state.maxScroll.toDouble())

                return MeasureResult(resolvedWidth, resolvedHeight) {
                    val scrollPos = state.currentScrollPosition.roundToInt()
                    if (direction == ScrollDirection.VERTICAL) placeable.placeAt(0, -scrollPos)
                    else placeable.placeAt(-scrollPos, 0)
                }
            }
        }
    }

    CompositionLocalProvider(LocalSlotClipBounds provides clipSource) {
        Layout(
            name = "Scrollable",
            measurePolicy = measurePolicy,
            renderer = object : Renderer {
                override fun render(node: UINode, x: Int, y: Int, guiGraphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) = guiGraphics {
                    enableScissor(x, y, x + node.width, y + node.height)
                }

                override fun renderAfterChildren(node: UINode, x: Int, y: Int, guiGraphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) = guiGraphics {
                    val lerpFactor = (0.4f * partialTick).coerceIn(0.05f, 1f).toDouble()
                    val next = state.currentScrollPosition + (state.scrollOffset - state.currentScrollPosition) * lerpFactor
                    state.currentScrollPosition = if (abs(state.scrollOffset - next) <= SCROLL_SNAP_EPSILON) state.scrollOffset else next

                    if (state.maxScroll > 0) {
                        val timeSinceInteract = Util.getMillis() - state.lastInteractTime
                        if (!(timeSinceInteract > SCROLLBAR_FADE_DURATION_MS && !state.isDraggingScrollbar)) {
                            val fadeAlpha = if (state.isDraggingScrollbar) 1f else 1f - (timeSinceInteract.toFloat() / SCROLLBAR_FADE_DURATION_MS)
                            val alpha = (fadeAlpha * scrollbarColor.alpha).toInt().coerceIn(0, 255)
                            if (alpha > 0) {
                                val colorWithAlpha = scrollbarColor.rgb or (alpha shl 24)
                                val trackSize = state.containerSize
                                val thumbSize = max(MIN_SCROLLBAR_THUMB_SIZE, (trackSize.toFloat() / state.childSize * trackSize).toInt())
                                val scrollPct = if (state.maxScroll > 0) state.currentScrollPosition / state.maxScroll else 0.0
                                val thumbPos = scrollPct * (trackSize - thumbSize)
                                val thickness = thumbPainter?.intrinsicSize?.let {
                                    if (direction == ScrollDirection.VERTICAL) it.width else it.height
                                } ?: SCROLLBAR_THICKNESS

                                if (direction == ScrollDirection.VERTICAL) {
                                    val tx = x + node.width - thickness
                                    val ty = y + thumbPos.roundToInt()
                                    if (thumbPainter != null) drawPainter(thumbPainter, tx, ty, thickness, thumbSize)
                                    else fill(tx, ty, tx + thickness, ty + thumbSize, colorWithAlpha)
                                } else {
                                    val tx = x + thumbPos.roundToInt()
                                    val ty = y + node.height - thickness
                                    if (thumbPainter != null) drawPainter(thumbPainter, tx, ty, thumbSize, thickness)
                                    else fill(tx, ty, tx + thumbSize, ty + thickness, colorWithAlpha)
                                }
                            }
                        }
                    }
                    disableScissor()
                }
            },
            modifier = modifier
                .then(ClipsPointerModifier)
                .onGloballyPositioned { coords ->
                    clipSource.updateOrigin(coords)
                }
                .onSizeChanged { size ->
                    clipSource.updateSize(size)
                }
                .onScroll<UINode> { _, event ->
                    val rawDelta = if (direction == ScrollDirection.HORIZONTAL && event.scrollX != 0.0) {
                        -event.scrollX
                    } else {
                        -event.scrollY
                    }
                    state.scrollBy(rawDelta * SCROLL_SENSITIVITY)
                    event.consume()
                }
                .onPointerEvent<UINode>(PointerEventType.Press) { node, event ->
                    if (event.isConsumed) return@onPointerEvent
                    val (nodeX, nodeY) = node.absoluteCoords
                    val minX = if (direction == ScrollDirection.VERTICAL) nodeX + node.width - SCROLLBAR_THICKNESS else nodeX
                    val minY = if (direction == ScrollDirection.VERTICAL) nodeY else nodeY + node.height - SCROLLBAR_THICKNESS
                    val maxX = nodeX + node.width
                    val maxY = nodeY + node.height

                    if (event.mouseX >= minX && event.mouseX <= maxX && event.mouseY >= minY && event.mouseY <= maxY) {
                        state.isDraggingScrollbar = true
                        state.onInteraction()
                        // consume() also captures the pointer so the drag keeps going outside the node
                        event.consume()
                    }
                }
                .onPointerEvent<UINode>(PointerEventType.Release) { _, _ -> state.isDraggingScrollbar = false }
                .onDrag<UINode> { _, event ->
                    if (!state.isDraggingScrollbar) return@onDrag
                    val pixelDelta = direction.choose(event.dragX, event.dragY)
                    val trackSize = state.containerSize
                    val thumbSize = max(MIN_SCROLLBAR_THUMB_SIZE, (trackSize.toFloat() / state.childSize * trackSize).toInt())
                    if (trackSize > thumbSize) {
                        state.scrollBy(pixelDelta * (state.maxScroll.toFloat() / (trackSize - thumbSize)))
                        // no smoothing while dragging, only for the wheel and keys
                        state.currentScrollPosition = state.scrollOffset
                    }
                    event.consume()
                }
                .onKeyEvent { _, event ->
                    val amount = state.containerSize * 0.8
                    when (event.keyCode) {
                        InputConstants.KEY_DOWN -> if (direction == ScrollDirection.VERTICAL) state.scrollBy(SCROLL_SENSITIVITY)
                        InputConstants.KEY_UP -> if (direction == ScrollDirection.VERTICAL) state.scrollBy(-SCROLL_SENSITIVITY)
                        InputConstants.KEY_RIGHT -> if (direction == ScrollDirection.HORIZONTAL) state.scrollBy(SCROLL_SENSITIVITY)
                        InputConstants.KEY_LEFT -> if (direction == ScrollDirection.HORIZONTAL) state.scrollBy(-SCROLL_SENSITIVITY)
                        InputConstants.KEY_PAGEDOWN -> state.scrollBy(amount)
                        InputConstants.KEY_PAGEUP -> state.scrollBy(-amount)
                        else -> return@onKeyEvent
                    }
                    event.consume()
                },
            content = content,
        )
    }
}

internal fun resolveScrollableViewportAxis(childSize: Int, min: Int, max: Int): Int =
    childSize.coerceIn(min, max.coerceAtLeast(min))

internal fun resolveScrollableContentAxis(childSize: Int, min: Int, max: Int): Int {
    if (max == Int.MAX_VALUE) return childSize.coerceAtLeast(min)
    return childSize.coerceIn(min, max)
}
