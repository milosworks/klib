package xyz.milosworks.klib.ui.modifiers.input

import net.minecraft.client.gui.GuiGraphics
import org.lwjgl.glfw.GLFW
import xyz.milosworks.klib.util.minecraftClient

class CursorType internal constructor(private val shape: Int) {
    internal val handle: Long by lazy(LazyThreadSafetyMode.NONE) {
        if (shape == 0) 0L else GLFW.glfwCreateStandardCursor(shape)
    }

    companion object {
        val DEFAULT = CursorType(0)
    }
}

object CursorTypes {
    val CROSSHAIR = CursorType(GLFW.GLFW_CROSSHAIR_CURSOR)
    val IBEAM = CursorType(GLFW.GLFW_IBEAM_CURSOR)
    val POINTING_HAND = CursorType(GLFW.GLFW_HAND_CURSOR)
}

/** The cursor of the window. The screens call [apply] at the end of each frame. */
internal object Cursors {
    private var requested = CursorType.DEFAULT
    private var applied = CursorType.DEFAULT

    fun request(cursor: CursorType) {
        requested = cursor
    }

    /** Shows the last cursor that was requested, or the arrow if there was none. */
    fun apply() {
        val cursor = requested
        requested = CursorType.DEFAULT
        if (cursor === applied) return
        applied = cursor
        GLFW.glfwSetCursor(minecraftClient.window.window, cursor.handle)
    }
}

/** Shows [cursor] during this frame, in the screens of klib. */
@Suppress("UnusedReceiverParameter")
fun GuiGraphics.requestCursor(cursor: CursorType) = Cursors.request(cursor)
