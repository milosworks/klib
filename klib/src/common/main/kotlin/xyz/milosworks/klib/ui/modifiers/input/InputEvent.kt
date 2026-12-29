package xyz.milosworks.klib.ui.modifiers.input

/**
 * An event of the mouse or the keyboard. A key or a character stops at the first composable that calls
 * [consume]. The events of the mouse get to all of them anyway, so check [isConsumed] before using one.
 */
sealed class InputEvent {
    /** Whether something already used this event. */
    var isConsumed: Boolean = false
        private set

    /** Whether the screen skips what Minecraft does with this event. */
    internal var bypassSuper: Boolean = false
        private set

    /**
     * Marks this event as used.
     *
     * @param bypassSuperCall Also stops Minecraft from using it, for example to close the screen with Escape.
     */
    fun consume(bypassSuperCall: Boolean = false) {
        isConsumed = true
        // once it is true it stays true, a later consume() can't undo it
        bypassSuper = bypassSuper || bypassSuperCall
    }
}

/**
 * An event of the mouse.
 *
 * @property mouseX Where the pointer is on the screen, in pixels from the left.
 * @property mouseY Where the pointer is on the screen, in pixels from the top.
 */
sealed class PointerEvent(
    val type: PointerEventType,
    val mouseX: Double,
    val mouseY: Double,
) : InputEvent()

/** A [PointerEvent] with only a type and a position. It does not know which button was pressed. */
class BasicPointerEvent(
    type: PointerEventType,
    mouseX: Double,
    mouseY: Double,
) : PointerEvent(type, mouseX, mouseY)

/**
 * The wheel of the mouse moved.
 *
 * @property scrollX How much it moved to the sides, `0` for most mice.
 * @property scrollY How much it moved, positive is up.
 */
class ScrollEvent(
    type: PointerEventType = PointerEventType.Scroll,
    mouseX: Double,
    mouseY: Double,
    val scrollX: Double,
    val scrollY: Double,
) : PointerEvent(type, mouseX, mouseY)

/**
 * The mouse moved with a button held.
 *
 * @property button `0` is left, `1` is right and `2` is the middle one.
 * @property dragX How many pixels it moved since the last event, positive is right.
 * @property dragY How many pixels it moved since the last event, positive is down.
 */
class DragEvent(
    type: PointerEventType = PointerEventType.Drag,
    mouseX: Double,
    mouseY: Double,
    val button: Int,
    val dragX: Double,
    val dragY: Double,
) : PointerEvent(type, mouseX, mouseY)

/**
 * A key was pressed, or it is still held.
 *
 * @property key The event of Minecraft, to compare it with a key mapping.
 */
data class KeyEvent(val key: KeyInput) : BaseKeyEvent(key) {
    /** One of the `KEY_` constants of [InputConstants][com.mojang.blaze3d.platform.InputConstants]. */
    val keyCode: Int get() = key.key()

    /** The number of the key on the keyboard. It is not the same on every system. */
    val scanCode: Int get() = key.scancode()
}

/**
 * A character was typed.
 *
 * @property codePoint The character in Unicode. Some, like the emojis, don't fit in a [Char].
 */
data class CharEvent(val codePoint: Int) : InputEvent()
