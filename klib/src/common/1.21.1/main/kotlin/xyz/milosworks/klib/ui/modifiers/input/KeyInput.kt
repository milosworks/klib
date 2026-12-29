package xyz.milosworks.klib.ui.modifiers.input

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.Minecraft
import org.lwjgl.glfw.GLFW

interface InputModifiers {
    fun input(): Int

    /** The `GLFW_MOD_` constants of GLFW. */
    fun modifiers(): Int

    val isSelection: Boolean get() = isConfirmation || input() == InputConstants.KEY_SPACE
    val isConfirmation: Boolean
        get() = input() == InputConstants.KEY_RETURN || input() == InputConstants.KEY_NUMPADENTER
    val isEscape: Boolean get() = input() == InputConstants.KEY_ESCAPE
    val isLeft: Boolean get() = input() == InputConstants.KEY_LEFT
    val isRight: Boolean get() = input() == InputConstants.KEY_RIGHT
    val isUp: Boolean get() = input() == InputConstants.KEY_UP
    val isDown: Boolean get() = input() == InputConstants.KEY_DOWN
    val isCycleFocus: Boolean get() = input() == InputConstants.KEY_TAB

    val isSelectAll: Boolean get() = isShortcut(InputConstants.KEY_A)
    val isCopy: Boolean get() = isShortcut(InputConstants.KEY_C)
    val isPaste: Boolean get() = isShortcut(InputConstants.KEY_V)
    val isCut: Boolean get() = isShortcut(InputConstants.KEY_X)

    fun hasAltDown(): Boolean = modifiers() and GLFW.GLFW_MOD_ALT != 0
    fun hasShiftDown(): Boolean = modifiers() and GLFW.GLFW_MOD_SHIFT != 0
    fun hasControlDown(): Boolean = modifiers() and GLFW.GLFW_MOD_CONTROL != 0

    /** Whether Ctrl is held, or Cmd on a Mac. */
    fun hasControlDownWithQuirk(): Boolean =
        modifiers() and (if (Minecraft.ON_OSX) GLFW.GLFW_MOD_SUPER else GLFW.GLFW_MOD_CONTROL) != 0

    private fun isShortcut(key: Int): Boolean =
        input() == key && hasControlDownWithQuirk() && !hasShiftDown() && !hasAltDown()
}

data class KeyInput(
    private val key: Int,
    private val scancode: Int,
    private val modifiers: Int,
) : InputModifiers {
    fun key(): Int = key
    fun scancode(): Int = scancode
    override fun input(): Int = key
    override fun modifiers(): Int = modifiers
}
