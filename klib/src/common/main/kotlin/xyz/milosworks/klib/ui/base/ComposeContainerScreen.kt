package xyz.milosworks.klib.ui.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.CoroutineScope
import xyz.milosworks.klib.ui.access.SlotHighlightClipProvider
import xyz.milosworks.klib.ui.access.SlotLayerDepthProvider
import xyz.milosworks.klib.ui.blockentity.LocalBlockEntityState
import xyz.milosworks.klib.ui.composables.containers.RootContainer
import xyz.milosworks.klib.ui.composables.data.LocalSlotData
import xyz.milosworks.klib.ui.focus.FocusOwner
import xyz.milosworks.klib.ui.focus.LocalFocusManager
import xyz.milosworks.klib.ui.layer.LayerStackManager
import xyz.milosworks.klib.ui.layer.LocalLayerManager
import xyz.milosworks.klib.ui.layer.ProvideLayerContext
import xyz.milosworks.klib.ui.layout.primitive.IntCoordinates
import xyz.milosworks.klib.ui.layout.primitive.IntRect
import xyz.milosworks.klib.ui.layout.primitive.IntSize
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.modifiers.core.Constraints
import xyz.milosworks.klib.ui.modifiers.input.BasicPointerEvent
import xyz.milosworks.klib.ui.modifiers.input.DragEvent
import xyz.milosworks.klib.ui.modifiers.input.PointerDispatcher
import xyz.milosworks.klib.ui.modifiers.input.PointerEventType
import xyz.milosworks.klib.ui.modifiers.input.ScrollEvent
import xyz.milosworks.klib.ui.util.extensions.processCharEvent
import xyz.milosworks.klib.ui.util.extensions.processHoverEvents
import xyz.milosworks.klib.ui.util.extensions.processKeyEvent
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.Slot
import net.minecraft.world.level.block.entity.BlockEntity
import org.lwjgl.glfw.GLFW
import kotlin.coroutines.CoroutineContext

/** The [ComposeContainerScreen] a composable is in. The ones without slots have [LocalScreen] instead. */
val LocalContainerScreen: ProvidableCompositionLocal<ComposeContainerScreen<*, *>> =
    compositionLocalOf { throw IllegalStateException("Screen has not been provided") }

/** The menu of the [ComposeContainerScreen] a composable is in. */
val LocalContainerMenu: ProvidableCompositionLocal<ComposeContainerMenu<*, *>> =
    compositionLocalOf { throw IllegalStateException("Screen has not been provided") }

/**
 * A screen with slots, made with Compose. The slots of the menu go where the layout puts them.
 *
 * ### Example
 * ```kotlin
 * class MyScreen(menu: MyMenu, inventory: Inventory, title: Component) :
 *     ComposeContainerScreen<MyMenu, MyTile>(menu, inventory, title) {
 *
 *     init {
 *         start { Content() }
 *     }
 *
 *     @Composable
 *     private fun Content() {
 *         ContainerPanel {
 *             Slots("inventory", width = 9, height = 3)
 *         }
 *     }
 * }
 * ```
 *
 * @param T The menu of the screen.
 * @param B The block entity of the menu.
 * @param asynchronous Whether it recomposes outside the render thread, between one frame and the next.
 */
