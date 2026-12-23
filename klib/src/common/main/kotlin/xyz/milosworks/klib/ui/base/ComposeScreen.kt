package xyz.milosworks.klib.ui.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.CoroutineScope
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW
import xyz.milosworks.klib.ui.focus.FocusOwner
import xyz.milosworks.klib.ui.focus.LocalFocusManager
import xyz.milosworks.klib.ui.layer.LayerStackManager
import xyz.milosworks.klib.ui.layer.LocalLayerManager
import xyz.milosworks.klib.ui.layer.ProvideLayerContext
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.IntSize
import xyz.milosworks.klib.ui.modifiers.core.Constraints
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.input.BasicPointerEvent
import xyz.milosworks.klib.ui.modifiers.input.DragEvent
import xyz.milosworks.klib.ui.modifiers.input.PointerDispatcher
import xyz.milosworks.klib.ui.modifiers.input.PointerEventType
import xyz.milosworks.klib.ui.modifiers.input.ScrollEvent
import xyz.milosworks.klib.ui.modifiers.layout.fillMaxSize
import xyz.milosworks.klib.ui.util.extensions.*
import kotlin.coroutines.CoroutineContext

/** The [ComposeScreen] a composable is in. The screens with slots have [LocalContainerScreen] instead. */
val LocalScreen: ProvidableCompositionLocal<ComposeScreen> =
    compositionLocalOf { throw IllegalStateException("Screen has not been provided") }

/**
 * The size of the screen or the HUD, in GUI pixels. Use it when a composable depends on the size of the
 * window. It recomposes on a resize, the `width` and `height` of [Screen] don't.
 */
val LocalScreenSize: ProvidableCompositionLocal<IntSize> = compositionLocalOf { IntSize(0, 0) }

/** A screen that has layers. */
interface LayerManagerProvider {
    /** The layers of the screen, to open and close them. */
    val layerManager: LayerStackManager
}

/**
 * A screen made with Compose. For one with slots use [ComposeContainerScreen].
 *
 * ### Example
 * ```kotlin
 * class MyScreen : ComposeScreen(Component.literal("My Screen")) {
 *     init {
 *         start { Content() }
 *     }
 *
 *     @Composable
 *     private fun Content() {
 *         Text(Component.literal("Hello!"))
 *     }
 * }
 * ```
 *
 * @param asynchronous Whether it recomposes outside the render thread, between one frame and the next.
 */
abstract class ComposeScreen(
    title: Component,
    val asynchronous: Boolean = true,
) : Screen(title), CoroutineScope, LayerManagerProvider {

    private var scene = ComposeScene(asynchronous)
    private var content: (@Composable () -> Unit)? = null
    final override val coroutineContext: CoroutineContext get() = scene.coroutineContext
    final override val layerManager: LayerStackManager get() = scene.layerManager

    private val pointerDispatcher = PointerDispatcher()
    private val focusOwner = FocusOwner { layerManager.layers.map { it.rootNode } }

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
                LocalScreen provides this,
                LocalScreenSize provides scene.size,
                LocalLayerManager provides layerManager,
                LocalFocusManager provides focusOwner,
            ) {
                ProvideLayerContext {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        content()
                    }
                }
            }
        }
    }

    /** Measures and draws every layer. */
    open fun renderNodes(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        scene.size = IntSize(width, height)
        scene.beginFrame()
        focusOwner.update()

        scene.withSnapshot {
            var zOffset = 0f
            for (layer in layerManager.layers) {
                val root = layer.rootNode
                root.measure(Constraints(maxWidth = width, maxHeight = height))
                root.render(0, 0, guiGraphics, mouseX, mouseY, partialTick, zOffset)
                zOffset = root.getMaxZ(zOffset) + 10f
            }
        }

        updateHover(mouseX.toDouble(), mouseY.toDouble())

        scene.endFrame()
        setInitialFocus()
    }

    override fun render(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.render(guiGraphics, mouseX, mouseY, partialTick)
        renderNodes(guiGraphics, mouseX, mouseY, partialTick)
    }

    // goes after measuring or hover would use the positions of the last frame
    private fun updateHover(mouseX: Double, mouseY: Double) {
        val top = topNode() ?: return
        processHoverEvents(top, mouseX, mouseY)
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

    private fun topNode() = layerManager.top?.rootNode

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val top = topNode() ?: return super.mouseClicked(mouseX, mouseY, button)
        val event = pointerDispatcher.dispatch(top, BasicPointerEvent(PointerEventType.Press, mouseX, mouseY))
        focusOwner.onPress(pointerDispatcher.hitPath)
        return event.bypassSuper || super.mouseClicked(mouseX, mouseY, button)
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val top = topNode() ?: return super.mouseReleased(mouseX, mouseY, button)
        val event = pointerDispatcher.dispatch(top, BasicPointerEvent(PointerEventType.Release, mouseX, mouseY))
        return event.bypassSuper || super.mouseReleased(mouseX, mouseY, button)
    }

    override fun mouseMoved(mouseX: Double, mouseY: Double) {
        val top = topNode() ?: return super.mouseMoved(mouseX, mouseY)
        pointerDispatcher.dispatch(top, BasicPointerEvent(PointerEventType.Move, mouseX, mouseY))
        updateHover(mouseX, mouseY)
        super.mouseMoved(mouseX, mouseY)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        val top = topNode() ?: return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
        val event = pointerDispatcher.dispatch(top, ScrollEvent(mouseX = mouseX, mouseY = mouseY, scrollX = scrollX, scrollY = scrollY))
        return event.bypassSuper || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
    }

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean {
        val top = topNode() ?: return super.mouseDragged(mouseX, mouseY, button, dragX, dragY)
        val event = pointerDispatcher.dispatch(top, DragEvent(mouseX = mouseX, mouseY = mouseY, button = button, dragX = dragX, dragY = dragY))
        return event.bypassSuper || super.mouseDragged(mouseX, mouseY, button, dragX, dragY)
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        val top = topNode() ?: return super.keyPressed(keyCode, scanCode, modifiers)
        layerManager.handleDebugKeyPressed(keyCode, modifiers)
        val event = processKeyEvent(top, keyCode, scanCode, modifiers)
        // widgets get the key first in case they want Tab for something else
        if (!event.isConsumed && (focusOwner.onKeyPressed(keyCode) || layerManager.closeOnEscape(keyCode))) return true
        return event.bypassSuper || super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        layerManager.handleDebugKeyReleased(keyCode)
        return super.keyReleased(keyCode, scanCode, modifiers)
    }

    override fun charTyped(codePoint: Char, modifiers: Int): Boolean {
        val top = topNode() ?: return super.charTyped(codePoint, modifiers)
        val event = processCharEvent(top, codePoint, modifiers)
        return event.bypassSuper || super.charTyped(codePoint, modifiers)
    }
}
