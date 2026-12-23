package xyz.milosworks.klib.ui.layout

import xyz.milosworks.klib.ui.base.ComposeContainerScreen
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.modifiers.core.*
import xyz.milosworks.klib.ui.modifiers.position.margin.MarginModifier
import xyz.milosworks.klib.ui.modifiers.position.ZIndexModifier
import xyz.milosworks.klib.ui.modifiers.DebugModifier
import xyz.milosworks.klib.ui.modifiers.appearance.TooltipModifier
import xyz.milosworks.klib.ui.modifiers.position.padding.PaddingModifier
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.layout.measure.*
import xyz.milosworks.klib.ui.layout.primitive.IntCoordinates
import xyz.milosworks.klib.ui.layout.primitive.IntOffset
import xyz.milosworks.klib.ui.layout.primitive.IntRect
import xyz.milosworks.klib.ui.layout.primitive.IntSize
import xyz.milosworks.klib.ui.layout.primitive.Size
import xyz.milosworks.klib.ui.interaction.NodeInteractionState
import xyz.milosworks.klib.ui.modifiers.input.OnPointerEventModifier
import xyz.milosworks.klib.ui.modifiers.input.PointerEventType
import xyz.milosworks.klib.ui.modifiers.input.PointerHoverIconModifier
import xyz.milosworks.klib.ui.modifiers.input.PointerIcon
import xyz.milosworks.klib.ui.modifiers.input.PointerIcons
import xyz.milosworks.klib.ui.modifiers.layout.ClipsPointerModifier
import xyz.milosworks.klib.ui.modifiers.layout.OnGloballyPositionedModifier
import xyz.milosworks.klib.ui.modifiers.layout.OnSizeChangedModifier
import xyz.milosworks.klib.ui.modifiers.layout.RecipeViewerExclusionModifier
import xyz.milosworks.klib.ui.util.extensions.drawRectOutline
import kotlin.reflect.KClass

private const val COMPONENT_OUTLINE = 0xFF00FFFF.toInt()
private const val DEBUG_OUTLINE = 0xFF000000.toInt()
private const val DEBUG_FILL = 0xA7000000.toInt()
private const val DEBUG_TEXT = 0xFFFFFFFF.toInt()
private const val OUTSET_FILL = 0x80800080.toInt()
private const val INSET_FILL = 0x80FF0000.toInt()
private const val LINE_SPACING = 2
private const val COLUMN_SPACING = 6

private const val INSET_LABEL = 0xFF6666
private const val OUTSET_LABEL = 0xCC99FF
private const val STATE_LABEL = 0xFFD700

// over the slots of this layer and under the next layer
private const val TOOLTIP_Z = 600.0
private const val DEBUG_Z = 700.0

/** Returns a text like `Padding: l8 r8`, or `null` if every side is zero. */
private fun edgeLabel(name: String, left: Int, right: Int, top: Int, bottom: Int, color: Int): Component? {
    val sides = listOf("l" to left, "r" to right, "t" to top, "b" to bottom).filter { it.second != 0 }
    if (sides.isEmpty()) return null
    val text = sides.joinToString(" ") { (side, value) -> "$side$value" }
    return Component.literal("$name: ").append(Component.literal(text).withColor(color))
}

/**
 * The node of a composable, with its size, its position and its modifiers. [Layout] creates them, so you don't
 * need to.
 *
 * @param nodeName Name for the debug overlay and for [findNode].
 */