abstract class ComposeContainerScreen<T : ComposeContainerMenu<B, T>, B : BlockEntity>(
    menu: T, playerInventory: Inventory, title: Component,
    val asynchronous: Boolean = true,
) : AbstractContainerScreen<T>(menu, playerInventory, title),
    CoroutineScope,
    SlotLayerDepthProvider,
    SlotHighlightClipProvider,
    LayerManagerProvider {
    companion object {
        private const val BASE_LAYER_Z = 100f

        // has to be bigger than SLOT_CONTENT_OFFSET or the items of a layer show over the next one
        private const val LAYER_Z_STEP = 1000f

        /** How far above an item its count and its durability are drawn. */
        private const val ITEM_DECORATION_Z = 200f

        /**
         * How far above its layer the background and the highlight of a slot are drawn. To cover a slot
         * with its item use [SLOT_CONTENT_OFFSET].
         */
        const val SLOT_LAYER_OFFSET = 120f

        /**
         * How far above its layer the items of the slots are drawn, with their count and their durability. To cover the
         * slots, for example with a dropdown, use a [zIndex][xyz.milosworks.klib.ui.modifiers.position.zIndex] higher
         * than this.
         */
        const val SLOT_CONTENT_OFFSET = SLOT_LAYER_OFFSET + ITEM_DECORATION_Z

        /** The z where a layer starts. The first layer is the `0`. */
        fun layerBaseZ(layerDepth: Int): Float = BASE_LAYER_Z + layerDepth * LAYER_Z_STEP
    }

    private var scene = ComposeScene(asynchronous)
    private var content: (@Composable () -> Unit)? = null
    final override val coroutineContext: CoroutineContext get() = scene.coroutineContext
    final override val layerManager: LayerStackManager get() = scene.layerManager

    private val pointerDispatcher = PointerDispatcher()
    private val focusOwner = FocusOwner { layerManager.layers.map { it.rootNode } }

    /** Whether EMI shows up next to this screen even if its menu has no slots, which EMI skips by default. */
    open val showsRecipeViewer: Boolean get() = false

    /** The area the screen's content takes up, in absolute screen pixels. */
    val contentBounds: IntRect get() = IntRect(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight)

    private var exclusions: List<IntRect>? = null

    /**
     * The areas of the nodes marked with
     * [recipeViewerExclusion][xyz.milosworks.klib.ui.modifiers.layout.recipeViewerExclusion], in
     * absolute screen pixels.
     */
    val recipeViewerExclusions: List<IntRect>
        get() = exclusions
            ?: layerManager.layers.flatMap { it.rootNode.recipeViewerExclusions() }.also { exclusions = it }

    /** Where the title of the screen goes, in pixels of the screen. */
    var titleLabelPos: IntCoordinates
        get() = IntCoordinates(leftPos + titleLabelX, topPos + titleLabelY)
        set(value) {
            titleLabelX = value.x - leftPos
            titleLabelY = value.y - topPos
        }

    /** Where the title of the inventory goes, in pixels of the screen. */
    var inventoryLabelPos: IntCoordinates
        get() = IntCoordinates(leftPos + inventoryLabelX, topPos + inventoryLabelY)
        set(value) {
            inventoryLabelX = value.x - leftPos
            inventoryLabelY = value.y - topPos
        }

    /**
     * Sets the content of the screen, centered in it. Call it in an `init` block, below the properties that
     * [content] uses. Don't call it in the `init()` function, because Minecraft calls that one again when the
     * window changes size, and everything in a `remember` is lost.
     */
    protected fun start(content: @Composable () -> Unit) {
        this.content = content
        if (scene.isClosed) scene = ComposeScene(asynchronous)
        scene.start()
        FocusOwner.current = focusOwner

        layerManager.push { _ ->
            CompositionLocalProvider(
                LocalContainerScreen provides this,
                LocalContainerMenu provides menu,
                LocalSlotData provides menu.slotData,
                LocalBlockEntityState provides menu.blockEntityState,
                LocalLayerManager provides layerManager,
                LocalFocusManager provides focusOwner,
                LocalScreenSize provides scene.size,
            ) {
                ProvideLayerContext {
                    RootContainer {
                        content()
                    }
                }
            }
        }
    }

    override fun init() {
        super.init()
        if (scene.isStarted) layOut()
    }

    private fun layOut() {
        scene.size = IntSize(width, height)
        scene.beginFrame()
        focusOwner.update()
        exclusions = null

        scene.withSnapshot {
            val base = layerManager.layers.firstOrNull() ?: return@withSnapshot
            base.rootNode.measure(Constraints(maxWidth = width, maxHeight = height))

            layerManager.screenSize.let { (width, height) ->
                imageWidth = width
                imageHeight = height
            }
            layerManager.screenPos.let { (x, y) ->
                if (x == 0 && y == 0)
                    return@let
                leftPos = x
                topPos = y
                menu.screenLeftPos = leftPos
                menu.screenTopPos = topPos
            }
            menu.refreshSlotPositions()
        }
    }

    /**
     * Draws the first layer, or measures and draws the rest if [baseLayer] is `false`. The first one is already
     * measured, because the slots depend on it.
     */
    open fun renderNodes(baseLayer: Boolean, guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        scene.withSnapshot {
            val layerIndices = if (baseLayer) {
                if (layerManager.layers.isEmpty()) return@withSnapshot
                0..0
            } else {
                if (layerManager.layers.size <= 1) return@withSnapshot
                1 until layerManager.layers.size
            }

            for (layerIndex in layerIndices) {
                val layer = layerManager.layers[layerIndex]
                val rootNode = layer.rootNode
                if (!baseLayer) rootNode.measure(Constraints(maxWidth = width, maxHeight = height))
                rootNode.render(
                    0, 0, guiGraphics, mouseX, mouseY, partialTick, layerBaseZ(layerIndex),
                    deferOverlays = true,
                )
            }
        }
    }

    override fun render(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        layOut()
        super.render(guiGraphics, mouseX, mouseY, partialTick)
        renderTooltip(guiGraphics, mouseX, mouseY)
        if (layerManager.layers.size > 1) {
            renderNodes(false, guiGraphics, mouseX, mouseY, partialTick)
        }
        updateHover(mouseX.toDouble(), mouseY.toDouble())
        // not in renderBg bc that one runs before the slots and labels
        layerManager.layers.forEachIndexed { index, layer ->
            layer.rootNode.renderOverlays(0, 0, guiGraphics, mouseX, mouseY, partialTick, layerBaseZ(index))
        }
        // renderNodes runs twice per frame so this can't go in there
        scene.endFrame()
    }

    override fun isHovering(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        mouseX: Double,
        mouseY: Double
    ): Boolean {
        if (layerManager.layers.size != 1) return false
        // something like a dropdown is covering the slot
        topHoveredNode?.let { if (it.effectiveZ > slotRenderLayerZ()) return false }

        if (width == 16 && height == 16) {
            val slotIndex = menu.slots.indexOfFirst { it.x == x && it.y == y }
            val clip = if (slotIndex >= 0) menu.slotClipBounds(slotIndex) else null
            if (clip != null) {
                val absX = leftPos + x
                val absY = topPos + y
                val visible = IntRect(absX, absY, absX + width, absY + height).intersect(clip) ?: return false
                return mouseX >= visible.minX - 1 && mouseX < visible.maxX + 1 &&
                    mouseY >= visible.minY - 1 && mouseY < visible.maxY + 1
            }
        }

        return super.isHovering(x, y, width, height, mouseX, mouseY)
    }

    override fun renderBg(guiGraphics: GuiGraphics, partialTick: Float, mouseX: Int, mouseY: Int) {
        renderNodes(true, guiGraphics, mouseX, mouseY, partialTick)
    }

    /** Draws the part of [slot] that is visible. See [slotClipRect]. */
    override fun renderSlot(guiGraphics: GuiGraphics, slot: Slot) {
        val clip = slotClipRect(slot) ?: return

        guiGraphics.enableScissor(clip.minX, clip.minY, clip.maxX, clip.maxY)
        try {
            super.renderSlot(guiGraphics, slot)
        } finally {
            guiGraphics.disableScissor()
        }
    }

    /**
     * The visible part of the slot at [x], [y]. A mixin uses it to clip the highlight of the slot. Returns
     * `null` when it is not visible.
     */
    override fun slotHighlightClipRect(x: Int, y: Int): IntRect? {
        val slot = menu.slots.firstOrNull { it.x == x && it.y == y } ?: return null
        return slotClipRect(slot)
    }

    override fun slotRenderLayerOffset(slot: Slot): Float? = slotRenderLayerZ(slot)

    /** The z [slot] is drawn at, over its own layer and below the next one. */
    protected open fun slotRenderLayerZ(slot: Slot): Float {
        val slotIndex = menu.slots.indexOf(slot).takeIf { it >= 0 } ?: return layerBaseZ(0) + SLOT_LAYER_OFFSET
        val layerDepth = menu.slotLayerDepth(slotIndex)
        return layerBaseZ(layerDepth) + SLOT_LAYER_OFFSET
    }

    protected open fun slotRenderLayerZ(): Float = layerBaseZ(0) + SLOT_LAYER_OFFSET

    /**
     * The visible part of [slot] in screen coordinates, or `null` when it is not visible. A slot is clipped
     * by the screen and by the [xyz.milosworks.klib.ui.composables.containers.Scrollable] it is in.
     */
    protected open fun slotClipRect(slot: Slot): IntRect? {
        val containerClip = IntRect(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight)
        val slotIndex = menu.slots.indexOf(slot).takeIf { it >= 0 }
        val groupClip = slotIndex?.let { menu.slotClipBounds(it) }
        val effectiveClip = if (groupClip == null) containerClip else containerClip.intersect(groupClip) ?: return null

        val slotMinX = leftPos + slot.x
        val slotMinY = topPos + slot.y
        val slotRect = IntRect(slotMinX, slotMinY, slotMinX + 16, slotMinY + 16)

        return effectiveClip.intersect(slotRect)
    }

    override fun added() {
        super.added()
        if (scene.isClosed) content?.let { start(it) }
    }

    override fun onClose() {
        GLFW.glfwSetCursor(minecraft!!.window.window, 0L)
        super.onClose()
        disposeCompose()
    }

    // setScreen() always calls removed() but not always onClose()
    override fun removed() {
        super.removed()
        disposeCompose()
    }

    private fun disposeCompose() {
        if (scene.isClosed) return
        pointerDispatcher.reset()
        focusOwner.dispose()
        scene.close()
    }

    private fun getTopNode(): LayoutNode? = layerManager.top?.rootNode

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val topNode = getTopNode() ?: return super.mouseClicked(mouseX, mouseY, button)
        val event = pointerDispatcher.dispatch(topNode, BasicPointerEvent(PointerEventType.Press, mouseX, mouseY))
        focusOwner.onPress(pointerDispatcher.hitPath)
        return event.bypassSuper || super.mouseClicked(mouseX, mouseY, button)
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val topNode = getTopNode() ?: return super.mouseReleased(mouseX, mouseY, button)
        val event = pointerDispatcher.dispatch(topNode, BasicPointerEvent(PointerEventType.Release, mouseX, mouseY))
        return event.bypassSuper || super.mouseReleased(mouseX, mouseY, button)
    }

    override fun mouseMoved(mouseX: Double, mouseY: Double) {
        val topNode = getTopNode() ?: return super.mouseMoved(mouseX, mouseY)
        pointerDispatcher.dispatch(topNode, BasicPointerEvent(PointerEventType.Move, mouseX, mouseY))
        updateHover(mouseX, mouseY)
        super.mouseMoved(mouseX, mouseY)
    }

    private var topHoveredNode: LayoutNode? = null

    // goes after measuring or hover would use the positions of the last frame
    private fun updateHover(mouseX: Double, mouseY: Double) {
        val topNode = getTopNode() ?: return
        topHoveredNode = processHoverEvents(topNode, mouseX, mouseY)
    }

    override fun mouseScrolled(
        mouseX: Double,
        mouseY: Double,
        scrollX: Double,
        scrollY: Double
    ): Boolean {
        val topNode = getTopNode() ?: return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
        val event = pointerDispatcher.dispatch(
            topNode,
            ScrollEvent(mouseX = mouseX, mouseY = mouseY, scrollX = scrollX, scrollY = scrollY),
        )
        return event.bypassSuper || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
    }

    override fun mouseDragged(
        mouseX: Double,
        mouseY: Double,
        button: Int,
        dragX: Double,
        dragY: Double
    ): Boolean {
        val topNode =
            getTopNode() ?: return super.mouseDragged(mouseX, mouseY, button, dragX, dragY)
        val event = pointerDispatcher.dispatch(
            topNode,
            DragEvent(mouseX = mouseX, mouseY = mouseY, button = button, dragX = dragX, dragY = dragY),
        )
        return event.bypassSuper || super.mouseDragged(mouseX, mouseY, button, dragX, dragY)
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        val topNode = getTopNode() ?: return super.keyPressed(keyCode, scanCode, modifiers)
        layerManager.handleDebugKeyPressed(keyCode, modifiers)

        val event = processKeyEvent(topNode, keyCode, scanCode, modifiers)
        // widgets get the key first in case they want Tab for something else
        if (!event.isConsumed && (focusOwner.onKeyPressed(keyCode) || layerManager.closeOnEscape(keyCode))) return true
        return event.bypassSuper || super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun charTyped(codePoint: Char, modifiers: Int): Boolean {
        val topNode = getTopNode() ?: return super.charTyped(codePoint, modifiers)
        val event = processCharEvent(topNode, codePoint, modifiers)
        return event.bypassSuper || super.charTyped(codePoint, modifiers)
    }

    override fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        layerManager.handleDebugKeyReleased(keyCode)
        return super.keyReleased(keyCode, scanCode, modifiers)
    }
}