class LayoutNode(
    private val nodeName: String = "LayoutNode",
) : Measurable, Placeable, UINode, MeasureScope {

    override var measurePolicy: MeasurePolicy = ChildMeasurePolicy
    override var renderer: Renderer = EmptyRenderer

    /** The nodes inside this one. Compose changes this list, so only read it. */
    val children = mutableListOf<LayoutNode>()

    var layer: Int = 0
        get() = parent?.layer ?: field
        set(value) = parent?.let { it.layer = value } ?: run { field = value }

    private var childrenAscendingZCache: List<LayoutNode>? = null
    private var childrenDescendingZCache: List<LayoutNode>? = null
    private var childrenHitPriorityCache: List<LayoutNode>? = null
    private var subtreeMaxZCache: Float? = null
    private var subtreeHoverHandlersCache: Boolean? = null

    /** The name of the composable, like `Box`. */
    val name: String get() = nodeName

    /** Returns a node called [name] from inside this one, or `null` if there is none. */
    fun findNode(name: String): LayoutNode? {
        val snapshot = children.toList()
        return snapshot.find { it.nodeName == name } ?: snapshot.firstNotNullOfOrNull { it.findNode(name) }
    }

    /** Returns every node called [name] from inside this one. */
    fun findAllNodes(name: String): List<LayoutNode> = children.toList().flatMap { child ->
        if (child.nodeName == name) listOf(child) + child.findAllNodes(name) else child.findAllNodes(name)
    }

    /** Returns this node and all the ones inside it. */
    fun flatten(): List<LayoutNode> = listOf(this) + children.toList().flatMap { it.flatten() }

    internal fun recipeViewerExclusions(): List<IntRect> = buildList { collectRecipeViewerExclusions(this) }

    private fun collectRecipeViewerExclusions(into: MutableList<IntRect>) {
        if (get<RecipeViewerExclusionModifier>() != null && width > 0 && height > 0) {
            val (x, y) = absoluteCoords
            into += IntRect(x, y, x + width, y + height)
        }
        for (child in childrenAscendingZ()) child.collectRecipeViewerExclusions(into)
    }

    override var modifier: Modifier = Modifier
        set(value) {
            val previousZ = zIndex
            field = value
            processedModifier = modifier.foldIn(mutableMapOf()) { acc, element ->
                val existing = acc[element::class]
                acc[element::class] = if (existing != null) existing.unsafeMergeWith(element) else element
                acc
            }
            drawModifiers = modifier.foldIn(mutableListOf()) { acc, element ->
                if (element is DrawModifier) acc.add(element)
                acc
            }
            layoutChangingModifiers = modifier.foldIn(mutableListOf()) { acc, element ->
                if (element is LayoutChangingModifier) acc.add(element)
                acc
            }
            // not from processedModifier, that keeps one per type and combinedClickable needs its two Press
            pointerModifiers = modifier.foldIn(mutableListOf()) { acc, element ->
                if (element is OnPointerEventModifier<*>) acc.add(element)
                acc
            }

            // tooltips have no handler but they need isHovered
            val hoverHandlers = processedModifier.containsKey(TooltipModifier::class) ||
                pointerModifiers.any {
                    it.eventType == PointerEventType.Enter || it.eventType == PointerEventType.Exit
                }
            if (hoverHandlers != hasHoverHandlers) {
                hasHoverHandlers = hoverHandlers
                invalidateHoverHandlers()
            }

            if (previousZ != zIndex) {
                parent?.invalidateChildrenZCache()
            }
        }

    /** The modifiers by type. The ones of the same type are merged into one, and [get] returns it. */
    var processedModifier = mapOf<KClass<out Modifier.Element<*>>, Modifier.Element<*>>()
        private set

    /** The modifiers that draw something, in order. */
    var drawModifiers: List<DrawModifier> = emptyList()
        private set

    /** The modifiers that change the position or the size, in order. */
    var layoutChangingModifiers: List<LayoutChangingModifier> = emptyList()
        private set

    /** The modifiers that listen to the mouse, in order. */
    var pointerModifiers: List<OnPointerEventModifier<*>> = emptyList()
        private set

    private var hasHoverHandlers = false

    private var interactionState: NodeInteractionState? = null

    /** The press, the hover and the drag this node has right now. */
    internal fun interactionState(): NodeInteractionState =
        interactionState ?: NodeInteractionState().also { interactionState = it }

    /** Returns the modifier of type [T], or `null` if there is none. */
    inline fun <reified T : Modifier.Element<T>> get(): T? = processedModifier[T::class] as? T

    /** The node this one is inside of, or `null` if it is the root. */
    var parent: LayoutNode? = null

    override var width: Int = 0
    override var height: Int = 0
    override var x: Int = 0
    override var y: Int = 0
    override var renderState: String? = null

    /** The one set with `Modifier.zIndex`, or `0`. */
    val zIndex: Float get() = get<ZIndexModifier>()?.zIndex ?: 0f

    /** The z it is drawn at, with the [zIndex] of its parents and the z of its [layer] added. */
    val effectiveZ: Float get() = effectiveZ(ComposeContainerScreen.layerBaseZ(layer))

    /** Returns the highest z of this node and the ones inside it, with [layerOffset] added. */
    fun getMaxZ(layerOffset: Float): Float {
        val myZ = effectiveZ(layerOffset)
        return maxOf(myZ, children.toList().maxOfOrNull { it.getMaxZ(layerOffset) } ?: myZ)
    }

    internal fun invalidateChildrenZCache() {
        childrenAscendingZCache = null
        childrenDescendingZCache = null
        invalidateHitPriority()
        invalidateHoverHandlers()
    }

    // the zIndex of a child changes subtreeMaxZ on all its parents
    private fun invalidateHitPriority() {
        childrenHitPriorityCache = null
        subtreeMaxZCache = null
        parent?.invalidateHitPriority()
    }

    private fun invalidateHoverHandlers() {
        subtreeHoverHandlersCache = null
        parent?.invalidateHoverHandlers()
    }

    /** Whether this node, or one inside it, needs to know if the pointer is over it. */
    internal fun subtreeHasHoverHandlers(): Boolean {
        subtreeHoverHandlersCache?.let { return it }
        var result = hasHoverHandlers
        if (!result) {
            val childList = childrenByHitPriority()
            for (i in childList.indices) {
                if (childList[i].subtreeHasHoverHandlers()) {
                    result = true
                    break
                }
            }
        }
        return result.also { subtreeHoverHandlersCache = it }
    }

    /** Clears the hover, the press and the focus of this node and its children when they are removed. */
    internal fun detach() {
        // a removed node never gets its Exit so its cursor would stay
        if (isHovered && get<PointerHoverIconModifier>() != null) PointerIcons.release(this)
        isHovered = false
        hoverCandidate = false
        interactionState?.cancelAll()
        for (child in children.toList()) child.detach()
    }

    /** The highest [zIndex] of this node and the ones inside it. */
    internal fun subtreeMaxZ(): Float {
        subtreeMaxZCache?.let { return it }
        val own = zIndex
        return maxOf(own, children.toList().maxOfOrNull { it.subtreeMaxZ() } ?: own)
            .also { subtreeMaxZCache = it }
    }

    /**
     * The children in the order they get the pointer, the ones drawn on top first. A child counts as high
     * as the highest [zIndex] inside it, so a dropdown goes before what it covers.
     */
    internal fun childrenByHitPriority(): List<LayoutNode> {
        childrenHitPriorityCache?.let { return it }
        // reversed so that with the same z the last one drawn goes first
        return children.toList().asReversed().sortedByDescending { it.subtreeMaxZ() }
            .also { childrenHitPriorityCache = it }
    }

    internal fun childrenAscendingZ(): List<LayoutNode> {
        childrenAscendingZCache?.let { return it }
        return children.toList().sortedBy { it.zIndex }.also { sorted ->
            childrenAscendingZCache = sorted
            childrenDescendingZCache = sorted.asReversed()
        }
    }

    // reverses the other list and doesn't sort again, or siblings with the same z come out in the wrong order
    internal fun childrenDescendingZ(): List<LayoutNode> {
        childrenDescendingZCache?.let { return it }
        childrenAscendingZ()
        return childrenDescendingZCache!!
    }

    private fun effectiveZ(layerOffset: Float): Float =
        (parent?.effectiveZ(layerOffset) ?: layerOffset) + zIndex

    override val absoluteCoords: IntCoordinates
        get() {
            var coords = IntCoordinates(x, y)
            var p = parent
            while (p != null) {
                coords += IntCoordinates(p.x, p.y); p = p.parent
            }
            return coords
        }

    /** The first node of the tree, the one with no [parent]. */
    val rootNode: LayoutNode get() = parent?.rootNode ?: this

    /** Whether the debug overlay is open. Changing it in one node changes it in the whole tree. */
    var debug: Boolean = false
        get() = parent?.debug ?: field
        set(value) = parent?.let { it.debug = value } ?: run { field = value }

    /** Whether the debug overlay shows the modifiers too. Changing it in one node changes it in the whole tree. */
    var extraDebug: Boolean = false
        get() = parent?.extraDebug ?: field
        set(value) = parent?.let { it.extraDebug = value } ?: run { field = value }

    /**
     * Whether this node, or one inside it, is the topmost one under the pointer. Only the nodes of the top
     * layer are updated.
     */
    var isHovered: Boolean = false
        internal set

    /** Marks the nodes under the pointer while [isHovered] is being updated. */
    internal var hoverCandidate: Boolean = false

    private var pendingTooltip: ((GuiGraphics) -> Unit)? = null

    override fun deferTooltip(draw: (GuiGraphics) -> Unit) {
        rootNode.pendingTooltip = draw
    }

    override fun measure(constraints: Constraints): Placeable {
        // a copy bc the recomposer can change children from another thread
        val childrenSnapshot = children.toList()

        val margin = get<MarginModifier>()
        val marginH = margin?.horizontal ?: 0
        val marginV = margin?.vertical ?: 0

        val layoutConstraints = layoutChangingModifiers.fold(constraints.offset(-marginH, -marginV)) { c, m ->
            m.modifyLayoutConstraints(c)
        }
        val innerConstraints = layoutChangingModifiers.fold(layoutConstraints) { c, m -> m.modifyInnerConstraints(c) }
        val result = measurePolicy.measure(this, childrenSnapshot, innerConstraints)

        val padding = get<PaddingModifier>()
        val newWidth = (result.width + (padding?.horizontal ?: 0))
            .coerceIn(layoutConstraints.minWidth..layoutConstraints.maxWidth)
        val newHeight = (result.height + (padding?.vertical ?: 0))
            .coerceIn(layoutConstraints.minHeight..layoutConstraints.maxHeight)

        if (width != newWidth || height != newHeight) {
            width = newWidth
            height = newHeight
            get<OnSizeChangedModifier>()?.onSizeChanged?.invoke(Size(newWidth, newHeight))
        }

        result.placer.placeChildren()

        return object : Placeable by this {
            override var width: Int = this@LayoutNode.width + marginH
            override var height: Int = this@LayoutNode.height + marginV
            override val size: IntSize get() = IntSize(width, height)
        }
    }

    override fun placeAt(x: Int, y: Int) {
        val offset = layoutChangingModifiers.fold(IntOffset(x, y)) { acc, m -> m.modifyPosition(acc) }
        this.x = offset.x
        this.y = offset.y
        get<OnGloballyPositionedModifier>()?.onGloballyPositioned?.invoke(absoluteCoords)
    }

    override fun render(x: Int, y: Int, guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        render(x, y, guiGraphics, mouseX, mouseY, partialTick, 0f)
    }

    /**
     * Draws this node and everything inside it. It only works on the root node.
     *
     * @param deferOverlays Leaves the tooltip and the debug info for [renderOverlays]. Screens with slots use
     *   it to draw them over the slots.
     */
    fun render(
        x: Int,
        y: Int,
        guiGraphics: GuiGraphics,
        mouseX: Int,
        mouseY: Int,
        partialTick: Float,
        zOffset: Float,
        deferOverlays: Boolean = false,
    ) {
        if (parent != null) return
        pendingTooltip = null

        guiGraphics.pose().pushPose()
        guiGraphics.pose().translate(0.0, 0.0, zOffset.toDouble())
        renderRecursive(x, y, guiGraphics, mouseX, mouseY, partialTick, zOffset)
        if (!deferOverlays) drawOverlays(x, y, guiGraphics, mouseX, mouseY, partialTick)
        guiGraphics.pose().popPose()
    }

    /** Draws the tooltip and the debug info that [render] left out with `deferOverlays`. */
    fun renderOverlays(x: Int, y: Int, guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float, zOffset: Float) {
        if (parent != null) return
        guiGraphics.pose().pushPose()
        guiGraphics.pose().translate(0.0, 0.0, zOffset.toDouble())
        drawOverlays(x, y, guiGraphics, mouseX, mouseY, partialTick)
        guiGraphics.pose().popPose()
    }

    private fun drawOverlays(x: Int, y: Int, guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        pendingTooltip?.let { draw ->
            guiGraphics.pose().pushPose()
            guiGraphics.pose().translate(0.0, 0.0, TOOLTIP_Z)
            draw(guiGraphics)
            guiGraphics.pose().popPose()
        }

        if (debug) {
            guiGraphics.pose().pushPose()
            guiGraphics.pose().translate(0.0, 0.0, DEBUG_Z)
            renderDebug(x, y, guiGraphics, mouseX, mouseY, partialTick)
            guiGraphics.pose().popPose()
        }
    }

    private fun renderRecursive(x: Int, y: Int, guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float, zOffset: Float) {
        val dx = this.x + x
        val dy = this.y + y

        guiGraphics.pose().pushPose()
        guiGraphics.pose().translate(0.0, 0.0, zIndex.toDouble())

        val contentDrawer: () -> Unit = {
            renderer.render(this, dx, dy, guiGraphics, mouseX, mouseY, partialTick)
            // before the children so the tooltip of a child wins
            get<TooltipModifier>()?.let { mod ->
                if (mod.lines.isNotEmpty() && isHovered) {
                    deferTooltip { it.renderComponentTooltip(Minecraft.getInstance().font, mod.lines, mouseX, mouseY) }
                }
            }
            childrenAscendingZ().forEach { it.renderRecursive(dx, dy, guiGraphics, mouseX, mouseY, partialTick, zOffset) }
            renderer.renderAfterChildren(this, dx, dy, guiGraphics, mouseX, mouseY, partialTick)
        }

        val drawChain = drawModifiers.reversed().fold(contentDrawer) { acc, mod ->
            {
                val scope = object : ContentDrawScope {
                    override val guiGraphics = guiGraphics
                    override val width = this@LayoutNode.width
                    override val height = this@LayoutNode.height
                    override val x = dx
                    override val y = dy
                    override fun drawContent() = acc()
                }
                with(mod) { scope.draw() }
            }
        }
        drawChain()

        guiGraphics.pose().popPose()
    }

    private fun renderDebug(x: Int, y: Int, guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val dx = this.x + x
        val dy = this.y + y

        val hoveredChildren = children.toList().filter { it.isBounded(mouseX, mouseY) }
        if (hoveredChildren.isNotEmpty()) {
            hoveredChildren.forEach { it.renderDebug(dx, dy, guiGraphics, mouseX, mouseY, partialTick) }
            return
        }
        if (!isBounded(mouseX, mouseY)) return

        guiGraphics.drawRectOutline(dx, dy, width, height, COMPONENT_OUTLINE)

        (processedModifier[MarginModifier::class] as? MarginModifier)?.let { mod ->
            with(mod.margin) {
                if (top != 0) guiGraphics.fill(dx, dy - top, dx + width, dy, OUTSET_FILL)
                if (bottom != 0) guiGraphics.fill(dx, dy + height, dx + width, dy + height + bottom, OUTSET_FILL)
                if (left != 0) guiGraphics.fill(dx - left, dy, dx, dy + height, OUTSET_FILL)
                if (right != 0) guiGraphics.fill(dx + width, dy, dx + width + right, dy + height, OUTSET_FILL)
            }
        }

        (processedModifier[PaddingModifier::class] as? PaddingModifier)?.let { mod ->
            with(mod.padding) {
                if (top != 0) guiGraphics.fill(dx + left, dy, dx + width - right, dy + top, INSET_FILL)
                if (bottom != 0) guiGraphics.fill(dx + left, dy + height - bottom, dx + width - right, dy + height, INSET_FILL)
                if (left != 0) guiGraphics.fill(dx, dy + top, dx + left, dy + height - bottom, INSET_FILL)
                if (right != 0) guiGraphics.fill(dx + width - right, dy + top, dx + width, dy + height - bottom, INSET_FILL)
            }
        }

        val font = Minecraft.getInstance().font
        var tooltipY = dy + height + 1

        val debugLines: List<List<Component>> = buildList {
            add(listOf(Component.literal(nodeName)))
            add(
                listOf(
                    Component.literal("X:").apply {
                        append(Component.literal("$dx").withColor(0x00FFFF)); append(", Y:"); append(
                        Component.literal("$dy").withColor(0x32CD32)
                    ); append(", Z:"); append(Component.literal("$effectiveZ").withColor(0xFF66FF))
                    },
                    Component.literal("W:").apply {
                        append(Component.literal("$width").withColor(0xFFA500)); append(", H:"); append(
                        Component.literal("$height").withColor(0x87CEEB)
                    ); append(", L:"); append(Component.literal("$layer").withColor(0x87CEEB))
                    },
                )
            )
            get<PaddingModifier>()?.padding?.let { p ->
                edgeLabel("Padding", p.left, p.right, p.top, p.bottom, INSET_LABEL)?.let { add(listOf(it)) }
            }
            get<MarginModifier>()?.margin?.let { m ->
                edgeLabel("Margin", m.left, m.right, m.top, m.bottom, OUTSET_LABEL)?.let { add(listOf(it)) }
            }
            renderState?.let {
                add(listOf(Component.literal("State: ").append(Component.literal(it).withColor(STATE_LABEL))))
            }
            if (extraDebug) {
                val mods = mutableListOf<Component>()
                modifier.all { mod ->
                    if (mod is DebugModifier) mods.addAll(0, mod.toComponents())
                    else mods.add(mod.toComponent())
                    true
                }
                if (mods.isNotEmpty()) {
                    add(listOf(Component.literal("Modifiers:")))
                    mods.forEach { add(listOf(it)) }
                }
            }
        }

        val lineWidths = debugLines.map { line -> line.sumOf { font.width(it) } + (line.size - 1) * COLUMN_SPACING }
        val maxLineWidth = (lineWidths.maxOrNull() ?: 0) + 4
        val panelHeight = debugLines.size * (font.lineHeight + LINE_SPACING) - LINE_SPACING + 2

        if (tooltipY + panelHeight > guiGraphics.guiHeight()) tooltipY -= height + panelHeight + 2

        guiGraphics.drawRectOutline(dx + 1, tooltipY, maxLineWidth, panelHeight, DEBUG_OUTLINE)
        guiGraphics.fill(dx + 1, tooltipY, dx + 1 + maxLineWidth, tooltipY + panelHeight, DEBUG_FILL)

        debugLines.forEachIndexed { row, line ->
            var colX = dx + 3
            val textY = tooltipY + row * (font.lineHeight + LINE_SPACING) + 1
            line.forEachIndexed { col, text ->
                guiGraphics.drawString(font, text, colX, textY, DEBUG_TEXT)
                if (col < line.size - 1) colX += font.width(text) + COLUMN_SPACING
            }
        }
    }

    /** Returns whether a point of the screen is inside this node. */
    fun isBounded(mouseX: Int, mouseY: Int): Boolean {
        val (ax, ay) = absoluteCoords
        return mouseX in ax until (ax + width) && mouseY in ay until (ay + height)
    }

    internal fun clipsOut(mouseX: Int, mouseY: Int): Boolean =
        get<ClipsPointerModifier>() != null && !isBounded(mouseX, mouseY)

    override fun toString() = children.toList().run { if (isNotEmpty()) joinToString(prefix = "$nodeName {\n", separator = "\n", postfix = "\n}") { "\t$it" } else "$nodeName()" }

    internal companion object {
        val ChildMeasurePolicy = MeasurePolicy { _, measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints) }
            MeasureResult(
                placeables.maxOfOrNull { it.width } ?: 0,
                placeables.maxOfOrNull { it.height } ?: 0,
            ) { placeables.forEach { it.placeAt(0, 0) } }
        }
    }
}

/** A [Renderer] that draws nothing. */
val EmptyRenderer = object : Renderer {}
